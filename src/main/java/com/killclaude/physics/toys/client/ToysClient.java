package com.killclaude.physics.toys.client;

import com.killclaude.physics.toys.ToysModule;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client side of the physics toys. */
public final class ToysClient {
    private ToysClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(ToysModule.SWING_SEAT.get(), NoopRenderer::new));
    }
}
