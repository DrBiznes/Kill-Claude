package com.killclaude.meta;

import com.killclaude.KillClaude;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

/**
 * The file a player's profile is kept in, with the one before it beside it as {@code .old}. A new one is written whole and
 * then takes the old one's place, on a thread of its own. Call from one thread.
 */
public final class ProfileFile implements AutoCloseable {
    private static final int FORMAT = 1;
    private static final int MAX_FILE = 8 << 20;

    /**
     * One part as it was last changed.
     *
     * @param session of the host who changed it
     * @param seq     that change's number there, so that it is never made twice ({@link HostedProfile})
     */
    public record Kept(CompoundTag part, UUID session, int seq) {}

    /** @param parts by id, also those this build doesn't know */
    public record Content(Map<String, Kept> parts) {
        public static final Content NONE = new Content(Map.of());

        public Content {
            parts = Map.copyOf(parts);
        }

        Content with(String id, Kept part) {
            Map<String, Kept> next = new TreeMap<>(parts);
            next.put(id, part);
            return new Content(next);
        }
    }

    private static final class TooNew extends IOException {
        TooNew(int format) {
            super("format " + format + ", this build knows " + FORMAT);
        }
    }

    private final Path file, old, fresh;
    private final ExecutorService writer = Executors.newSingleThreadExecutor(work -> {
        Thread thread = new Thread(work, "Kill Claude profile");
        thread.setDaemon(true);
        return thread;
    });
    private @Nullable Future<?> last;
    /** A newer build's file is left alone. */
    private boolean readOnly;

    public ProfileFile(Path file) {
        this.file = file;
        this.old = file.resolveSibling(file.getFileName() + ".old");
        this.fresh = file.resolveSibling(file.getFileName() + ".new");
    }

    /**
     * In the user's own folder, so that it outlives a world, a modpack and a reinstall. Robots and tests have a folder of
     * their own ({@code build.gradle}), like the live director's files.
     */
    public static ProfileFile of(UUID account) {
        String test = System.getProperty("killclaude.dev.home", "");
        Path home = test.isEmpty() ? Path.of(System.getProperty("user.home"), ".kill-claude") : Path.of(test);
        return new ProfileFile(home.resolve("players").resolve(account + ".dat"));
    }

    /** What is on the disk now. A damaged file is put aside as {@code .broken}, and the one before it counts. */
    public Content read() {
        flush();
        readOnly = false;
        for (Path path : new Path[] {file, old}) {
            if (!Files.isRegularFile(path)) continue;
            try {
                return get(path);
            } catch (TooNew e) {
                KillClaude.LOGGER.warn("[profile] {} is from a newer version of the game: nothing is kept this time ({})", path.getFileName(), e.getMessage());
                readOnly = true;
                return Content.NONE;
            } catch (IOException | RuntimeException e) {
                KillClaude.LOGGER.error("[profile] {} can't be read", path.getFileName(), e);
                try {
                    Files.move(path, file.resolveSibling(path.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
                } catch (IOException again) {
                    KillClaude.LOGGER.error("[profile] and it could not be put aside", again);
                }
            }
        }
        return Content.NONE;
    }

    private static Content get(Path path) throws IOException {
        byte[] bytes;
        // To the end, because that is where the checksum is.
        try (InputStream in = new GZIPInputStream(Files.newInputStream(path))) {
            bytes = in.readNBytes(MAX_FILE);
        }
        CompoundTag tag = NbtIo.read(new DataInputStream(new ByteArrayInputStream(bytes)), NbtAccounter.create(MAX_FILE * 8L));
        int format = tag.getInt("Format");
        if (format > FORMAT) throw new TooNew(format);
        if (format < 1 || !tag.contains("Parts", Tag.TAG_COMPOUND)) throw new IOException("not a profile");
        Map<String, Kept> parts = new TreeMap<>();
        CompoundTag in = tag.getCompound("Parts");
        for (String id : in.getAllKeys()) {
            CompoundTag part = in.getCompound(id);
            parts.put(id, new Kept(part.getCompound("Part"), part.hasUUID("Session") ? part.getUUID("Session") : new UUID(0, 0), part.getInt("Seq")));
        }
        return new Content(parts);
    }

    /** Returns at once. A newer one replaces one that is still waiting. */
    public void write(Content content) {
        if (readOnly) return;
        if (last != null) last.cancel(false);
        last = writer.submit(() -> {
            try {
                put(content);
            } catch (IOException | RuntimeException e) {
                KillClaude.LOGGER.error("[profile] could not be written; the last one stays", e);
            }
        });
    }

    private void put(Content content) throws IOException {
        CompoundTag parts = new CompoundTag(), tag = new CompoundTag();
        content.parts().forEach((id, kept) -> {
            CompoundTag part = new CompoundTag();
            part.put("Part", kept.part());
            part.putUUID("Session", kept.session());
            part.putInt("Seq", kept.seq());
            parts.put(id, part);
        });
        tag.putInt("Format", FORMAT);
        tag.put("Parts", parts);
        Files.createDirectories(file.getParent());
        try (OutputStream out = new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(fresh)))) {
            NbtIo.write(tag, new DataOutputStream(out));
        }
        // On the disk before it takes the old one's place, or a power cut could leave an empty file.
        try (FileChannel channel = FileChannel.open(fresh, StandardOpenOption.WRITE)) {
            channel.force(true);
        }
        // Between these two there is only the old one, and read() finds it.
        if (Files.exists(file)) Files.move(file, old, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        Files.move(fresh, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /** Waits until everything asked for is on the disk. */
    public void flush() {
        try {
            writer.submit(() -> {}).get(10, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException e) {
            KillClaude.LOGGER.error("[profile] writing takes too long", e);
        }
    }

    @Override
    public void close() {
        flush();
        writer.shutdown();
    }
}
