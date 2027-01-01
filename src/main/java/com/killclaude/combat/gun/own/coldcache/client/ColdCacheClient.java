package com.killclaude.combat.gun.own.coldcache.client;

import com.killclaude.combat.gun.own.client.OwnGunClient;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import com.killclaude.combat.gun.own.coldcache.ColdCache;

public final class ColdCacheClient extends OwnGunClient {
    public ColdCacheClient() {
        super(ColdCache.GUN);
    }

    @Override
    protected void renderers(EntityRenderersEvent.RegisterRenderers event) {
        draw(event, ColdCache.CUBE, CubeRenderer::new);
    }
}
