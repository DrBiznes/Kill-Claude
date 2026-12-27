package com.killclaude.rooms.lift.client;

import com.killclaude.rooms.lift.LiftModule;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client side of the chairlifts. */
public final class LiftClient {
    private LiftClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((ModelEvent.RegisterAdditional event) -> LiftRenderer.MODELS.forEach(event::register));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            // Drawn with the level instead: an entity is hidden while the bit of air it stands in was never looked at.
            event.registerEntityRenderer(LiftModule.CHAIRLIFT.get(), NoopRenderer::new);
            event.registerEntityRenderer(LiftModule.SEAT.get(), NoopRenderer::new);
        });
        NeoForge.EVENT_BUS.addListener(LiftRenderer::render);
    }
}
