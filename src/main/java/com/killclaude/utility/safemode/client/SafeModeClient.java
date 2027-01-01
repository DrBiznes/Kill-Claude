package com.killclaude.utility.safemode.client;

import com.killclaude.utility.safemode.SafeModeItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** What Safe Mode draws on the client. */
public final class SafeModeClient {
    private SafeModeClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(SafeModeItem.DOME.get(), SafeModeDomeRenderer::new));
    }
}
