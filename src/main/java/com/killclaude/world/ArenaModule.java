package com.killclaude.world;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

/** The game's own world, test arena and playground wiring: dimensions, /killclaude commands, arena stash. OWNER: arena agent. */
public final class ArenaModule {
    private ArenaModule() {}

    public static void init(IEventBus modBus) {
        ArenaSession.register(modBus);
        ArenaEvents.register(NeoForge.EVENT_BUS);
        PlaygroundEvents.register(NeoForge.EVENT_BUS);
        com.killclaude.playground.PlaygroundModule.init(NeoForge.EVENT_BUS);
        Home.register(NeoForge.EVENT_BUS);
        NeoForge.EVENT_BUS.addListener(ArenaCommands::register);
    }
}
