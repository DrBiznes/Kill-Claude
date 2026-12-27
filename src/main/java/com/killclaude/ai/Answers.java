package com.killclaude.ai;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import org.jetbrains.annotations.Nullable;

/** Reads a model's words into a {@link Decision}, kindly: chatter around it, missing fields and odd types are fine. The {@link Referee} judges it afterwards. */
final class Answers {
    private Answers() {}

    private static final int MOST = 60_000, STARTS = 50;

    /** @return null if there is no answer in it */
    static @Nullable Decision read(String text, Ask ask) {
        JsonObject json = find(text, ask.isPlan() ? List.of("plays", "lines", "note") : List.of("line"));
        if (json == null) return null;
        if (!ask.isPlan()) {
            String line = string(json, "line");
            Decision.Face face = Decision.Face.SMILE;
            for (Decision.Face f : Decision.Face.values()) if (f.name().equalsIgnoreCase(string(json, "face"))) face = f;
            String card = id(json, "card");
            // Some write "none" where we asked for nothing.
            List<Decision.Play> plays = card.isEmpty() || card.equals("none") || card.equals("null") ? List.of()
                    : List.of(new Decision.Play(Opening.NOW, Card.byId(card), id(json, "option"), who(json), line));
            return new Decision("", plays, List.of(), line.isBlank() ? null : new Decision.Reply(line, face));
        }
        List<Decision.Play> plays = new ArrayList<>();
        for (JsonObject o : objects(json, "plays")) {
            plays.add(new Decision.Play(Opening.byId(id(o, "opening")), Card.byId(id(o, "card")), id(o, "option"), who(o), string(o, "line")));
        }
        List<Decision.Line> lines = new ArrayList<>();
        for (JsonObject o : objects(json, "lines")) {
            String who = who(o);
            lines.add(new Decision.Line(Happening.Kind.byId(id(o, "event")), who.equals(Legal.ALL) ? "" : who, string(o, "text")));
        }
        return new Decision(string(json, "note"), plays, lines, null);
    }

    /** The first object in the text that holds one of these fields. */
    private static @Nullable JsonObject find(String text, List<String> fields) {
        String s = text.length() > MOST ? text.substring(0, MOST) : text;
        // Some models think aloud first.
        int thought = s.lastIndexOf("</think>");
        if (thought >= 0) s = s.substring(thought);
        int from = s.indexOf('{');
        for (int i = 0; from >= 0 && i < STARTS; i++) {
            int end = end(s, from);
            if (end < 0) {
                from = s.indexOf('{', from + 1);
                continue;
            }
            try {
                if (JsonParser.parseString(s.substring(from, end)) instanceof JsonObject json && fields.stream().anyMatch(json::has)) return json;
            } catch (JsonParseException e) {
                // Not this one.
            }
            from = s.indexOf('{', from + 1);
        }
        return null;
    }

    /** Behind the bracket that closes the one at {@code from}, or -1. */
    private static int end(String s, int from) {
        int depth = 0;
        boolean quoted = false;
        for (int i = from; i < s.length(); i++) {
            char c = s.charAt(i);
            if (quoted) {
                if (c == '\\') i++;
                else if (c == '"') quoted = false;
            } else if (c == '"') quoted = true;
            else if (c == '{') depth++;
            else if (c == '}' && --depth == 0) return i + 1;
        }
        return -1;
    }

    private static List<JsonObject> objects(JsonObject from, String name) {
        List<JsonObject> out = new ArrayList<>();
        if (from.get(name) instanceof JsonArray list) {
            for (JsonElement e : list) if (e instanceof JsonObject o) out.add(o);
        }
        return out;
    }

    private static String string(JsonObject from, String name) {
        JsonElement e = from.get(name);
        return e == null || !e.isJsonPrimitive() ? "" : e.getAsString();
    }

    private static String id(JsonObject from, String name) {
        return string(from, name).strip().toLowerCase(Locale.ROOT);
    }

    /** Tags are written in capitals, "all" isn't. */
    private static String who(JsonObject from) {
        String who = id(from, "who");
        return who.equals(Legal.ALL) ? who : who.equals("none") || who.equals("null") ? "" : who.toUpperCase(Locale.ROOT);
    }
}
