package com.killclaude.rooms.def;

import com.killclaude.rooms.content.dev.Arena;
import com.killclaude.rooms.content.dev.PhysArena;
import com.killclaude.rooms.content.dev.PhysLedge;
import com.killclaude.rooms.content.dev.Specimen;
import java.util.List;

/** Every room, listed by hand. There is no classpath scanning (ROOM_KIT §4a). */
public final class RoomIndex {
    private RoomIndex() {}

    public static List<RoomDef> all() {
        return List.of(
                new Specimen("dev/specimen", 0.0f, 0.0f),
                new Specimen("dev/specimen_deep", 1.0f, 1.0f),
                new Arena(),
                new PhysLedge(false),
                new PhysLedge(true),
                new PhysArena());
    }
}
