package com.killclaude.combat.gun.own.packetstorm.client;

import com.killclaude.combat.gun.own.client.OwnGunClient;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import com.killclaude.combat.gun.own.packetstorm.PacketStorm;

public final class PacketStormClient extends OwnGunClient {
    public PacketStormClient() {
        super(PacketStorm.GUN);
    }

    @Override
    protected void renderers(EntityRenderersEvent.RegisterRenderers event) {
        draw(event, PacketStorm.LETTER, LetterRenderer::new);
    }
}
