package com.killclaude.utility.honeypot.client;

import com.killclaude.utility.honeypot.HoneypotItem;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** What Honeypot draws on the client: the pot, large enough to be seen across a room. A stand-in for a model. */
public final class HoneypotClient {
    private HoneypotClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(HoneypotItem.DECOY.get(),
                context -> new ThrownItemRenderer<>(context, 1.8f, true)));
    }
}
