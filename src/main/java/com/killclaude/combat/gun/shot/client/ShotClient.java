package com.killclaude.combat.gun.shot.client;

import com.killclaude.combat.gun.shot.ShotModule;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** How the things one throws look, drawn in code. What a gun of ours shoots is drawn in the gun's own folder. */
public final class ShotClient {
    private ShotClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(ShotModule.PICK.get(), PickRenderer::new);
            event.registerEntityRenderer(ShotModule.JAVELIN.get(), JavelinRenderer::new);
        });
    }
}
