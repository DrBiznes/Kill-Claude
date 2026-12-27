package com.killclaude.stats.report;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** One run, read back from its file. */
public final class RunRecord {
    /** Somebody quit in the middle of something, and went back to before it. {@code ticks} is what they lost. */
    public record Abandoned(String place, String fight, int ticks) {}

    /** What one player had at one moment. A number they had none of, such as rounds without a gun, is NaN. */
    public record Look(int tick, String player, String place, boolean ghost, boolean fight, double health, double max, double hunger, double bullets, double healing, double food, double tokens) {}

    /** @param over the tick it ended in, and {@code ticks} how long it took */
    public record Fight(String place, String id, boolean boss, String end, int over, int ticks, Map<String, JsonObject> players) {}

    public record Down(int tick, String player, String place, String by) {}

    /** For a run that never said how it ended: it is still going on, or the game crashed. */
    public static final String UNFINISHED = "unfinished";

    public final String file;
    public String id = "", build = "", kind = "", from = "", level = "", at = "", director = "", outcome = UNFINISHED;
    public int ticks, breaks, wools;
    /** Map and branches of each layer it came to. */
    public final List<JsonObject> layers = new ArrayList<>();
    /** Player, place, measure, name. */
    public final Map<String, Map<String, Map<String, Map<String, Double>>>> players = new LinkedHashMap<>();
    public final Map<String, Map<String, Double>> party = new TreeMap<>();
    public final List<Look> looks = new ArrayList<>();
    public final List<Fight> fights = new ArrayList<>();
    public final List<Down> downs = new ArrayList<>();
    public final List<Abandoned> abandoned = new ArrayList<>();
    /** Lines that made no sense, such as the half one of a crash. */
    public int unreadable;

    private RunRecord(String file) {
        this.file = file;
    }

    public static RunRecord read(Path path) throws IOException {
        RunRecord out = new RunRecord(path.getFileName().toString());
        // Not readString: a crash may have cut a letter in half.
        for (String line : new String(Files.readAllBytes(path), java.nio.charset.StandardCharsets.UTF_8).split("\n")) {
            if (line.isBlank()) continue;
            try {
                out.line(JsonParser.parseString(line).getAsJsonObject());
            } catch (JsonParseException | IllegalStateException | UnsupportedOperationException | NullPointerException | NumberFormatException e) {
                out.unreadable++;
            }
        }
        return out;
    }

    private void line(JsonObject line) {
        int t = line.get("t").getAsInt();
        String what = line.get("what").getAsString();
        if (what.equals("run")) {
            began(line, t);
            return;
        }
        switch (what) {
            case "director" -> director = text(line, "mode");
            case "look" -> look(line, t);
            case "fight" -> fight(line, t);
            case "down" -> downs.add(new Down(t, text(line, "player"), text(line, "place"), text(line, "by")));
            case "totals" -> totals(line);
            case "over", "left" -> {
                outcome = text(line, "outcome");
                wools = line.get("wools").getAsInt();
            }
            default -> {}
        }
        ticks = Math.max(ticks, t);
    }

    private void began(JsonObject line, int t) {
        if (id.isEmpty()) {
            id = text(line, "id");
            build = text(line, "build");
            kind = text(line, "kind");
            from = text(line, "from");
            level = text(line, "level");
            at = text(line, "at");
        }
        JsonObject layer = line.getAsJsonObject("layer");
        if (layers.stream().noneMatch(l -> l.get("layer").equals(layer.get("layer")))) layers.add(layer);
        if (!line.get("again").getAsBoolean()) return;
        breaks++;
        // Where they were when it broke off. The last look is from that moment, or up to five seconds older after a crash.
        int end = looks.isEmpty() ? 0 : looks.getLast().tick();
        Look last = looks.stream().filter(l -> l.tick() == end && end > t && (l.fight() || !mainArea(l.place()))).findFirst().orElse(null);
        Fight cut = fights.stream().filter(f -> f.end().equals("left") && f.over() > t).reduce((a, b) -> b).orElse(null);
        if (last != null || cut != null) abandoned.add(new Abandoned(cut != null ? cut.place() : last.place(), cut == null ? "" : cut.id(), ticks - t));
        // Everything after the save never happened.
        looks.removeIf(l -> l.tick() > t);
        fights.removeIf(f -> f.over() > t);
        downs.removeIf(d -> d.tick() > t);
        ticks = t;
        outcome = UNFINISHED;
    }

