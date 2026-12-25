package com.killclaude.rooms.bake;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;

/** The validator's findings for one (room, layer type), written as {@code report.txt} and {@code report.json}. */
public final class BakeReport {
    public enum Level { PASS, INFO, WARN, FAIL }

    public record Line(Level level, String check, String message) {}

    public final String room, layer;
    public final List<Line> lines = new ArrayList<>();
    /** Free text after the checks: the wall sequences, block counts. */
    public final List<String> notes = new ArrayList<>();
    /** Standing blocks from the {@code in} socket to {@code out}, drawn on the plan. Empty if there is none. */
    public List<int[]> criticalPath = List.of();

    public BakeReport(String room, String layer) {
        this.room = room;
        this.layer = layer;
    }

    public void add(Level level, String check, String message) {
        lines.add(new Line(level, check, message));
    }

    public boolean failed() {
        return lines.stream().anyMatch(line -> line.level() == Level.FAIL);
    }

    public String text() {
        StringBuilder out = new StringBuilder();
        out.append(room).append(" [").append(layer).append("]: ").append(failed() ? "FAIL" : "ok").append('\n');
        for (Line line : lines) {
            out.append(String.format("  %-4s %-10s %s%n", line.level(), line.check(), line.message()));
        }
        if (!notes.isEmpty()) out.append('\n');
        for (String note : notes) out.append(note).append('\n');
        return out.toString();
    }

    public JsonObject json() {
        JsonObject root = new JsonObject();
        root.addProperty("room", room);
        root.addProperty("layer", layer);
        root.addProperty("failed", failed());
        JsonArray checks = new JsonArray();
        for (Line line : lines) {
            JsonObject check = new JsonObject();
            check.addProperty("level", line.level().name());
            check.addProperty("check", line.check());
            check.addProperty("message", line.message());
            checks.add(check);
        }
        root.add("checks", checks);
        JsonArray noteArray = new JsonArray();
        notes.forEach(noteArray::add);
        root.add("notes", noteArray);
        return root;
    }
}
