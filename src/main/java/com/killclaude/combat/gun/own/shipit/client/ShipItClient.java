package com.killclaude.combat.gun.own.shipit.client;

import com.killclaude.combat.gun.own.client.OwnGunClient;
import com.killclaude.combat.gun.own.shipit.ShipIt;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class ShipItClient extends OwnGunClient {
    public ShipItClient() {
        super(ShipIt.GUN);
    }

    @Override
    protected void renderers(EntityRenderersEvent.RegisterRenderers event) {
        draw(event, ShipIt.ROCKET, context -> new RocketRenderer<>(context, 1));
        draw(event, ShipIt.HOTFIX, context -> new RocketRenderer<>(context, 0.45f));
    }
}
