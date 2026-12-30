package com.killclaude.changelog;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.jetbrains.annotations.Nullable;

/**
 * What {@code docs/CHANGELOG.md} says, for players (docs/HUD_AND_UI.md §6c). The build copies the file into the jar from its first
 * version on; this reads its Markdown and leaves out what only we need: commit ids and links into our own docs.
 */
public record Changelog(List<Version> versions) {
    public static final String FILE = "texts/changelog.md";

    /**
     * One {@code ##} section.
     *
     * @param name  the version, or for the one still being made the version it comes after
     * @param date  as written, or empty
     * @param wip   "After ..., being made": what the next build will have
     */
    public record Version(String name, String date, boolean wip, List<Block> blocks) {}

    public sealed interface Block {}

    /** A line that is bold from end to end: the name of a group of changes. */
    public record Heading(String text) implements Block {}

    /**
     * One change.
     *
     * @param depth 0, or 1 and 2 for a list inside a list
     * @param fix   marked {@code **(fix)**}: it mends something a playtest found
     */
    public record Item(int depth, boolean fix, List<Run> text) implements Block {}

    /** A paragraph outside any list. */
    public record Text(List<Run> text) implements Block {}

    /** A piece of a sentence. @param strong whether it was bold */
    public record Run(String text, boolean strong) {}

    private static final Pattern ITEM = Pattern.compile("^(\\s*)[-*] +(.*)$");
    private static final Pattern WIP = Pattern.compile("^After +(.+?), +being made$", Pattern.CASE_INSENSITIVE);
    private static final Pattern FIX = Pattern.compile("\\*\\*\\(fix\\)\\*\\*", Pattern.CASE_INSENSITIVE);
    /** Round brackets around a piece of code, which so far has always been a commit. */
    private static final Pattern CODE_ASIDE = Pattern.compile("\\s*\\([^()`]*`[^`]*`[^()]*\\)");
    private static final Pattern COMMIT = Pattern.compile("\\s*`[0-9a-f]{7,40}`");
    private static final Pattern LINK = Pattern.compile("\\[([^\\]]*)]\\(([^)\\s]*)\\)");
    private static final Pattern EMPHASIS = Pattern.compile("(?<![*\\w])\\*([^*\\s](?:[^*]*[^*\\s])?)\\*(?![*\\w])");

    public static Changelog read(List<String> file) {
        List<Version> versions = new ArrayList<>();
        List<Block> blocks = null;
        // The block that a line without a mark of its own goes on with.
        StringBuilder open = null;
        int depth = -1;
        for (String raw : file) {
            String line = raw.stripTrailing();
            Matcher item = ITEM.matcher(line);
            boolean heading = line.startsWith("#");
            if (heading || line.isBlank() || item.matches() || boldOnly(line) != null) {
                close(blocks, open, depth);
                open = null;
            }
            if (line.startsWith("## ")) {
                blocks = new ArrayList<>();
                versions.add(version(clean(line.substring(3)), blocks));
            } else if (heading || line.isBlank() || blocks == null) {
                // Deeper and shallower headings have no meaning here, and what stands before the first version is ours.
            } else if (item.matches()) {
                open = new StringBuilder(item.group(2));
                depth = Math.min(2, item.group(1).replace("\t", "  ").length() / 2);
            } else if (boldOnly(line) != null) {
                blocks.add(new Heading(boldOnly(line)));
            } else if (open != null) {
                open.append(' ').append(line.strip());
            } else {
                open = new StringBuilder(line.strip());
                depth = -1;
            }
        }
        close(blocks, open, depth);
        return new Changelog(List.copyOf(versions));
    }

    private static Version version(String title, List<Block> blocks) {
        Matcher wip = WIP.matcher(title);
        if (wip.matches()) return new Version(wip.group(1), "", true, blocks);
        int comma = title.indexOf(',');
        return comma < 0 ? new Version(title, "", false, blocks) : new Version(title.substring(0, comma).strip(), title.substring(comma + 1).strip(), false, blocks);
    }

    private static void close(@Nullable List<Block> blocks, @Nullable StringBuilder open, int depth) {
        if (blocks == null || open == null) return;
        String text = open.toString();
        boolean fix = FIX.matcher(text).find();
        List<Run> runs = runs(clean(FIX.matcher(text).replaceAll("")));
        if (runs.isEmpty()) return;
        blocks.add(depth < 0 ? new Text(runs) : new Item(depth, fix, runs));
    }

    /** The words of a line that is nothing but bold, or null. */
    private static @Nullable String boldOnly(String line) {
        if (line.isEmpty() || Character.isWhitespace(line.charAt(0))) return null;
        String text = clean(line);
        if (text.length() < 5 || !text.startsWith("**") || !text.endsWith("**")) return null;
        String inside = text.substring(2, text.length() - 2);
        return inside.contains("**") || inside.isBlank() ? null : plain(inside);
    }

    /** Without what a player has no use for. Bold is still marked. */
    static String clean(String text) {
        text = CODE_ASIDE.matcher(text).replaceAll("");
        text = COMMIT.matcher(text).replaceAll("");
        text = text.replace("`", "");
        Matcher link = LINK.matcher(text);
        StringBuilder out = new StringBuilder();
        while (link.find()) {
            // A link to the web keeps its words. One into our docs is named after a file, which is no use in the game.
            boolean web = link.group(2).startsWith("http");
            link.appendReplacement(out, Matcher.quoteReplacement(web || !link.group(1).contains(".md") ? link.group(1) : ""));
        }
        link.appendTail(out);
        text = out.toString().replaceAll("\\(\\s*\\)", "").replaceAll("\\s{2,}", " ").replaceAll(" ([,.;:!?])", "$1");
        return text.strip();
    }

    private static String plain(String text) {
        return EMPHASIS.matcher(text).replaceAll("$1").strip();
    }

    private static List<Run> runs(String text) {
        List<Run> runs = new ArrayList<>();
        String[] parts = text.split("\\*\\*", -1);
        for (int i = 0; i < parts.length; i++) {
            // An odd number of marks: the last one opened nothing.
            boolean strong = i % 2 == 1 && i < parts.length - 1;
            String part = EMPHASIS.matcher(parts[i]).replaceAll("$1");
            if (!part.isEmpty()) runs.add(new Run(part, strong));
        }
        if (runs.stream().allMatch(run -> run.text().isBlank())) return List.of();
        return List.copyOf(runs);
    }

    /** Everything a player would read, for tests. */
    public String words() {
        StringBuilder out = new StringBuilder();
        for (Version version : versions) {
            out.append(version.name()).append(' ').append(version.date()).append('\n');
            for (Block block : version.blocks()) {
                switch (block) {
                    case Heading heading -> out.append(heading.text());
                    case Item item -> item.text().forEach(run -> out.append(run.text()));
                    case Text text -> text.text().forEach(run -> out.append(run.text()));
                }
                out.append('\n');
            }
        }
        return out.toString();
    }
}
