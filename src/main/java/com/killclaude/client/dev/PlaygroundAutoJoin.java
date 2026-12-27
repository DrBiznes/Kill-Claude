package com.killclaude.client.dev;

import com.killclaude.client.menu.Menus;
import com.killclaude.world.Playground;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Playground dev mode on the client ({@code gradlew runPlayground}): the first time the title screen
 * shows, open the playground world, creating it if it does not exist. Quitting to the title afterwards
 * leaves the normal menu alone.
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
    }
}
