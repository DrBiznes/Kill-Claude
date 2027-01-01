package com.killclaude.combat.gun.own.popupblocker.client;

import com.killclaude.combat.gun.own.client.OwnGunClient;
import com.killclaude.combat.gun.own.popupblocker.PopupBlocker;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class PopupBlockerClient extends OwnGunClient {
    public PopupBlockerClient() {
        super(PopupBlocker.GUN);
    }

    @Override
    protected void renderers(EntityRenderersEvent.RegisterRenderers event) {
        draw(event, PopupBlocker.WINDOW, WindowRenderer::new);
    }
}
