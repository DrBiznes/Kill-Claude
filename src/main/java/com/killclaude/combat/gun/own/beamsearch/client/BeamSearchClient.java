package com.killclaude.combat.gun.own.beamsearch.client;

import com.killclaude.combat.gun.own.client.OwnGunClient;
import com.killclaude.combat.gun.own.beamsearch.BeamSearch;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class BeamSearchClient extends OwnGunClient {
    public BeamSearchClient() {
        super(BeamSearch.GUN);
    }

    @Override
    protected void renderers(EntityRenderersEvent.RegisterRenderers event) {
        draw(event, BeamSearch.BEAM, BeamRenderer::new);
    }
}