    /** {@code 1/terraces} on the map The Terraces. */
    public boolean mainArea(String place) {
        return layers.stream().anyMatch(l -> place.equals(l.get("layer").getAsInt() + "/" + l.get("map").getAsString()));
    }

    private void look(JsonObject line, int t) {
        for (Map.Entry<String, JsonElement> e : line.getAsJsonObject("players").entrySet()) {
            JsonObject p = e.getValue().getAsJsonObject();
            looks.add(new Look(t, e.getKey(), text(p, "place"), p.has("ghost"), p.has("fight"), number(p, "health"), number(p, "max"), number(p, "hunger"), number(p, "bullets"),
                    number(p, "healing"), number(p, "food"), number(p, "tokens")));
        }
    }

    private void fight(JsonObject line, int t) {
        Map<String, JsonObject> who = new LinkedHashMap<>();
        line.getAsJsonObject("players").entrySet().forEach(e -> who.put(e.getKey(), e.getValue().getAsJsonObject()));
        fights.add(new Fight(text(line, "place"), text(line, "fight"), line.get("boss").getAsBoolean(), text(line, "end"), t, t - line.get("began").getAsInt(), who));
    }

    private void totals(JsonObject line) {
        Map<String, Map<String, Map<String, Map<String, Double>>>> read = new LinkedHashMap<>();
        for (var player : line.getAsJsonObject("players").entrySet()) {
            Map<String, Map<String, Map<String, Double>>> places = new LinkedHashMap<>();
            for (var place : player.getValue().getAsJsonObject().entrySet()) places.put(place.getKey(), measures(place.getValue().getAsJsonObject()));
            read.put(player.getKey(), places);
        }
        Map<String, Map<String, Double>> shared = measures(line.getAsJsonObject("party"));
        // The last ones count, also when they are smaller: the run went back.
        players.clear();
        players.putAll(read);
        party.clear();
        party.putAll(shared);
    }

    private static Map<String, Map<String, Double>> measures(JsonObject from) {
        Map<String, Map<String, Double>> out = new TreeMap<>();
        for (var measure : from.entrySet()) {
            Map<String, Double> names = new TreeMap<>();
            measure.getValue().getAsJsonObject().entrySet().forEach(e -> names.put(e.getKey(), e.getValue().getAsDouble()));
            out.put(measure.getKey(), names);
        }
        return out;
    }

    private static String text(JsonObject from, String key) {
        return from.has(key) && from.get(key).isJsonPrimitive() ? from.get(key).getAsString() : "";
    }

    private static double number(JsonObject from, String key) {
        return from.has(key) ? from.get(key).getAsDouble() : Double.NaN;
    }

    /** Before and after, from a fight. */
    static double[] pair(JsonObject player, String key) {
        JsonArray pair = player.getAsJsonArray(key);
        return new double[] {pair.get(0).getAsDouble(), pair.get(1).getAsDouble()};
    }

    // ---- Asking ----------------------------------------------------------------------------------

    /** Over all places, by name. */
    public Map<String, Double> of(String player, String measure) {
        Map<String, Double> out = new TreeMap<>();
        players.getOrDefault(player, Map.of()).values().forEach(place -> place.getOrDefault(measure, Map.of()).forEach((name, much) -> out.merge(name, much, Double::sum)));
        return out;
    }

    public double sum(String player, String measure) {
        return of(player, measure).values().stream().mapToDouble(d -> d).sum();
    }

    public double get(String player, String measure, String name) {
        return of(player, measure).getOrDefault(name, 0.0);
    }

    /** Everybody's together. */
    public double sum(String measure) {
        return players.keySet().stream().mapToDouble(p -> sum(p, measure)).sum();
    }

    public Set<String> places() {
        Set<String> out = new HashSet<>();
        players.values().forEach(p -> out.addAll(p.keySet()));
        return out;
    }

    /** What they had when it was over, or the last time somebody looked. */
    public Look last(String player) {
        return looks.stream().filter(l -> l.player().equals(player)).reduce((a, b) -> b).orElse(null);
    }
}
