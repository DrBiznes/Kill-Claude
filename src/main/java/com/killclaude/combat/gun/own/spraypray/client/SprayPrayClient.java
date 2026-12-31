package com.killclaude.combat.gun.own.spraypray.client;

import com.killclaude.combat.gun.own.client.ModelShotRenderer;
import com.killclaude.combat.gun.own.client.OwnGunClient;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import com.killclaude.combat.gun.own.spraypray.SprayPray;

public final class SprayPrayClient extends OwnGunClient {
    public SprayPrayClient() {
        super(SprayPray.GUN);
    }

    @Override
    protected void renderers(EntityRenderersEvent.RegisterRenderers event) {
        draw(event, SprayPray.DROP, c -> new ModelShotRenderer<>(c, SprayPray.GUN, "drop", 2.2f, 0));
    }
}
