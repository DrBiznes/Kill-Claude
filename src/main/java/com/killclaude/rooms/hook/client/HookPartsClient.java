package com.killclaude.rooms.hook.client;

import com.killclaude.rooms.hook.HookParts;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class HookPartsClient {
    private HookPartsClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(HookParts.HANDLE.get(), HandleRenderer::new));
    }
}
