package com.killclaude.combat.gun.own.ducklauncher.client;

import com.killclaude.combat.gun.own.client.OwnGunClient;
import com.killclaude.combat.gun.own.ducklauncher.DuckLauncher;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class DuckLauncherClient extends OwnGunClient {
    public DuckLauncherClient() {
        super(DuckLauncher.GUN);
    }

    @Override
    protected void renderers(EntityRenderersEvent.RegisterRenderers event) {
        draw(event, DuckLauncher.DUCK, DuckRenderer::new);
    }
}
