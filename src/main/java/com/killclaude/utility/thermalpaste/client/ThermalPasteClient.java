package com.killclaude.utility.thermalpaste.client;

import com.killclaude.utility.thermalpaste.ThermalPasteItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** What Thermal Paste draws on the client. */
public final class ThermalPasteClient {
    private ThermalPasteClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(ThermalPasteItem.PASTE.get(), ThermalPasteRenderer::new));
    }
}
