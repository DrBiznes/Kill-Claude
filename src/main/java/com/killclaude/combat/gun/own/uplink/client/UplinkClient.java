package com.killclaude.combat.gun.own.uplink.client;

import com.killclaude.combat.gun.own.client.OwnGunClient;
import com.killclaude.combat.gun.own.uplink.Uplink;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class UplinkClient extends OwnGunClient {
    public UplinkClient() {
        super(Uplink.GUN);
    }

    @Override
    protected void renderers(EntityRenderersEvent.RegisterRenderers event) {
        draw(event, Uplink.PILLAR, PillarRenderer::new);
    }
}
