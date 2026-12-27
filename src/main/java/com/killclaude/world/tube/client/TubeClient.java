package com.killclaude.world.tube.client;

import com.killclaude.world.tube.TubeModule;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client side of the mail tubes. */
public final class TubeClient {
    private TubeClient() {}

    public static void init(IEventBus modBus) {
        // Carriers are drawn with the pipes: an entity is hidden while the bit of air it stands in was never looked at.
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(TubeModule.RIDE.get(), NoopRenderer::new));
        NeoForge.EVENT_BUS.addListener(TubeRenderer::render);
    }
}
