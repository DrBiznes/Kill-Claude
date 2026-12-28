package com.killclaude.run.save;

import com.killclaude.Build;
import com.killclaude.KillClaude;
import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import org.jetbrains.annotations.Nullable;

/**
 * The one file a left run is kept in, in the host's save folder. Written on a thread of its own to a new file that then takes
 * the old one's place, so a crash leaves the old run or the new one and never half of one. There is no backup of an earlier
 * run on purpose: it would bring back a party that died. Call from one thread.
 */
public final class SaveFile implements AutoCloseable {
    /** Under the world folder. The menu may look for it without opening the world. */
    public static final String NAME = "killclaude_run.dat";
    private static final long MAX_BYTES = 64L << 20;

    private final Path file;
    private final ExecutorService writer = Executors.newSingleThreadExecutor(work -> {
        Thread thread = new Thread(work, "Kill Claude run save");
        thread.setDaemon(true);
        return thread;
    });
    private @Nullable Future<?> last;

    public SaveFile(Path file) {
        this.file = file;
    }

    public static SaveFile of(MinecraftServer server) {
        return new SaveFile(server.getWorldPath(LevelResource.ROOT).resolve(NAME));
    }

    /** Returns at once. A newer save replaces one that is still waiting. */
    public void write(RunSave save) {
        CompoundTag tag = save.toTag();
        if (last != null) last.cancel(false);
        last = writer.submit(() -> {
            try {
                put(tag);
            } catch (IOException | RuntimeException e) {
                KillClaude.LOGGER.error("[save] the run could not be written; the last save stays", e);
            }
        });
    }

    private void put(CompoundTag tag) throws IOException {
        Path fresh = file.resolveSibling(file.getFileName() + ".new");
        NbtIo.writeCompressed(tag, fresh);
        // On the disk before it replaces the old one, or a power cut could leave an empty file.
        try (FileChannel channel = FileChannel.open(fresh, StandardOpenOption.WRITE)) {
            channel.force(true);
        }
        Files.move(fresh, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    public boolean exists() {
        flush();
        return Files.isRegularFile(file);
    }

    /** What the menu says about a left run. @param ticks how long it has been played */
    public record Left(String map, int ticks) {}

    /** The run in this file if it is of this build, or null. For the menu, which has no world open. */
    public static @Nullable Left left(Path file) {
        CompoundTag tag = tagOf(file);
        if (tag == null || !Build.NAME.equals(tag.getString("Build"))) return null;
        return new Left(tag.getString("Map"), tag.getCompound("Parts").getCompound("progress").getCompound("Data").getInt("Ticks"));
    }

    /** The build that saved the run in this file, "" for one from before that was noted, or null if there is none to read. */
    private static @Nullable String buildOf(Path file) {
        CompoundTag tag = tagOf(file);
        return tag == null ? null : tag.getString("Build");
    }

    private static @Nullable CompoundTag tagOf(Path file) {
        if (!Files.isRegularFile(file)) return null;
        try {
            return NbtIo.readCompressed(file, NbtAccounter.create(MAX_BYTES));
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /** Runs don't go on in another build, where anything about them may have changed. @return true if there was one, which is gone now */
    public boolean dropOther() {
        flush();
        String build = buildOf(file);
        if (build == null || build.equals(Build.NAME)) return false;
        KillClaude.LOGGER.info("[save] the run that was left is from build '{}' and this is '{}': it is dropped", build, Build.NAME);
        delete();
        return true;
    }

    /** The run that was left, or null. One from another build is dropped. A file that can't be read is put aside as {@code .broken}, so a new run can start. */
    public @Nullable RunSave read() {
        if (dropOther() || !Files.isRegularFile(file)) return null;
        try {
            return RunSave.fromTag(NbtIo.readCompressed(file, NbtAccounter.create(MAX_BYTES)));
        } catch (IOException | RuntimeException e) {
            KillClaude.LOGGER.error("[save] the saved run could not be read", e);
            try {
                Files.move(file, file.resolveSibling(file.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException again) {
                KillClaude.LOGGER.error("[save] and it could not be put aside", again);
            }
            return null;
        }
    }

    /** The run is over. The file is gone when this returns, and nothing still waiting brings it back. */
    public void delete() {
        if (last != null) last.cancel(false);
        flush();
        try {
            Files.deleteIfExists(file);
            Files.deleteIfExists(file.resolveSibling(file.getFileName() + ".new"));
        } catch (IOException e) {
            KillClaude.LOGGER.error("[save] the finished run could not be deleted", e);
        }
    }

    /** Waits until everything asked for is on the disk. */
    public void flush() {
        try {
            // One thread, in order: when this is through, so is all before it.
            writer.submit(() -> {}).get(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (java.util.concurrent.ExecutionException | java.util.concurrent.TimeoutException e) {
            KillClaude.LOGGER.error("[save] writing the run takes too long", e);
        }
    }

    @Override
    public void close() {
        flush();
        writer.shutdown();
    }
}
