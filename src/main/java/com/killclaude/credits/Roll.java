package com.killclaude.credits;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** What {@code texts/credits.txt} says. The file explains its own format at the top. */
public record Roll(List<String> cards, List<Line> lines) {
    public static final String FILE = "texts/credits.txt";
    private static final Pattern CLAUDE = Pattern.compile("\\bClaude\\b", Pattern.CASE_INSENSITIVE);

    public sealed interface Line {}

    public record Heading(String text) implements Line {}

    public record Job(String role, List<String> names) implements Line {}

    public record Note(String text) implements Line {}

    public record Gap() implements Line {}

    /**
     * @param saved   whether Claude is saved: without it, what gives the ending away is left out
     * @param players who is in the game. With nobody, the jobs that are only theirs are left out
     */
    public static Roll read(List<String> file, boolean saved, List<String> players) {
        List<String> cards = new ArrayList<>();
        List<Line> lines = new ArrayList<>();
        int claudes = 0;
        for (String raw : file) {
            String line = raw.strip();
            if (line.startsWith("#")) continue;
            if (line.startsWith("!")) {
                if (!saved) continue;
                line = line.substring(1).strip();
            }
            if (line.isEmpty()) {
                lines.add(new Gap());
            } else if (line.startsWith("==")) {
                lines.add(new Heading(line.substring(2).strip()));
            } else if (line.startsWith("=")) {
                String card = line.substring(1).strip();
                claudes += claudes(card);
                cards.add(card);
            } else if (line.startsWith("~")) {
                lines.add(new Note(line.substring(1).strip()));
            } else {
                String[] parts = line.split("\\|");
                if (parts.length < 2) throw new IllegalArgumentException("Nobody has this job in the credits: " + line);
                List<String> names = new ArrayList<>();
                for (int i = 1; i < parts.length; i++) {
                    String name = parts[i].strip();
                    if (name.equals("{players}")) {
                        names.addAll(players);
                        continue;
                    }
                    claudes += claudes(name);
                    names.add(name.replace("{claudes}", String.valueOf(claudes)));
                }
                if (!names.isEmpty()) lines.add(new Job(parts[0].strip(), List.copyOf(names)));
            }
        }
        return new Roll(List.copyOf(cards), List.copyOf(lines));
    }

    public static boolean isClaude(String name) {
        return claudes(name) > 0;
    }

    private static int claudes(String text) {
        Matcher found = CLAUDE.matcher(text);
        int n = 0;
        while (found.find()) n++;
        return n;
    }
}
