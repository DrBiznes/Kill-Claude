package com.killclaude.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import org.jetbrains.annotations.Nullable;

/**
 * Lets through what is legal and drops the rest. A card is looked at twice: when it is chosen ({@link #check}) and again when
 * it is about to be played ({@link #still}), because the game has moved on.
 */
public final class Referee {
    private Referee() {}

    public static final int LINE = 140, NOTE = 400, SAID = 200, PLAYS = 2, LINES = 12;

    /** Not for a page or a chat line: control and format characters, line breaks, and Minecraft's colour sign. */
    private static final Pattern STRANGE = Pattern.compile("[\\p{C}\\p{Zl}\\p{Zp}\u00a7]+");
    private static final Pattern LINK = Pattern.compile("(?i)(https?:|www\\.|://|\\b[a-z0-9-]+\\.(com|net|org|gg|io|ai|xyz)\\b)");

    /** @param dropped what was thrown out and why, for the log */
    public record Checked(Decision decision, List<String> dropped) {}

    public static Checked check(@Nullable Decision raw, Situation situation, Ask ask) {
        List<String> dropped = new ArrayList<>();
        if (raw == null) return new Checked(Decision.NOTHING, List.of("no answer"));
        List<Decision.Play> plays = new ArrayList<>();
        for (Decision.Play play : orEmpty(raw.plays())) {
            String why = wrong(play, situation, ask);
            if (why == null && plays.size() >= (ask.isPlan() ? PLAYS : 1)) why = "too many cards";
            if (why == null) plays.add(new Decision.Play(play.opening(), play.card(), play.option(), play.who(), line(play.line())));
            else dropped.add("card: " + why);
            if (dropped.size() > 20) break;
        }
        List<Decision.Line> lines = new ArrayList<>();
        for (Decision.Line line : orEmpty(raw.lines())) {
            if (lines.size() >= LINES) {
                dropped.add("line: too many");
                break;
            }
            String text = line == null ? null : line(line.text());
            String who = line == null || line.who() == null ? "" : line.who();
            if (text == null || line.on() == null || !(who.isEmpty() || knows(situation, who))) dropped.add("line: " + (text == null ? "its words" : "no such event or player"));
            else lines.add(new Decision.Line(line.on(), who, text));
        }
        Decision.Reply reply = null;
        if (raw.reply() != null && !ask.isPlan()) {
            String text = line(raw.reply().text());
            if (text == null) dropped.add("reply: its words");
            else reply = new Decision.Reply(text, raw.reply().face() == null ? Decision.Face.SMILE : raw.reply().face());
        }
        return new Checked(new Decision(plain(raw.note(), NOTE), List.copyOf(plays), List.copyOf(lines), reply), List.copyOf(dropped));
    }

    private static <T> List<T> orEmpty(@Nullable List<T> list) {
        return list == null ? List.of() : list;
    }

    private static boolean knows(Situation situation, String who) {
        return situation.people().stream().anyMatch(p -> p.tag().equals(who));
    }

    private static @Nullable String wrong(Decision.@Nullable Play play, Situation situation, Ask ask) {
        if (play == null || play.card() == null) return "no such card";
        if (play.opening() == null) return "no such opening";
        if ((play.opening() == Opening.NOW) == ask.isPlan()) return "the wrong opening for this";
        if (!play.card().openings.contains(play.opening())) return play.card().id() + " can't be played at " + play.opening().id();
        if (!situation.hand().contains(play.card())) return play.card().id() + " is not in the hand";
        if (situation.playsLeft() <= 0) return "no plays left";
        Legal legal = situation.legal().stream().filter(l -> l.is(play)).findFirst().orElse(null);
        if (legal == null) return "not on the list";
        if (play.opening() == Opening.NOW && !legal.now()) return "not possible yet";
        return line(play.line()) == null ? "nothing fit to say with it" : null;
    }

    /** The entry for this card if it can be played this second, or null. */
    public static @Nullable Legal still(Decision.Play play, List<Legal> legal) {
        return legal.stream().filter(l -> l.now() && l.is(play)).findFirst().orElse(null);
    }

    /** A line of his that may be shown, or null if it is empty or breaks a rule. */
    public static @Nullable String line(@Nullable String text) {
        String plain = plain(text, LINE);
        if (plain.isEmpty() || LINK.matcher(plain).find()) return null;
        // The name that must not fall before the last boss (AI_DIRECTOR §6), however it is spaced, and with look-alike signs.
        String letters = java.text.Normalizer.normalize(plain, java.text.Normalizer.Form.NFKD).toLowerCase(Locale.ROOT).replace('0', 'o').replaceAll("[^a-z]", "");
        return letters.contains("grok") ? null : plain;
    }

    /** One line without anything strange in it, cut at a word. */
    public static String plain(@Nullable String text, int most) {
        if (text == null) return "";
        // Nothing we show needs more, and the patterns shouldn't have to chew through a book.
        String s = STRANGE.matcher(text.length() > 4000 ? text.substring(0, 4000) : text).replaceAll(" ").replaceAll(" {2,}", " ").trim();
        if (s.length() <= most) return s;
        int cut = s.lastIndexOf(' ', most);
        return s.substring(0, cut > most / 2 ? cut : Character.isHighSurrogate(s.charAt(most - 1)) ? most - 1 : most).trim();
    }

    /** A player's name as he reads it. */
    public static String name(String name) {
        String s = name.replaceAll("[^A-Za-z0-9_]", "");
        return s.isEmpty() ? "someone" : s.substring(0, Math.min(16, s.length()));
    }
}
