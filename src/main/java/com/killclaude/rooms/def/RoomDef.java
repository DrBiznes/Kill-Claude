package com.killclaude.rooms.def;

import com.killclaude.rooms.shell.Shell;

/**
 * One room, as code (ROOM_KIT §4). It runs only in the bake; the game stamps the baked structure.
 * A room names slots and roles, never blocks, so every layer kit it allows can skin it.
 */
public interface RoomDef {
    /** What the room is. */
    RoomMeta meta();

    /** Zones, sockets and wall pins: what the shell generator skins. */
    void shape(Shell s);

    /** The bespoke pass: runs after the shell and wins over it. */
    void build(RoomBuilder b);
}
