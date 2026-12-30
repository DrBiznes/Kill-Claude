package com.killclaude.voice.client;

import com.killclaude.mixin.client.KeyDefaultAccess;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

/**
 * Makes Simple Voice Chat look like part of this game (docs/VOICE.md): its screens are never shown, ours is ({@link VoiceScreen}); its marks
 * on the HUD stay away, because the party frames show who talks; and its keys start where they don't sit on ours.
 */
public final class VoiceClient {
    private VoiceClient() {}

    private static final String THEIR_SCREENS = "de.maxhenkel.voicechat.gui.";
    private static final InputConstants.Key MENU = InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_J), MUTE = InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_K),
            TALK = InputConstants.Type.KEYSYM.getOrCreate(GLFW.GLFW_KEY_CAPS_LOCK);

    public static void init() {
        if (!Voice.installed()) return;
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Opening event) -> {
            Screen next = event.getNewScreen();
            // Its menu, its settings, its groups and its first-time screens: all of them are our one page.
            if (next != null && next.getClass().getName().startsWith(THEIR_SCREENS)) event.setNewScreen(new VoiceScreen(Minecraft.getInstance().screen));
        });
        // In Minecraft's options, top right, left of Claude's.
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Init.Post event) -> {
            if (event.getScreen().getClass() != net.minecraft.client.gui.screens.options.OptionsScreen.class) return;
            event.addListener(net.minecraft.client.gui.components.Button.builder(net.minecraft.network.chat.Component.translatable("killclaude.voice.open"), b -> open(event.getScreen()))
                    .bounds(event.getScreen().width - 84 - 82, 6, 78, 20).build());
        });
    }

    /** On every start, once the game has read its options: what "Reset" in the controls gives, and no marks of theirs on the HUD. */
    public static void everyStart() {
        if (!Voice.installed()) return;
        Voice.noMarks();
        ((KeyDefaultAccess) Voice.menuKey()).killclaude$setDefaultKey(MENU);
        ((KeyDefaultAccess) Voice.muteKey()).killclaude$setDefaultKey(MUTE);
        ((KeyDefaultAccess) Voice.talkKey()).killclaude$setDefaultKey(TALK);
        for (KeyMapping key : Voice.unusedKeys()) ((KeyDefaultAccess) key).killclaude$setDefaultKey(InputConstants.UNKNOWN);
    }

    /**
     * Once per game folder (client/FirstOptions): the voice menu on J and muting on K, because V is our view and M is the map, and no key for
     * its groups, for hiding its marks and for switching it off, which sat on G, H and N. Talking gets Caps Lock, which nothing of ours is on. Only a key that is still where the mod put it is moved.
     */
    public static void firstKeys() {
        if (!Voice.installed()) return;
        move(Voice.menuKey(), GLFW.GLFW_KEY_V, MENU);
        move(Voice.muteKey(), GLFW.GLFW_KEY_M, MUTE);
        // The mod leaves talking without a key, and whoever chooses to hold one needs one.
        if (Voice.talkKey().isUnbound()) Voice.talkKey().setKey(TALK);
        int[] theirs = {GLFW.GLFW_KEY_G, GLFW.GLFW_KEY_H, GLFW.GLFW_KEY_N};
        KeyMapping[] unused = Voice.unusedKeys();
        for (int i = 0; i < unused.length; i++) move(unused[i], theirs[i], InputConstants.UNKNOWN);
    }

    private static void move(KeyMapping key, int from, InputConstants.Key to) {
        if (key.getKey().equals(InputConstants.Type.KEYSYM.getOrCreate(from))) key.setKey(to);
    }

    /** What the first-time setup chose (client/setup). After it, the mod's own first-time screens have nothing left to ask. */
    public static void chosen(boolean on, boolean openMic) {
        if (!Voice.installed()) return;
        Voice.off(!on);
        if (Voice.openMic() != openMic) Voice.openMic(openMic);
        Voice.introduced();
    }

    public static void open(Screen parent) {
        Minecraft.getInstance().setScreen(new VoiceScreen(parent));
    }
}
