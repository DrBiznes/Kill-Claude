package com.killclaude.combat.gun.own.notfound.client;

import com.killclaude.combat.gun.own.client.OwnGunClient;
import com.killclaude.combat.gun.own.notfound.NotFound;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class NotFoundClient extends OwnGunClient {
    public NotFoundClient() {
        super(NotFound.GUN);
    }

    @Override
    protected void renderers(EntityRenderersEvent.RegisterRenderers event) {
        draw(event, NotFound.LOST, LostRenderer::new);
    }
}
