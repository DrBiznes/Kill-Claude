package com.killclaude.rooms;

import com.killclaude.rooms.bake.RoomBake;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;

/** Rooms wiring: the bake as a datagen provider, and {@code /killclaude room}. */
public final class RoomsModule {
    private RoomsModule() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(RoomBake::gather);
        NeoForge.EVENT_BUS.addListener(RoomCommands::register);
    }
}
