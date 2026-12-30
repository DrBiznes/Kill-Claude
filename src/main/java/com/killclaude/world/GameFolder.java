package com.killclaude.world;

import java.nio.file.Path;
import net.neoforged.fml.loading.FMLPaths;

/**
 * {@code killclaude} in the game's own folder, beside {@code config}, {@code mods} and {@code saves}: everything the game keeps that
 * is not the world. Each player's profile, the host's key for Claude, the choices on the Claude page and what was spent. Nothing of
 * ours is kept anywhere else on the computer, so deleting the game's folder (a launcher's instance) starts everything anew
 * (james, 2026-12-30).
 */
public final class GameFolder {
    private GameFolder() {}

    public static final String NAME = "killclaude";

    /** Robots and tests have a folder of their own ({@code build.gradle}): they never see the player's profile or the host's key. */
    public static Path dir() {
        String test = System.getProperty("killclaude.dev.home", "");
        return test.isEmpty() ? FMLPaths.GAMEDIR.get().resolve(NAME) : Path.of(test);
    }

    public static boolean testing() {
        return !System.getProperty("killclaude.dev.home", "").isEmpty();
    }
}
