package com.killclaude.world;

import com.killclaude.KcIds;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Fixed geometry of the test arena. Everything is mirrored through the centre, which sits on the
 * block corner (0, 0) so the 48x48 floor is symmetric. See docs/m1/arena.md.
 */
public final class ArenaLayout {
    private ArenaLayout() {}

    /** Bump to make existing worlds rebuild the arena the next time someone enters. */
    public static final int BUILD_VERSION = 1;

    /** Y of the floor blocks. Entities stand at {@link #STAND_Y}. */
    public static final int FLOOR_Y = 64;
    public static final double STAND_Y = FLOOR_Y + 1;

    /** Playable floor blocks span MIN..MAX inclusive on both axes (48 blocks). */
    public static final int MIN = -24;
    public static final int MAX = 23;
    /** Boundary wall columns sit just outside the playable floor. */
    public static final int WALL_MIN = MIN - 1;
    public static final int WALL_MAX = MAX + 1;
    /** Visible wall height in blocks; barriers continue above it up to BARRIER_TOP_Y. */
    public static final int WALL_HEIGHT = 2;
    public static final int BARRIER_TOP_Y = FLOOR_Y + 32;

    public static final double CENTER_X = 0.0;
    public static final double CENTER_Z = 0.0;
    public static final float SPAWN_YAW = 0.0f;

    /** Main enemy spawn ring. */
    public static final double SPAWN_RING_RADIUS = 16.0;
    public static final int SPAWN_RING_SLOTS = 16;
    /** Overflow rings, used only when the main ring has no free slot left. */
    public static final double OUTER_RING_RADIUS = 20.0;
    public static final double INNER_RING_RADIUS = 13.5;

    /** Enemies never spawn closer than this (horizontal) to a player. */
    public static final double MIN_SPAWN_DISTANCE = 8.0;

    public static boolean isArena(Level level) {
        return level != null && level.dimension() == KcIds.ARENA;
    }

    public static Vec3 playerSpawn() {
        return new Vec3(CENTER_X, STAND_Y, CENTER_Z);
    }

    /** Position of slot {@code index} on a ring; {@code angleOffsetSlots} shifts it by a fraction of a slot. */
    public static Vec3 ringSlot(double radius, int index, double angleOffsetSlots) {
        double angle = (index + angleOffsetSlots) * (Mth.TWO_PI / SPAWN_RING_SLOTS);
        return new Vec3(CENTER_X + radius * Math.cos(angle), STAND_Y, CENTER_Z + radius * Math.sin(angle));
    }

    /** True while a position is inside the boundary and at a sane height. */
    public static boolean inBounds(double x, double y, double z) {
        return x > WALL_MIN - 1 && x < WALL_MAX + 2 && z > WALL_MIN - 1 && z < WALL_MAX + 2
                && y > FLOOR_Y - 4 && y < BARRIER_TOP_Y + 16;
    }
}
