package com.killclaude.stats;

import com.google.gson.JsonObject;
import com.killclaude.KillClaude;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import net.neoforged.fml.loading.FMLPaths;

/**
 * One run's file: a JSON object on each line, only ever added to, so a crash loses half a minute at most. Written off the server
 * thread. If it can't be written, the log says so once and the game goes on. Nothing is sent anywhere.
 */
final class StatsFile {
    /** Years of playtests. The oldest go first. */
    private static final int KEEP = 1000;
    private static final ExecutorService WRITER = Executors.newSingleThreadExecutor(work -> {
        Thread thread = new Thread(work, "run stats");
        thread.setDaemon(true);
        return thread;
    });

    final Path path;
    private boolean broken;

    StatsFile(Path path) {
        this.path = path;
    }

    static Path folder() {
        return FMLPaths.GAMEDIR.get().resolve("logs/runs");
    }

    void write(JsonObject line) {
        WRITER.execute(() -> {
            if (broken) return;
            try {
                Files.createDirectories(path.getParent());
                Files.writeString(path, line + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            } catch (IOException e) {
                broken = true;
                KillClaude.LOGGER.warn("[stats] nothing is written about this run: {}", e.toString());
            }
        });
    }

    /** Does something with the files once everything before it is written. */
    static void after(Runnable work) {
        WRITER.execute(() -> {
            try {
                work.run();
            } catch (RuntimeException e) {
                KillClaude.LOGGER.warn("[stats] {}", e.toString());
            }
        });
    }

    /** Waits until everything is on the disk, but not for long. */
    static void flush() {
        try {
            WRITER.submit(() -> {}).get(3, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException e) {
            KillClaude.LOGGER.warn("[stats] the last lines may be missing: {}", e.toString());
        }
    }

    /** The names start with the date, so the oldest come first. */
    static void prune() {
        after(() -> {
            if (!Files.isDirectory(folder())) return;
            try (Stream<Path> files = Files.list(folder())) {
                List<Path> old = files.filter(f -> f.getFileName().toString().endsWith(".jsonl")).sorted().toList();
                for (Path f : old.subList(0, Math.max(0, old.size() - KEEP))) Files.deleteIfExists(f);
            } catch (IOException e) {
                KillClaude.LOGGER.warn("[stats] old files stay: {}", e.toString());
            }
        });
    }
}
