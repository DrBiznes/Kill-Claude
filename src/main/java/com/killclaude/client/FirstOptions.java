package com.killclaude.client;

import com.killclaude.KillClaude;
import com.killclaude.mixin.client.KeyDefaultAccess;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.sounds.SoundSource;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

/**
 * The settings our game starts with where Minecraft's own don't suit it (docs/HUD_AND_UI.md §8): fullscreen, a field of view of 75, no dark
 * bars behind chat, chat on Enter, because T sits beside the reload key, sprint on Shift with sneak on Ctrl, a render distance of 18
 * chunks, which is what the worlds are built to be seen at, and voice chat's keys off ours ({@code voice/client/VoiceClient}).
 *
 * <p>They are set once per game folder, on its first start with this in the mod, and only where a setting still has Minecraft's value: what a
 * player chose stays, in an old folder as later. {@link #DONE} remembers that it happened.
 */
public final class FirstOptions {
    private FirstOptions() {}

    public static final int FOV = 75;
    private static final int MINECRAFT_FOV = 70;
    public static final int DISTANCE = 18;
    /** Minecraft's own, and what its first builds of ours left. */
    private static final int MINECRAFT_DISTANCE = 12;
    private static final double MINECRAFT_CHAT_BACKGROUND = 0.5;
    private static final InputConstants.Key CHAT = InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_ENTER);
    private static final InputConstants.Key MINECRAFT_CHAT = InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_T);
    private static final InputConstants.Key SHIFT = InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_LEFT_SHIFT);
    private static final InputConstants.Key CONTROL = InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_LEFT_CONTROL);
    private static final String DONE = "killclaude-first-options.txt";
    /** How many sets there are. A folder that has had the earlier ones gets only the later. */
    private static final int SETS = 4;
    private static final String SET_LINE = "sets:";

    private static boolean looked;

    public static void init() {
        // On the first tick: by then the game has read options.txt for the last time, mods' keys included.
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> {
            if (looked) return;
            looked = true;
            Options options = Minecraft.getInstance().options;
            // Every start, or "Reset" in the controls would give Minecraft's keys back.
            ((KeyDefaultAccess) options.keyChat).killclaude$setDefaultKey(CHAT);
            ((KeyDefaultAccess) options.keySprint).killclaude$setDefaultKey(SHIFT);
            ((KeyDefaultAccess) options.keyShift).killclaude$setDefaultKey(CONTROL);
            com.killclaude.voice.client.VoiceClient.everyStart();
            Path done = FMLPaths.CONFIGDIR.get().resolve(DONE);
            int had = had(done);
            if (had >= SETS) return;
            // A dev client and the robots stay in their window, unless asked.
            if (had < 1) first(options, FMLEnvironment.production || Boolean.getBoolean("killclaude.dev.fullscreen"));
            if (had < 2) sprintOnShift(options);
            if (had < 3 && options.renderDistance().get() == MINECRAFT_DISTANCE) options.renderDistance().set(DISTANCE);
            if (had < 4) com.killclaude.voice.client.VoiceClient.firstKeys();
            KeyMapping.resetMapping();
            options.save();
            KillClaude.LOGGER.info("Starting options set: fov {}, render distance {}, chat background {}, fullscreen {}, chat on {}, sprint on {}, sneak on {}", options.fov().get(), options.renderDistance().get(),
                    options.textBackgroundOpacity().get(), options.fullscreen().get(), options.keyChat.getKey().getName(),
                    options.keySprint.getKey().getName(), options.keyShift.getKey().getName());
            try {
                Files.createDirectories(done.getParent());
                Files.writeString(done, "Kill Claude set its starting options in this folder (fullscreen, field of view, render distance, chat, sprint, sneak and voice chat keys). Delete this file to have it do so again.\n"
                        + SET_LINE + SETS + "\n");
            } catch (IOException e) {
                KillClaude.LOGGER.error("Can't write {}: the starting options will be set again next time", done, e);
            }
        });
    }

    /** What the workbench in the hub sets, as a new game folder has it, whatever it is now. For its last lever. */
    public static void again(Options options) {
        options.getSoundSourceOptionInstance(SoundSource.MASTER).set(1.0);
        options.getSoundSourceOptionInstance(SoundSource.MUSIC).set(1.0);
        options.fov().set(FOV);
        options.sensitivity().set(0.5);
        options.renderDistance().set(DISTANCE);
        options.bobView().set(true);
        options.showSubtitles().set(false);
        boolean fullscreen = FMLEnvironment.production || Boolean.getBoolean("killclaude.dev.fullscreen");
        if (options.fullscreen().get() != fullscreen) options.fullscreen().set(fullscreen);
    }

    /** How many sets this folder has had. The first build wrote the file without a number. */
    private static int had(Path done) {
        if (!Files.exists(done)) return 0;
        try {
            for (String line : Files.readAllLines(done)) {
                if (line.startsWith(SET_LINE)) return Integer.parseInt(line.substring(SET_LINE.length()).trim());
            }
        } catch (IOException | NumberFormatException e) {
            KillClaude.LOGGER.warn("Can't read {}", done, e);
        }
        return 1;
    }

    private static void first(Options options, boolean fullscreen) {
        if (options.fov().get() == MINECRAFT_FOV) options.fov().set(FOV);
        if (options.textBackgroundOpacity().get() == MINECRAFT_CHAT_BACKGROUND) options.textBackgroundOpacity().set(0.0);
        // Setting it switches the window over.
        if (fullscreen && !options.fullscreen().get()) options.fullscreen().set(true);
        if (options.keyChat.getKey().equals(MINECRAFT_CHAT)) options.keyChat.setKey(CHAT);
    }

    /** Only if both are where Minecraft has them: with one of them moved, a swap could put two things on one key. */
    private static void sprintOnShift(Options options) {
        if (!options.keyShift.getKey().equals(SHIFT) || !options.keySprint.getKey().equals(CONTROL)) return;
        options.keySprint.setKey(SHIFT);
        options.keyShift.setKey(CONTROL);
    }
}
