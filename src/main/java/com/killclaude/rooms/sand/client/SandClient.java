package com.killclaude.rooms.sand.client;

import com.killclaude.rooms.sand.SandModule;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class SandClient {
    private SandClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(SandModule.WHEEL.get(), SandWheelRenderer::new));
    }
}
