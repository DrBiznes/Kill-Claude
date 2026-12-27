package com.killclaude.stats.report;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.function.ToDoubleFunction;
import java.util.stream.Stream;

/**
 * One page about many runs: what was plentiful and what ran out, which weapons did the work, what killed people, how long places took,
 * and how this build compares with the one before. It shows; people decide. How it judges is in docs/dev/PLAYTEST_STATS.md.
 */
public final class PlaytestReport {
    /** Under this many runs nothing on the page is more than a hint, and it says so. */
    static final int ENOUGH = 5;
    /** Thrown out of a chest or over a counter, so it can be left lying. The other sources put it into the pack. */
    private static final Set<String> TOSSED = Set.of("small_chest", "large_chest", "golden_chest", "shop", "meal", "supply");
    private static final int BINS = 20;

    /** One player in one run. Most numbers are for each of these. */
    private record Person(RunRecord run, String tag) {
        double sum(String measure) {
            return run.sum(tag, measure);
        }

        double get(String measure, String name) {
            return run.get(tag, measure, name);
        }

        /** Of a kind of supply, from everywhere. */
        double found(String kind) {
            return run.of(tag, "found").entrySet().stream().filter(e -> e.getKey().startsWith(kind + "/")).mapToDouble(Map.Entry::getValue).sum();
        }

        double leftLying(String kind) {
            double tossed = run.of(tag, "found").entrySet().stream().filter(e -> e.getKey().startsWith(kind + "/") && TOSSED.contains(e.getKey().substring(kind.length() + 1)))
                    .mapToDouble(Map.Entry::getValue).sum();
            return Math.max(0, tossed - get("picked", kind));
        }

        double alive() {
            return get("time", "all") - get("time", "ghost");
        }

        /** The share of their time they were like this, in percent. */
        double share(String name) {
            double of = name.endsWith("bullets") ? get("time", "gun") : alive();
            return of <= 0 ? Double.NaN : 100 * get("time", name) / of;
        }

        double atEnd(ToDoubleFunction<RunRecord.Look> what) {
            RunRecord.Look last = run.last(tag);
            return last == null ? Double.NaN : what.applyAsDouble(last);
        }

        boolean gun() {
            return get("time", "gun") > 0;
        }
    }

    private final StringBuilder page = new StringBuilder();
    private final List<RunRecord> runs;
    private final List<Person> people = new ArrayList<>();

    private PlaytestReport(List<RunRecord> runs) {
        this.runs = runs;
        for (RunRecord run : runs) for (String tag : run.players.keySet()) if (run.get(tag, "time", "all") > 0) people.add(new Person(run, tag));
    }

    /** {@code <page> <kinds, by comma> <folder>...} */
    public static void main(String[] args) throws IOException {
        List<Path> folders = Arrays.stream(args).skip(2).map(Path::of).toList();
        Path page = Path.of(args[0]);
        String said = write(page, folders, args[1]);
        System.out.println(said + "\n" + page.toAbsolutePath().toUri());
    }

