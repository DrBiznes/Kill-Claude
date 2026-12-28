package com.killclaude.physics.slide.client;

import com.killclaude.physics.slide.SlideModule;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Client side of the slides. */
public final class SlideClient {
    private SlideClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(SlideModule.SEAT.get(), NoopRenderer::new));
    }
}
