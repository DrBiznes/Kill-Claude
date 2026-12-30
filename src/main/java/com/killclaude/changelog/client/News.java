package com.killclaude.changelog.client;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.changelog.Changelog;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;
import org.jetbrains.annotations.Nullable;

/** The notes in the jar, and which version's notes this player has opened: until then the main menu's button has a dot. */
public final class News {
    private News() {}

    private static final String SEEN = "killclaude_notes_read.txt";
    private static @Nullable String seen;

    /** The version of the game that is running. */
    public static String version() {
        return ModList.get().getModContainerById(KillClaude.MODID).map(mod -> mod.getModInfo().getVersion().toString()).orElse("");
    }

    static Changelog read() {
        try (BufferedReader file = Minecraft.getInstance().getResourceManager().openAsReader(KcIds.id(Changelog.FILE))) {
            return Changelog.read(file.lines().toList());
        } catch (IOException | RuntimeException e) {
            // A resource pack's, perhaps. The menu works without it.
            KillClaude.LOGGER.error("[changelog] can't read it", e);
            return new Changelog(List.of());
        }
    }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve(SEEN);
    }

    /** Whether this version's notes have not been opened yet. */
    public static boolean unread() {
        if (seen == null) {
            try {
                seen = Files.exists(file()) ? Files.readString(file()).strip() : "";
            } catch (IOException e) {
                seen = "";
            }
        }
        return !seen.equals(version());
    }

    static void markRead() {
        if (!unread()) return;
        seen = version();
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), seen);
        } catch (IOException e) {
            KillClaude.LOGGER.warn("[changelog] can't note that it was read", e);
        }
    }
}
