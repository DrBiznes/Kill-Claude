package com.killclaude.world.miniature.client;

import com.killclaude.world.miniature.ShownWorld;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Stand-in: draws nothing yet. */
public final class ShownWorldRenderer {
    private ShownWorldRenderer() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(ShownWorld.TYPE.get(), NoopRenderer::new));
    }
}
