package com.killclaude.combat.keg.client;

import com.killclaude.combat.keg.Kegs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class KegClient {
    private KegClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(Kegs.KEG.get(), KegRenderer::new));
    }
}
