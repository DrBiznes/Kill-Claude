package com.killclaude.stats;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/** A run nobody played, to see what a file and the report look like without playing one. It is marked, and the report leaves it out unless asked. */
final class MadeUpRun {
    private MadeUpRun() {}

    private static final String HUB = "1/terraces";

    /** @return where it will be */
    static Path write(Random random) {
        String id = new UUID(random.nextLong(), random.nextLong()).toString();
        StatsFile file = new StatsFile(StatsFile.folder().resolve(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")) + "-made_up-" + id.substring(0, 8) + ".jsonl"));
        JsonObject begin = line("run", 0), layer = new JsonObject(), branches = new JsonObject();
        begin.addProperty("format", StatsRecorder.FORMAT);
        begin.addProperty("id", id);
        begin.addProperty("again", false);
        begin.addProperty("at", LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS).toString());
        begin.addProperty("build", "made up");
        begin.addProperty("kind", "made_up");
        begin.addProperty("from", "playground");
        begin.addProperty("level", "");
        layer.addProperty("layer", 1);
        layer.addProperty("map", "terraces");
        layer.addProperty("seed", String.valueOf(random.nextInt(1_000_000)));
        branches.addProperty("greenhouse", "greenhouse");
        layer.add("branches", branches);
        begin.add("layer", layer);
        file.write(begin);

        RunStats stats = new RunStats("");
        PlayerStats player = stats.playerOrNew(new UUID(0, 1));
        double health = 20, bullets = 134, tokens = 0;
        player.at(HUB).add(Measure.FOUND, "bullets/start", bullets);
        int minutes = 18 + random.nextInt(14), began = 0;
        double[] before = {health, bullets};
        for (int second = 5; second <= minutes * 60; second += 5) {
            boolean fight = second % 90 >= 50;
            String place = second > minutes * 20 && second < minutes * 40 ? "1/greenhouse" : HUB;
            Tally at = player.at(place);
            if (second % 90 == 50) {
                began = second;
                before = new double[] {health, bullets};
            }
            double lost = fight && random.nextInt(3) == 0 ? 2 + random.nextInt(4) : 0, back = fight ? 0 : Math.min(1, 20 - health), shots = fight ? Math.min(bullets, 3 + random.nextInt(5)) : 0;
            if (lost >= health) lost = health - 1;
            health += back - lost;
            bullets -= shots;
            at.add(Measure.TIME, "all", 5);
            at.add(Measure.TIME, "gun", 5);
            if (fight) at.add(Measure.TIME, "fight", 5);
            if (health <= 8) at.add(Measure.TIME, "short_health", 5);
            if (health >= 20) at.add(Measure.TIME, "full_health", 5);
            if (bullets < Short.FEW_ROUNDS) at.add(Measure.TIME, "short_bullets", 5);
            at.add(Measure.CARRIED, "six_shooter", 5);
            at.add(Measure.TAKEN, random.nextInt(3) == 0 ? "cursor/cursor_beam" : "token/token_bite", lost);
            at.add(Measure.HEALED, "food", back);
            at.add(Measure.USES, "six_shooter", shots);
            at.add(Measure.USED, "bullets", shots);
            at.add(Measure.DEALT, "six_shooter", shots * 4);
            if (fight && second % 90 == 85) {
                bullets += 24;
                tokens += 20;
                at.add(Measure.KILLS, "token", 6);
                at.add(Measure.FOUND, "bullets/ground", 24);
                at.add(Measure.EARNED, "coins", 20);
                file.write(fight(second, began, place, before, health, bullets));
            }
            if (tokens >= 25 && !fight) {
                tokens -= 10;
                at.add(Measure.SPENT, "small_chest", 10);
                at.add(Measure.OPENED, "small_chest", 1);
            }
            file.write(look(second, place, fight, health, bullets, tokens));
        }
        JsonObject totals = line("totals", minutes * 60), over = line("over", minutes * 60);
        stats.toJson().entrySet().forEach(e -> totals.add(e.getKey(), e.getValue()));
        file.write(totals);
        over.addProperty("outcome", random.nextInt(3) == 0 ? "won" : "wiped");
        over.addProperty("wools", 1 + random.nextInt(2));
        file.write(over);
        return file.path;
    }

    private static JsonObject line(String what, int second) {
        JsonObject line = new JsonObject();
        line.addProperty("what", what);
        line.addProperty("t", second * 20);
        return line;
    }

    private static JsonObject look(int second, String place, boolean fight, double health, double bullets, double tokens) {
        JsonObject line = line("look", second), players = new JsonObject(), one = new JsonObject();
        one.addProperty("place", place);
        one.addProperty("health", health);
        one.addProperty("max", 20);
        one.addProperty("hunger", 20 - second / 60 % 8);
        one.addProperty("bullets", bullets);
        one.addProperty("healing", 1);
        one.addProperty("food", 2);
        if (fight) one.addProperty("fight", true);
        one.addProperty("tokens", tokens);
        players.add("P1", one);
        line.add("players", players);
        return line;
    }

    private static JsonObject fight(int second, int began, String place, double[] before, double health, double bullets) {
        JsonObject line = line("fight", second), players = new JsonObject(), one = new JsonObject();
        line.addProperty("place", place);
        line.addProperty("fight", "made_up");
        line.addProperty("boss", false);
        line.addProperty("end", "won");
        line.addProperty("began", began * 20);
        one.add("health", pair(before[0], health));
        one.add("bullets", pair(before[1], bullets));
        for (String key : List.of("taken", "dealt", "healed", "shots", "downs")) one.addProperty(key, key.equals("taken") ? Math.max(0, before[0] - health) : 0);
        players.add("P1", one);
        line.add("players", players);
        return line;
    }

    private static JsonArray pair(double a, double b) {
        JsonArray out = new JsonArray();
        out.add(a);
        out.add(b);
        return out;
    }
}
