package com.killclaude.client.dev;

import com.killclaude.client.menu.Menus;
import com.killclaude.world.Playground;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Playground dev mode on the client ({@code gradlew runPlayground}): the first time the title screen
 * shows, open the playground world, creating it if it does not exist. Quitting to the title afterwards
 * leaves the normal menu alone. In a game directory that is new, Minecraft asks about the narrator first: that screen is
 * closed, as the other robots do, or the title screen never comes and a robot waits for ever.
 */
public final class PlaygroundAutoJoin {
    private PlaygroundAutoJoin() {}

    private static boolean done;

    public static void init() {
        if (!Playground.DEV_MODE) return;
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Init.Post event) -> {
            if (done || !(event.getScreen() instanceof TitleScreen)) return;
            done = true;
            // Not from inside screen init: opening a world swaps the screen.
            Minecraft.getInstance().tell(Menus::openPlayground);
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!done && mc.getOverlay() == null && mc.screen instanceof AccessibilityOnboardingScreen) mc.screen.onClose();
        });
    }
}
