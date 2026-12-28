package com.killclaude.rooms.content.cold_storage.client;

import com.killclaude.rooms.content.cold_storage.ColdStorageModule;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class ColdStorageClient {
    private ColdStorageClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(ColdStorageModule.CHANDELIER.get(), ChandelierRenderer::new));
    }
}
