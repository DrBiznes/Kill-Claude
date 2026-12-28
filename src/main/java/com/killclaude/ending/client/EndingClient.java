package com.killclaude.ending.client;

import com.killclaude.ending.EndingModule;
import com.killclaude.ending.boss.client.ActorRenderer;
import com.killclaude.ending.boss.client.HazardRenderer;
import com.killclaude.ending.drive.client.DriveClient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client wiring for the end of the game. */
public final class EndingClient {
    private EndingClient() {}

    public static void init(IEventBus modBus) {
        DriveClient.init(modBus);
        IslandAhead.init(NeoForge.EVENT_BUS);
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(EndingModule.ARM.get(), ActorRenderer::new);
            event.registerEntityRenderer(EndingModule.ACTOR.get(), ActorRenderer::new);
            event.registerEntityRenderer(EndingModule.HAZARD.get(), HazardRenderer::new);
        });
    }
}
