package com.killclaude.combat.gun.own.flamewar.client;

import com.killclaude.combat.gun.own.client.OwnGunClient;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import com.killclaude.combat.gun.own.flamewar.FlameWar;

public final class FlameWarClient extends OwnGunClient {
    public FlameWarClient() {
        super(FlameWar.GUN);
    }

    @Override
    protected void renderers(EntityRenderersEvent.RegisterRenderers event) {
        draw(event, FlameWar.BUBBLE, BubbleRenderer::new);
    }
}
