package com.killclaude.world;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

/** Test arena wiring: dimension, /killclaude arena commands, arena stash. OWNER: arena agent. */
public final class ArenaModule {
    private ArenaModule() {}

    public static void init(IEventBus modBus) {
        ArenaSession.register(modBus);
        ArenaEvents.register(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.addListener(ArenaCommands::register);
    }
}
