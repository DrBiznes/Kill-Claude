package com.killclaude.credits.client;

import com.killclaude.credits.Credits;
import com.killclaude.credits.CreditsPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

/** Opens the credits when the server says so, but never over something the player has open. Client thread only. */
public final class CreditsClient {
    private CreditsClient() {}

    private static @Nullable CreditsPayload waiting;

    public static void init() {
        Credits.onCredits = payload -> waiting = payload;
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> waiting = null);
        // The world shows through, the hearts and the hotbar don't.
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Pre event) -> {
            if (Minecraft.getInstance().screen instanceof CreditsScreen) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            Minecraft mc = Minecraft.getInstance();
            if (waiting == null || mc.player == null || mc.screen != null || mc.getOverlay() != null) return;
            mc.setScreen(new CreditsScreen(null, waiting.saved()));
            waiting = null;
        });
    }
}
