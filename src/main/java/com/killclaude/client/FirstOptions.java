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
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

/**
 * The settings our game starts with where Minecraft's own don't suit it (docs/HUD_AND_UI.md §8): fullscreen, a field of view of 75, no dark
 * bars behind chat, and chat on Enter, because T sits beside the reload key.
 *
 * <p>They are set once per game folder, on its first start with this in the mod, and only where a setting still has Minecraft's value: what a
 * player chose stays, in an old folder as later. {@link #DONE} remembers that it happened.
 */
public final class FirstOptions {
    private FirstOptions() {}

    public static final int FOV = 75;
    private static final int MINECRAFT_FOV = 70;
    private static final double MINECRAFT_CHAT_BACKGROUND = 0.5;
    private static final InputConstants.Key CHAT = InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_ENTER);
    private static final InputConstants.Key MINECRAFT_CHAT = InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_T);
    private static final String DONE = "killclaude-first-options.txt";

    private static boolean looked;

    public static void init() {
        // On the first tick: by then the game has read options.txt for the last time, mods' keys included.
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> {
            if (looked) return;
            looked = true;
            Options options = Minecraft.getInstance().options;
            // Every start, or "Reset" in the controls would put chat back on T.
            ((KeyDefaultAccess) options.keyChat).killclaude$setDefaultKey(CHAT);
            Path done = FMLPaths.CONFIGDIR.get().resolve(DONE);
            if (Files.exists(done)) return;
            // A dev client and the robots stay in their window, unless asked.
            set(options, FMLEnvironment.production || Boolean.getBoolean("killclaude.dev.fullscreen"));
            try {
                Files.createDirectories(done.getParent());
                Files.writeString(done, "Kill Claude set its starting options in this folder (fullscreen, field of view, chat). Delete this file to have it do so again.\n");
            } catch (IOException e) {
                KillClaude.LOGGER.error("Can't write {}: the starting options will be set again next time", done, e);
            }
        });
    }

    private static void set(Options options, boolean fullscreen) {
        if (options.fov().get() == MINECRAFT_FOV) options.fov().set(FOV);
        if (options.textBackgroundOpacity().get() == MINECRAFT_CHAT_BACKGROUND) options.textBackgroundOpacity().set(0.0);
        // Setting it switches the window over.
        if (fullscreen && !options.fullscreen().get()) options.fullscreen().set(true);
        if (options.keyChat.getKey().equals(MINECRAFT_CHAT)) {
            options.keyChat.setKey(CHAT);
            KeyMapping.resetMapping();
        }
        options.save();
        KillClaude.LOGGER.info("Starting options set: fov {}, chat background {}, fullscreen {}, chat on {}", options.fov().get(),
                options.textBackgroundOpacity().get(), options.fullscreen().get(), options.keyChat.getKey().getName());
    }
}