    /**
     * @param with besides real runs from the hub: {@code playground}, {@code practice}, {@code robot}, {@code made_up}, or {@code all}
     * @return how many runs are in it, in words
     */
    public static String write(Path page, List<Path> folders, String with) throws IOException {
        List<RunRecord> all = new ArrayList<>(), used = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Path folder : folders) {
            if (!Files.isDirectory(folder)) continue;
            try (Stream<Path> files = Files.list(folder)) {
                for (Path file : files.filter(f -> f.getFileName().toString().endsWith(".jsonl")).sorted().toList()) {
                    RunRecord run = RunRecord.read(file);
                    // The same file may be in two folders. One that breaks off before it says anything isn't worth a mention.
                    if (!run.id.isEmpty() && seen.add(run.id)) all.add(run);
                }
            }
        }
        all.sort(Comparator.comparing(run -> run.at));
        Set<String> wanted = new HashSet<>(Arrays.asList(with.split(",")));
        Map<String, Integer> leftOut = new TreeMap<>();
        for (RunRecord run : all) {
            String group = group(run);
            if (group.equals("real") || wanted.contains("all") || wanted.contains(group)) used.add(run);
            else leftOut.merge(group.replace('_', ' '), 1, Integer::sum);
        }
        PlaytestReport report = new PlaytestReport(used);
        report.make(leftOut);
        if (page.toAbsolutePath().getParent() != null) Files.createDirectories(page.toAbsolutePath().getParent());
        Files.writeString(page, report.page);
        return used.size() + (used.size() == 1 ? " run" : " runs") + (leftOut.isEmpty() ? "" : ", left out: " + leftOut);
    }

    /** A real run that was started in the playground is a group of its own. */
    static String group(RunRecord run) {
        return run.kind.equals("real") && run.from.equals("playground") ? "playground" : run.kind;
    }

    // ---- The page --------------------------------------------------------------------------------

    private void make(Map<String, Integer> leftOut) {
        page.append("<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"utf-8\"><meta name=\"viewport\" content=\"width=device-width\"><title>Kill Claude playtests</title><style>")
                .append(STYLE).append("</style></head><body><main><h1>Kill Claude playtests</h1>");
        if (people.isEmpty()) {
            note("No runs yet." + leftOutText(leftOut));
            page.append("</main></body></html>");
            return;
        }
        String builds = runs.stream().map(r -> r.build).distinct().reduce((a, b) -> b).orElse("");
        note(runs.size() + (runs.size() == 1 ? " run" : " runs") + ", " + runs.getFirst().at.replace('T', ' ') + " to " + runs.getLast().at.replace('T', ' ') + ". Newest build: " + builds + "."
                + leftOutText(leftOut));
        long unreal = runs.stream().filter(r -> !group(r).equals("real") && !group(r).equals("playground")).count();
        if (unreal > 0) page.append("<p class=\"warn\">⚠ ").append(unreal).append(" of them ").append(unreal == 1 ? "isn't" : "aren't")
                .append(" people playing for real (robots, practice or made up). They show that the page works, not how the game plays.</p>");
        // Never mixed: the same difficulty number comes with harder hits on another level.
        Map<String, List<RunRecord>> levels = new TreeMap<>();
        for (RunRecord run : runs) levels.computeIfAbsent(run.level, k -> new ArrayList<>()).add(run);
        for (Map.Entry<String, List<RunRecord>> level : levels.entrySet()) {
            if (levels.size() > 1) page.append("<h1 class=\"level\">").append(level.getKey().isEmpty() ? "No level" : "Level: " + esc(levelName(level.getKey()))).append("</h1>");
            PlaytestReport part = new PlaytestReport(level.getValue());
            if (!part.people.isEmpty()) part.about();
            page.append(part.page);
        }
        page.append("</main><div id=\"tip\" hidden></div><script>").append(SCRIPT).append("</script></body></html>");
    }

    private void about() {
        if (runs.size() < ENOUGH) page.append("<p class=\"warn\">⚠ Only ").append(runs.size()).append(runs.size() == 1 ? " run" : " runs").append(". Take everything here as a hint: it needs at least ")
                .append(ENOUGH).append(" to mean something.</p>");
        tiles();
        verdicts();
        overTime();
        supplies();
        health();
        fights();
        deaths();
        weapons();
        places();
        loot();
        tokens();
        builds();
        list();
    }

    private static String leftOutText(Map<String, Integer> leftOut) {
        if (leftOut.isEmpty()) return "";
        List<String> parts = leftOut.entrySet().stream().map(e -> e.getValue() + " " + e.getKey()).toList();
        return " Left out: " + String.join(", ", parts) + ". To count them, run it with -Pwith=all.";
    }

    private void tiles() {
        long won = count("won");
        page.append("<div class=\"tiles\">");
        tile("Won", won + " of " + runs.size());
        tile("Everybody died", String.valueOf(count("wiped")));
        tile("Given up", String.valueOf(count("quit")));
        tile("Put aside or cut off", String.valueOf(count("left") + count(RunRecord.UNFINISHED)));
        tile("Length of a run, median", clock(median(runs.stream().map(r -> r.ticks / 20.0).toList())));
        tile("Times down, per player", number(mean(people, p -> p.sum("downs"))));
        page.append("</div>");
    }

    private long count(String outcome) {
        return runs.stream().filter(r -> r.outcome.equals(outcome)).count();
    }

    private void tile(String label, String value) {
        page.append("<div class=\"tile\"><span>").append(esc(label)).append("</span><b>").append(esc(value)).append("</b></div>");
    }

    // ---- Too much or too little ------------------------------------------------------------------

    private void verdicts() {
        head("Too much or too little", "Judged from the median player. Each line says how many runs it stands on.");
        page.append("<ul class=\"verdicts\">");
        List<Person> gunners = people.stream().filter(Person::gun).toList();
        if (gunners.isEmpty()) {
            verdict("Bullets", "nobody had a gun", "", gunners);
        } else {
            double little = med(gunners, p -> p.share("short_bullets")), many = med(gunners, p -> p.share("many_bullets"));
            verdict("Bullets", little > 20 ? "ran short" : little < 5 && many > 60 ? "too many" : "about right",
                    "short " + percent(little) + " of the time, plenty " + percent(many) + "; found " + number(med(gunners, p -> p.found("bullets"))) + ", shot "
                            + number(med(gunners, p -> p.get("used", "bullets"))) + ", " + number(med(gunners, p -> p.atEnd(RunRecord.Look::bullets))) + " left at the end", gunners);
        }
        double low = med(people, p -> p.share("short_health")), full = med(people, p -> p.share("full_health"));
        verdict("Health", low > 20 ? "ran short" : low < 3 && full > 70 ? "too much" : "about right",
                "low " + percent(low) + " of the time, full " + percent(full) + "; lost " + number(med(people, p -> p.sum("taken"))) + ", got back " + number(med(people, p -> p.sum("healed"))), people);
        double hungry = med(people, p -> p.share("short_food")), spare = med(people, p -> p.atEnd(RunRecord.Look::food));
        verdict("Food", hungry > 20 ? "ran short" : hungry < 2 && spare >= 4 ? "too much" : "about right",
                "hungry " + percent(hungry) + " of the time; ate " + number(med(people, p -> p.get("used", "food"))) + ", " + number(spare) + " left at the end", people);
        double earned = med(people, p -> p.sum("earned")), left = med(people, p -> p.atEnd(RunRecord.Look::tokens));
        double over = earned <= 0 ? 0 : 100 * left / earned;
        verdict("Tokens", over > 40 ? "too many" : over < 5 && earned > 0 ? "all spent" : "about right",
                "earned " + number(earned) + ", spent " + number(med(people, p -> p.sum("spent"))) + ", " + number(left) + " left at the end", people);
        page.append("</ul>");
    }

    private void verdict(String what, String how, String why, List<Person> of) {
        long n = of.stream().map(Person::run).distinct().count();
        String mark = switch (how) {
            case "ran short" -> "▼";
            case "too many", "too much" -> "▲";
            default -> "●";
        };
        page.append("<li><b>").append(what).append("</b> <span class=\"mark\">").append(mark).append(' ').append(esc(how)).append("</span><span class=\"why\">").append(esc(why)).append("</span><span class=\"n\">")
                .append(n).append(n == 1 ? " run" : " runs").append(n < ENOUGH ? ", too few to go by" : "").append("</span></li>");
    }

    private void overTime() {
        head("Through a run", "From the first moment to the last. The line is the median player, the band the middle half.");
        page.append("<div class=\"charts\">");
        chart("Bullets, loaded ones included", RunRecord.Look::bullets);
        chart("Health, % of full", l -> 100 * l.health() / l.max());
        chart("Food bar", RunRecord.Look::hunger);
        chart("Tokens in the purse", RunRecord.Look::tokens);
        page.append("</div>");
    }

    private void chart(String title, ToDoubleFunction<RunRecord.Look> what) {
        List<List<Double>> bins = new ArrayList<>();
        for (int i = 0; i < BINS; i++) bins.add(new ArrayList<>());
        for (Person person : people) {
            // One number for each player and bin, or a long run would count for more.
            double[] sum = new double[BINS];
            int[] n = new int[BINS];
            for (RunRecord.Look look : person.run().looks) {
                double value = what.applyAsDouble(look);
                if (!look.player().equals(person.tag()) || look.ghost() || !Double.isFinite(value)) continue;
                int bin = Math.min(BINS - 1, look.tick() * BINS / Math.max(1, person.run().ticks));
                sum[bin] += value;
                n[bin]++;
            }
            for (int i = 0; i < BINS; i++) if (n[i] > 0) bins.get(i).add(sum[i] / n[i]);
        }
        double top = nice(bins.stream().filter(b -> !b.isEmpty()).mapToDouble(b -> quantile(b, 0.75)).max().orElse(0));
        int w = 420, h = 170, l = 40, r = 10, t = 10, b = 24;
        StringBuilder line = new StringBuilder(), up = new StringBuilder(), dots = new StringBuilder();
        List<String> down = new ArrayList<>();
        for (int i = 0; i < BINS; i++) {
            List<Double> bin = bins.get(i);
            if (bin.isEmpty()) continue;
            double x = l + (i + 0.5) * (w - l - r) / BINS;
            Function<Double, String> at = v -> fixed(x) + "," + fixed(h - b - (h - t - b) * Math.min(1, v / top)) + " ";
            line.append(at.apply(median(bin)));
            up.append(at.apply(quantile(bin, 0.75)));
            down.add(at.apply(quantile(bin, 0.25)));
            dots.append("<rect class=\"hit\" x=\"").append(fixed(x - (w - l - r) / 2.0 / BINS)).append("\" y=\"").append(t).append("\" width=\"").append(fixed((w - l - r) / (double) BINS)).append("\" height=\"")
                    .append(h - t - b).append("\" data-tip=\"").append((i * 100 / BINS)).append(" to ").append((i + 1) * 100 / BINS).append("% of the run: ").append(number(median(bin))).append(", middle half ")
                    .append(number(quantile(bin, 0.25))).append(" to ").append(number(quantile(bin, 0.75))).append("\"/>");
        }
        Collections.reverse(down);
        page.append("<figure><figcaption>").append(esc(title)).append("</figcaption><svg viewBox=\"0 0 ").append(w).append(' ').append(h).append("\" role=\"img\" aria-label=\"").append(esc(title)).append("\">");
        for (int i = 0; i <= 2; i++) {
            double y = h - b - (h - t - b) * i / 2.0;
            page.append("<line class=\"").append(i == 0 ? "base" : "grid").append("\" x1=\"").append(l).append("\" x2=\"").append(w - r).append("\" y1=\"").append(fixed(y)).append("\" y2=\"").append(fixed(y))
                    .append("\"/><text x=\"").append(l - 6).append("\" y=\"").append(fixed(y + 4)).append("\" text-anchor=\"end\">").append(number(top * i / 2)).append("</text>");
        }
        page.append("<text x=\"").append(l).append("\" y=\"").append(h - 6).append("\">start</text><text x=\"").append(w - r).append("\" y=\"").append(h - 6).append("\" text-anchor=\"end\">end</text>");
        page.append("<polygon class=\"band\" points=\"").append(up).append(String.join("", down)).append("\"/><polyline class=\"line\" points=\"").append(line).append("\"/>").append(dots).append("</svg></figure>");
    }

    private void supplies() {
        head("Supplies", "For each player and run, on average. Left lying: came out of a chest or over a counter and was never picked up.");
        List<List<String>> rows = new ArrayList<>();
        for (String kind : List.of("bullets", "healing", "food")) {
            List<Person> who = kind.equals("bullets") ? people.stream().filter(Person::gun).toList() : people;
            if (who.isEmpty()) continue;
            ToDoubleFunction<RunRecord.Look> held = kind.equals("bullets") ? RunRecord.Look::bullets : kind.equals("healing") ? RunRecord.Look::healing : RunRecord.Look::food;
            Map<String, Double> from = new TreeMap<>();
            for (Person p : who) p.run().of(p.tag(), "found").forEach((name, much) -> {
                if (name.startsWith(kind + "/")) from.merge(name.substring(kind.length() + 1), much / who.size(), Double::sum);
            });
            rows.add(List.of(name(kind), number(mean(who, p -> p.found(kind))), number(mean(who, p -> p.get("used", kind))), number(mean(who, p -> p.leftLying(kind))), number(mean(who, p -> p.atEnd(held))),
                    top(from, 6)));
        }
        table(List.of("", "Found", "Used", "Left lying", "Held at the end", "Where from"), rows);
        double fell = runs.stream().mapToDouble(r -> r.party.getOrDefault("fell", Map.of()).getOrDefault("bullets", 0.0)).sum();
        double got = people.stream().mapToDouble(p -> p.get("found", "bullets/ground")).sum();
        if (fell > 0) note("Of " + number(fell) + " bullets that enemies dropped, " + number(got) + " were picked up.");
    }

    private void health() {
        head("Health that came back", "By source, for each player and run.");
        bars("healed", "Health", 10);
        double over = mean(people, p -> p.get("wasted", "health")), eaten = mean(people, p -> p.get("wasted", "food"));
        note("Wasted for each player and run: " + number(over) + " health healed over the top, " + number(eaten) + " food points eaten over the top.");
    }

    // ---- Fights and deaths -----------------------------------------------------------------------

    private void fights() {
        head("Fights", "Medians. Health and bullets are before and after, for each player who was in it.");
        Map<String, List<RunRecord.Fight>> by = new TreeMap<>();
        for (RunRecord run : runs) for (RunRecord.Fight fight : run.fights) by.computeIfAbsent(fight.place() + "|" + fight.id(), k -> new ArrayList<>()).add(fight);
        List<List<String>> rows = new ArrayList<>();
        by.values().stream().sorted(Comparator.comparingDouble((List<RunRecord.Fight> f) -> -of(f, "taken"))).forEach(all -> {
            RunRecord.Fight one = all.getFirst();
            long won = all.stream().filter(f -> f.end().equals("won")).count();
            rows.add(List.of(name(one.id()) + (one.boss() ? " (boss)" : ""), name(one.place()), String.valueOf(all.size()), won + " of " + all.size(), clock(median(all.stream().map(f -> f.ticks() / 20.0).toList())),
                    number(of(all, "taken")), change(all, "health"), change(all, "bullets"), number(all.stream().flatMap(f -> f.players().values().stream()).mapToDouble(p -> p.get("downs").getAsDouble()).sum())));
        });
        table(List.of("Fight", "Where", "Times", "Won", "Length", "Health lost", "Health", "Bullets", "Downs, all"), rows);
    }

    private static double of(List<RunRecord.Fight> fights, String key) {
        return median(fights.stream().flatMap(f -> f.players().values().stream()).map(p -> p.get(key).getAsDouble()).toList());
    }

    private static String change(List<RunRecord.Fight> fights, String key) {
        List<double[]> pairs = fights.stream().flatMap(f -> f.players().values().stream()).map(p -> RunRecord.pair(p, key)).toList();
        return number(median(pairs.stream().map(p -> p[0]).toList())) + " → " + number(median(pairs.stream().map(p -> p[1]).toList()));
    }

    private void deaths() {
        head("What hurt and what killed", "Health lost is for each player and run. Downs and second chances used are all of them together.");
        Map<String, double[]> by = new TreeMap<>();
        for (Person p : people) {
            p.run().of(p.tag(), "taken").forEach((name, much) -> by.computeIfAbsent(name, k -> new double[3])[0] += much / people.size());
            p.run().of(p.tag(), "downs").forEach((name, much) -> by.computeIfAbsent(name, k -> new double[3])[1] += much);
            p.run().of(p.tag(), "spared").forEach((name, much) -> by.computeIfAbsent(name, k -> new double[3])[2] += much);
        }
        double most = by.values().stream().mapToDouble(v -> v[0]).max().orElse(1);
        List<List<String>> rows = new ArrayList<>();
        by.entrySet().stream().sorted(Comparator.comparingDouble(e -> -e.getValue()[0] - 1000 * e.getValue()[1])).limit(20).forEach(e -> {
            String[] who = e.getKey().split("/", 2);
            double[] v = e.getValue();
            rows.add(List.of(name(who[0]), who.length > 1 ? name(who[1]) : "", bar(v[0], most), number(v[1]), number(v[2])));
        });
        table(List.of("By", "With", "Health lost", "Downs", "Second chances"), rows);
        Map<String, Integer> gaveUp = new TreeMap<>();
        for (RunRecord run : runs) for (RunRecord.Abandoned a : run.abandoned) gaveUp.merge(name(a.place()) + (a.fight().isEmpty() ? "" : ", in the fight " + name(a.fight())), 1, Integer::sum);
        if (!gaveUp.isEmpty()) note("Quit in the middle and went back to before it: " + String.join("; ", gaveUp.entrySet().stream().map(e -> e.getKey() + " (" + e.getValue() + ")").toList()) + ".");
    }

    // ---- Weapons, places, loot -------------------------------------------------------------------

    private void weapons() {
        head("Weapons", "Damage is the health it took off enemies. A minute counts while the weapon is in the pack, used or not.");
        record Sum(double[] v) {}
        Map<String, Sum> by = new TreeMap<>();
        Function<String, double[]> at = name -> by.computeIfAbsent(name, k -> new Sum(new double[5])).v();
        for (Person p : people) {
            Map<String, Double> dealt = p.run().of(p.tag(), "dealt"), uses = p.run().of(p.tag(), "uses"), carried = p.run().of(p.tag(), "carried");
            dealt.forEach((name, much) -> at.apply(name)[0] += much);
            uses.forEach((name, much) -> at.apply(name)[1] += much);
            carried.forEach((name, much) -> {
                double[] v = at.apply(name);
                v[2] += much;
                v[3]++;
                if (!uses.containsKey(name) && !dealt.containsKey(name)) v[4]++;
            });
        }
        double all = Math.max(1, by.values().stream().mapToDouble(s -> s.v()[0]).sum()), most = by.values().stream().mapToDouble(s -> s.v()[0]).max().orElse(1);
        List<List<String>> rows = new ArrayList<>();
        by.entrySet().stream().sorted(Comparator.comparingDouble(e -> -e.getValue().v()[0])).forEach(e -> {
            double[] v = e.getValue().v();
            rows.add(List.of(name(e.getKey()), bar(v[0], most), percent(100 * v[0] / all), number(v[1]), v[2] > 0 ? number(v[0] / (v[2] / 60)) : "", v[3] > 0 ? number(v[3]) : "", v[4] > 0 ? number(v[4]) : ""));
        });
        table(List.of("Weapon", "Damage", "Share", "Uses", "Damage a minute", "Players who had it", "Never used it"), rows);
    }

    private void places() {
        head("Places", "Medians for each player who went there.");
        Map<String, List<Map<String, Map<String, Double>>>> by = new TreeMap<>();
        for (Person p : people) p.run().players.get(p.tag()).forEach((place, measures) -> {
            if (measures.getOrDefault("time", Map.of()).getOrDefault("all", 0.0) > 0) by.computeIfAbsent(place, k -> new ArrayList<>()).add(measures);
        });
        List<List<String>> rows = new ArrayList<>();
        by.forEach((place, all) -> {
            Function<String, Double> sum = m -> median(all.stream().map(p -> p.getOrDefault(m, Map.of()).values().stream().mapToDouble(d -> d).sum()).toList());
            Function<String, Double> time = n -> median(all.stream().map(p -> 100 * p.get("time").getOrDefault(n, 0.0) / p.get("time").get("all")).toList());
            double shots = median(all.stream().map(p -> p.getOrDefault("used", Map.of()).getOrDefault("bullets", 0.0)).toList());
            double found = median(all.stream().map(p -> p.getOrDefault("found", Map.of()).entrySet().stream().filter(e -> e.getKey().startsWith("bullets/")).mapToDouble(Map.Entry::getValue).sum()).toList());
            double downs = all.stream().mapToDouble(p -> p.getOrDefault("downs", Map.of()).values().stream().mapToDouble(d -> d).sum()).sum();
            rows.add(List.of(name(place), String.valueOf(all.size()), clock(median(all.stream().map(p -> p.get("time").get("all")).toList())), percent(time.apply("fight")), number(sum.apply("kills")),
                    number(sum.apply("taken")), number(sum.apply("healed")), number(found), number(shots), percent(time.apply("short_health")), percent(time.apply("short_bullets")), number(downs)));
        });
        table(List.of("Place", "Players", "Time", "In fights", "Enemies", "Health lost", "Got back", "Bullets found", "Shot", "Low health", "Short of bullets", "Downs, all"), rows);
    }

    private void loot() {
        head("Chests and the shop", "Each player opens and buys for themselves, so every chest counts once for each. Left counts only runs that are over.");
        table(List.of("Chest", "Opened", "Left shut", "Opened"), pairs("opened", "left_shut"));
        table(List.of("In the shop", "Bought", "Not bought", "Bought"), pairs("bought", "not_bought"));
        Map<String, Double> got = total("got"), dropped = total("dropped");
        if (!got.isEmpty()) note("Given most often: " + top(got, 12) + ".");
        if (!dropped.isEmpty()) note("Thrown away most often: " + top(dropped, 12) + ".");
    }

    private List<List<String>> pairs(String yes, String no) {
        Map<String, Double> a = total(yes), b = total(no);
        Set<String> names = new java.util.TreeSet<>(a.keySet());
        names.addAll(b.keySet());
        return names.stream().map(n -> {
            double had = a.getOrDefault(n, 0.0), left = b.getOrDefault(n, 0.0);
            // What can't be left has no share: a meal is there for anybody at any time.
            return List.of(name(n), number(had), left > 0 ? number(left) : "", left > 0 ? percent(100 * had / (had + left)) : "");
        }).toList();
    }

    private Map<String, Double> total(String measure) {
        Map<String, Double> out = new TreeMap<>();
        for (Person p : people) p.run().of(p.tag(), measure).forEach((name, much) -> out.merge(name, much, Double::sum));
        return out;
    }

    private void tokens() {
        head("Tokens earned", "By source, for each player and run.");
        bars("earned", "Tokens", 12);
        head("Tokens spent", "By what they went into, for each player and run.");
        bars("spent", "Tokens", 12);
    }

    private void bars(String measure, String unit, int limit) {
        Map<String, Double> all = total(measure);
        double most = all.values().stream().mapToDouble(d -> d).max().orElse(1) / people.size();
        table(List.of("", unit), all.entrySet().stream().sorted(Map.Entry.<String, Double>comparingByValue().reversed()).limit(limit)
                .map(e -> List.of(name(e.getKey()), bar(e.getValue() / people.size(), most))).toList());
    }

    // ---- Builds and runs -------------------------------------------------------------------------

    private void builds() {
        // In the order they were first played.
        Map<String, List<Person>> by = new LinkedHashMap<>();
        for (Person p : people) by.computeIfAbsent(p.run().build, k -> new ArrayList<>()).add(p);
        if (by.size() < 2) return;
        List<String> names = new ArrayList<>(by.keySet());
        String is = names.getLast(), was = names.get(names.size() - 2);
        head("This build and the one before", "");
        Map<String, Function<List<Person>, String>> what = new LinkedHashMap<>();
        what.put("Runs", p -> String.valueOf(p.stream().map(Person::run).distinct().count()));
        what.put("Won", p -> percent(100.0 * p.stream().map(Person::run).distinct().filter(r -> r.outcome.equals("won")).count() / p.stream().map(Person::run).distinct().count()));
        what.put("Length", p -> clock(median(p.stream().map(Person::run).distinct().map(r -> r.ticks / 20.0).toList())));
        what.put("Downs per player", p -> number(mean(p, x -> x.sum("downs"))));
        what.put("Time with low health", p -> percent(med(p, x -> x.share("short_health"))));
        what.put("Time short of bullets", p -> percent(med(p, x -> x.share("short_bullets"))));
        what.put("Time with plenty of bullets", p -> percent(med(p, x -> x.share("many_bullets"))));
        what.put("Time hungry", p -> percent(med(p, x -> x.share("short_food"))));
        what.put("Tokens earned", p -> number(med(p, x -> x.sum("earned"))));
        what.put("Tokens left at the end", p -> number(med(p, x -> x.atEnd(RunRecord.Look::tokens))));
        table(List.of("", was, is), what.entrySet().stream().map(e -> List.of(e.getKey(), e.getValue().apply(by.get(was)), e.getValue().apply(by.get(is)))).toList());
        int fewest = names.subList(names.size() - 2, names.size()).stream().mapToInt(n -> (int) by.get(n).stream().map(Person::run).distinct().count()).min().orElse(0);
        if (fewest < ENOUGH) note("One of the two has only " + fewest + (fewest == 1 ? " run" : " runs") + ", so a difference here may be chance.");
    }

    private void list() {
        head("The runs", "");
        List<List<String>> rows = new ArrayList<>();
        for (RunRecord run : runs) {
            String map = run.layers.isEmpty() ? "" : String.join(", ", run.layers.stream().map(l -> name(l.get("map").getAsString()) + " " + l.get("seed").getAsString()).toList());
            String kind = group(run).equals("real") ? "" : group(run).replace('_', ' ');
            rows.add(List.of(run.at.replace('T', ' '), map, String.valueOf(run.players.size()), name(run.outcome), clock(run.ticks / 20.0), String.valueOf(run.wools), number(run.sum("downs")), levelName(run.level),
                    run.director, kind, run.build, run.file));
        }
        table(List.of("When", "Map and seed", "Players", "End", "Length", "Wools placed", "Downs", "Level", "Director", "Kind", "Build", "File"), rows);
    }

    // ---- Pieces ----------------------------------------------------------------------------------

    private void head(String title, String sub) {
        page.append("<h2>").append(esc(title)).append("</h2>");
        if (!sub.isEmpty()) note(sub);
    }

    private void note(String text) {
        page.append("<p class=\"note\">").append(esc(text)).append("</p>");
    }

    /** A cell that starts with a tag of ours is already HTML; everything else is escaped. */
    private void table(List<String> head, List<List<String>> rows) {
        if (rows.isEmpty()) {
            note("Nothing yet.");
            return;
        }
        page.append("<div class=\"wide\"><table><thead><tr>");
        head.forEach(h -> page.append("<th>").append(esc(h)).append("</th>"));
        page.append("</tr></thead><tbody>");
        for (List<String> row : rows) {
            page.append("<tr>");
            for (String cell : row) page.append("<td>").append(cell.startsWith(BAR) ? cell : esc(cell)).append("</td>");
            page.append("</tr>");
        }
        page.append("</tbody></table></div>");
    }

    private static final String BAR = "<span class=\"bar\"";

    private static String bar(double much, double most) {
        return BAR + "><i style=\"width:" + fixed(most <= 0 ? 0 : 120 * much / most) + "px\"></i>" + number(much) + "</span>";
    }

    private static String top(Map<String, Double> from, int limit) {
        return String.join(", ", from.entrySet().stream().sorted(Map.Entry.<String, Double>comparingByValue().reversed()).limit(limit).map(e -> name(e.getKey()) + " " + number(e.getValue())).toList());
    }

    /** {@code 1/hall_monitor} is Hall monitor: which layer it was is clear from the place. */
    static String name(String id) {
        String text = id.replaceFirst("^1/", "").replaceFirst("^(\\d+)/", "Layer $1: ").replace('/', ' ').replace('_', ' ');
        return text.isEmpty() ? "" : Character.toUpperCase(text.charAt(0)) + text.substring(1);
    }

    /** What the game calls it ({@code killclaude.temperature.<id>}). The page is made without the game, so it can't ask. */
    private static String levelName(String id) {
        return switch (id) {
            case "cool" -> "Chilled";
            case "warm" -> "Toasty";
            case "hot" -> "Meltdown";
            default -> name(id);
        };
    }

    private static String number(double much) {
        if (!Double.isFinite(much)) return "–";
        return much != 0 && Math.abs(much) < 10 && Math.abs(much - Math.rint(much)) > 0.05 ? String.format(Locale.ROOT, "%.1f", much) : String.format(Locale.ROOT, "%,d", Math.round(much));
    }

    private static String percent(double much) {
        return Double.isFinite(much) ? Math.round(much) + "%" : "–";
    }

    private static String clock(double seconds) {
        return Double.isFinite(seconds) ? String.format(Locale.ROOT, "%d:%02d", (int) seconds / 60, (int) seconds % 60) : "–";
    }

    private static String fixed(double much) {
        return String.format(Locale.ROOT, "%.1f", much);
    }

    private static String esc(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    /** The next round number an axis can end at. */
    private static double nice(double top) {
        if (top <= 0) return 1;
        double ten = Math.pow(10, Math.floor(Math.log10(top)));
        for (double step : new double[] {1, 2, 4, 5, 10}) if (top <= step * ten) return step * ten;
        return 10 * ten;
    }

    private static double med(List<Person> of, ToDoubleFunction<Person> what) {
        return median(of.stream().map(what::applyAsDouble).toList());
    }

    private static double mean(List<Person> of, ToDoubleFunction<Person> what) {
        return of.stream().mapToDouble(what).filter(Double::isFinite).average().orElse(Double.NaN);
    }

    static double median(List<Double> of) {
        return quantile(of, 0.5);
    }

    static double quantile(List<Double> of, double q) {
        double[] sorted = of.stream().mapToDouble(d -> d).filter(Double::isFinite).sorted().toArray();
        if (sorted.length == 0) return Double.NaN;
        double at = q * (sorted.length - 1);
        int below = (int) at;
        return below + 1 < sorted.length ? sorted[below] + (at - below) * (sorted[below + 1] - sorted[below]) : sorted[below];
    }

    private static final String STYLE = """
            :root{--page:#f9f9f9;--card:#fff;--ink:#191919;--soft:#666;--grid:#e7e7e7;--base:#c2c2c2;--mark:#257de0}
            @media(prefers-color-scheme:dark){:root{--page:#0b0b0b;--card:#191919;--ink:#efefef;--soft:#9c9c9c;--grid:#303030;--base:#474747;--mark:#338ced}}
            body{margin:0;background:var(--page);color:var(--ink);font:15px/1.5 system-ui,sans-serif}
            main{max-width:1080px;margin:0 auto;padding:32px 20px 80px}
            h1{font-size:28px;margin:0}.level{margin-top:56px}h2{font-size:19px;margin:40px 0 4px}
            .note{color:var(--soft);margin:4px 0 12px;max-width:75ch}
            .warn{border:1px solid var(--base);border-radius:6px;padding:8px 12px}
            .tiles{display:grid;grid-template-columns:repeat(auto-fit,minmax(150px,1fr));gap:10px;margin:20px 0}
            .tile{background:var(--card);border-radius:8px;padding:12px 14px}.tile span{display:block;color:var(--soft);font-size:13px}.tile b{font-size:22px;font-weight:600}
            .verdicts{list-style:none;margin:0;padding:0;background:var(--card);border-radius:8px}
            .verdicts li{display:grid;grid-template-columns:80px 120px 1fr auto;gap:12px;padding:10px 14px;border-top:1px solid var(--grid)}.verdicts li:first-child{border:0}
            .verdicts .n{color:var(--soft);font-size:13px}.mark{font-weight:600}
            .charts{display:grid;grid-template-columns:repeat(auto-fit,minmax(340px,1fr));gap:12px}
            figure{margin:0;background:var(--card);border-radius:8px;padding:12px}figcaption{font-weight:600;margin-bottom:4px}
            svg{width:100%;display:block}svg text{fill:var(--soft);font-size:12px}
            .grid{stroke:var(--grid)}.base{stroke:var(--base)}.band{fill:var(--mark);opacity:.12}
            .line{fill:none;stroke:var(--mark);stroke-width:2;stroke-linejoin:round;stroke-linecap:round}
            .hit{fill:transparent}.hit:hover{fill:var(--soft);opacity:.15}
            .wide{overflow-x:auto;background:var(--card);border-radius:8px;margin-bottom:12px}
            table{border-collapse:collapse;width:100%;font-size:14px}th,td{text-align:left;padding:6px 12px;vertical-align:top;font-variant-numeric:tabular-nums}
            th{color:var(--soft);font-weight:500;white-space:nowrap}td{border-top:1px solid var(--grid)}
            .bar{display:inline-flex;align-items:center;gap:8px;white-space:nowrap}.bar i{height:12px;background:var(--mark);border-radius:0 4px 4px 0}
            #tip{position:fixed;background:var(--ink);color:var(--card);padding:4px 8px;border-radius:4px;font-size:13px;pointer-events:none;max-width:260px}
            @media(max-width:640px){.verdicts li{grid-template-columns:80px 1fr}.verdicts .why,.verdicts .n{grid-column:1/-1}}
            """;

    private static final String SCRIPT = """
            const tip=document.getElementById('tip');
            document.addEventListener('mousemove',e=>{const t=e.target.dataset&&e.target.dataset.tip;tip.hidden=!t;if(!t)return;tip.textContent=t;
            tip.style.left=Math.min(e.clientX+12,innerWidth-270)+'px';tip.style.top=e.clientY+14+'px'});
            """;
}
