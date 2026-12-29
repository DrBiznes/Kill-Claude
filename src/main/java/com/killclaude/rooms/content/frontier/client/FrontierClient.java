package com.killclaude.rooms.content.frontier.client;

import com.killclaude.rooms.content.frontier.FrontierModule;
import net.minecraft.client.renderer.entity.HorseRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class FrontierClient {
    private FrontierClient() {}

    public static void init(IEventBus modBus) {
        // The horse is Minecraft's own (james, 2026-12-28).
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(FrontierModule.HORSE.get(), HorseRenderer::new);
            event.registerEntityRenderer(FrontierModule.FUSE_STICK.get(), StickRenderer::new);
            event.registerEntityRenderer(FrontierModule.TIN.get(), context -> new TinRenderer(context, false));
            event.registerEntityRenderer(FrontierModule.TIN_MACHINE.get(), context -> new TinRenderer(context, true));
        });
    }
}
