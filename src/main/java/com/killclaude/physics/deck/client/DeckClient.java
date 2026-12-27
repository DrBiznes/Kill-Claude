package com.killclaude.physics.deck.client;

import com.killclaude.physics.deck.Slope;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class DeckClient {
    private DeckClient() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Pre event) -> {
            if (event.getEntity() instanceof LocalPlayer player && !player.getAbilities().flying) Slope.slide(player);
        });
    }
}
