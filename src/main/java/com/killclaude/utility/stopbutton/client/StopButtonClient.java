package com.killclaude.utility.stopbutton.client;

import com.killclaude.utility.stopbutton.StopButtonItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** What Stop Button draws on the client. */
public final class StopButtonClient {
    private StopButtonClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(StopButtonItem.SLAM.get(), StopButtonSlamRenderer::new));
    }
}
