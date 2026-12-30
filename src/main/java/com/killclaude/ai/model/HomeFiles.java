package com.killclaude.ai.model;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import com.killclaude.KillClaude;
import com.killclaude.world.GameFolder;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import org.jetbrains.annotations.Nullable;

/**
 * The key, the choices on the Claude page and what was spent, in the game's own folder ({@link GameFolder}). Not in the world, the
 * config or the logs, so sharing a save or a log can't give the key away. A pack exported from a launcher must leave the folder out.
 */
final class HomeFiles {
    private HomeFiles() {}

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    /** Tests have a folder of their own and never see the real key. */
    private static Path dir() {
        return GameFolder.dir();
    }

    static boolean testing() {
        return GameFolder.testing();
    }

    static synchronized <T> @Nullable T read(String name, Class<T> type) {
        Path file = dir().resolve(name);
        if (!Files.exists(file)) return null;
        try {
            return GSON.fromJson(Files.readString(file), type);
        } catch (IOException | JsonParseException e) {
            // Not its message: that may quote the file.
            KillClaude.LOGGER.warn("[claude] {} can't be read ({})", name, e.getClass().getSimpleName());
            return null;
        }
    }

    /** @return whether it worked */
    static synchronized boolean write(String name, Object what) {
        Path dir = dir(), next = dir.resolve(name + ".new");
        try {
            Files.createDirectories(dir);
            Files.deleteIfExists(next);
            // Windows has no such permissions: there the file is as closed as the game's folder is.
            if (Files.getFileStore(dir).supportsFileAttributeView("posix")) {
                Files.createFile(next, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
            }
            Files.writeString(next, GSON.toJson(what));
            try {
                Files.move(next, dir.resolve(name), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(next, dir.resolve(name), StandardCopyOption.REPLACE_EXISTING);
            }
            return true;
        } catch (IOException e) {
            KillClaude.LOGGER.warn("[claude] {} can't be saved ({})", name, e.getClass().getSimpleName());
            return false;
        }
    }
}
