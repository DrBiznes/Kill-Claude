package com.killclaude.ranch.play.client;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client side of the play things. */
public final class PlayClient {
    private PlayClient() {}

    public static void init(IEventBus modBus) {
        Bouncing.init(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.addListener((RenderLevelStageEvent event) -> PlayHolo.render(event));
        TrampolineView.init(modBus);
        StageView.init(modBus);
        PoolView.init(modBus);
        RailView.init(modBus);
    }
}
