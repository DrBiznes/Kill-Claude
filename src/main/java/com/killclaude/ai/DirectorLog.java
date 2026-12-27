package com.killclaude.ai;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.killclaude.KillClaude;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import net.neoforged.fml.loading.FMLPaths;

/** What he read, answered and did, one JSON object a line, in {@code logs/director/}. Stays on this machine. Written off the server thread. */
final class DirectorLog {
    private static final int KEEP = 50;
    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(work -> {
        Thread thread = new Thread(work, "director log");
        thread.setDaemon(true);
        return thread;
    });

    private final Path file;
    private boolean broken;

    DirectorLog(String map, long seed) {
        Path dir = FMLPaths.GAMEDIR.get().resolve("logs/director");
        file = dir.resolve(LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS")) + "-" + map + "-" + seed + ".jsonl");
        WRITER.execute(() -> prune(dir));
    }

    static JsonObject entry(String what, int tick) {
        JsonObject out = new JsonObject();
        out.addProperty("what", what);
        out.addProperty("tick", tick);
        return out;
    }

    static JsonArray array(List<String> lines) {
        JsonArray out = new JsonArray();
        lines.forEach(out::add);
        return out;
    }

    void write(JsonObject entry) {
        String line = entry + "\n";
        WRITER.execute(() -> {
            if (broken) return;
            try {
                Files.createDirectories(file.getParent());
                Files.writeString(file, line, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException e) {
                broken = true;
                KillClaude.LOGGER.warn("[director] no log: {}", e.toString());
            }
        });
    }

    /** The names start with the date, so the oldest come first. */
    private static void prune(Path dir) {
        if (!Files.isDirectory(dir)) return;
        try (Stream<Path> files = Files.list(dir)) {
            List<Path> old = files.filter(f -> f.getFileName().toString().endsWith(".jsonl")).sorted().toList();
            for (Path f : old.subList(0, Math.max(0, old.size() - KEEP + 1))) Files.deleteIfExists(f);
        } catch (IOException e) {
            KillClaude.LOGGER.warn("[director] old logs stay: {}", e.toString());
        }
    }
}
