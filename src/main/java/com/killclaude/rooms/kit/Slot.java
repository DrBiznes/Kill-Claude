package com.killclaude.rooms.kit;

/**
 * Named materials (ROOM_KIT §2a). Rooms name these, never blocks; the layer kit turns each into a
 * block mix. Every kit provides all of them.
 */
public enum Slot {
    WALL_MAIN, WALL_BASE, WALL_ACCENT,
    PILLAR,
    FLOOR_MAIN, FLOOR_ALT, FLOOR_EDGE,
    PLATFORM,
    RIM,
    CEILING,
    /** Ceiling beams between coffers. */
    BEAM,
    GLASS,
    LIGHT,
    METAL,
    GROWTH,
    BACKING
}
