package com.killclaude.combat.gun.shot.client;

import com.killclaude.combat.gun.shot.ShotModule;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** How the shots of our own guns and what one throws look. All of them are drawn in code. */
public final class ShotClient {
    private ShotClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(ShotModule.DUCK.get(), DuckRenderer::new);
            event.registerEntityRenderer(ShotModule.WINDOW.get(), WindowRenderer::new);
            event.registerEntityRenderer(ShotModule.LOST.get(), LostRenderer::new);
            event.registerEntityRenderer(ShotModule.SHELL.get(), ShellRenderer::new);
            event.registerEntityRenderer(ShotModule.ROCKET.get(), context -> new RocketRenderer<>(context, 1));
            event.registerEntityRenderer(ShotModule.HOTFIX.get(), context -> new RocketRenderer<>(context, 0.45f));
            event.registerEntityRenderer(ShotModule.BEAM.get(), BeamRenderer::new);
            event.registerEntityRenderer(ShotModule.PILLAR.get(), PillarRenderer::new);
            event.registerEntityRenderer(ShotModule.PICK.get(), PickRenderer::new);
            event.registerEntityRenderer(ShotModule.JAVELIN.get(), JavelinRenderer::new);
        });
    }
}
