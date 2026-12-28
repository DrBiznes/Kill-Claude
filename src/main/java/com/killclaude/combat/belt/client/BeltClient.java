package com.killclaude.combat.belt.client;

import com.killclaude.combat.belt.Belts;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class BeltClient {
    private BeltClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(Belts.SWITCH.get(), BeltSwitchRenderer::new));
    }
}
