package com.killclaude.physics.page;

import com.killclaude.physics.SableBridge;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Wiring of pages that turn. */
public final class PageModule {
    private PageModule() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").playToClient(Passing.Payload.TYPE, Passing.Payload.CODEC,
                (payload, context) -> Passing.put(context.player(), payload.page(), payload.ticks())));
        PageBlocks.init(modBus);
        SableBridge.onPrePhysicsTick((level, seconds) -> {
            Page.physics(level, seconds);
            PageRoom.physics(level, seconds);
        });
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (event.getLevel() instanceof ServerLevel level) {
                Page.tick(level);
                PageRoom.tick(level);
            }
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            Page.clear();
            PageRoom.clear();
            Passing.clear();
        });
    }
}
