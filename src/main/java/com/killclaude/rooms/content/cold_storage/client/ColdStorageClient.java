package com.killclaude.rooms.content.cold_storage.client;

import com.killclaude.rooms.content.cold_storage.ColdStorageModule;
import com.killclaude.rooms.content.cold_storage.built.ice_hotel.client.ChandelierRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class ColdStorageClient {
    private ColdStorageClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(ColdStorageModule.CHANDELIER.get(), ChandelierRenderer::new));
    }
}
