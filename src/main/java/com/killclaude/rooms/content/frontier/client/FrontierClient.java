package com.killclaude.rooms.content.frontier.client;

import com.killclaude.rooms.content.frontier.FrontierModule;
import net.minecraft.client.renderer.entity.HorseRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class FrontierClient {
    private FrontierClient() {}

    public static void init(IEventBus modBus) {
        // Minecraft's own horse, until ours is modelled.
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(FrontierModule.HORSE.get(), HorseRenderer::new));
    }
}
