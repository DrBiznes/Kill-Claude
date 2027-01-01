package com.killclaude.combat.gun.own.breakingchange;

/** The numbers of Breaking Change. What they may add up to is in docs/m1b/gun_rework.md §5. */
public final class BreakingChangeTuning {
    private BreakingChangeTuning() {}

    public static final int MAGAZINE = 2;
    /** One for its trick and one for each of Iron's Arms' modifiers it is built with. */
    public static final int SLOTS = 2;
    public static final int RELOAD_TICKS = 30;
    /** Before its modifiers and {@code power()}. */
    public static final double DAMAGE = 22.0;
    /** Degrees. */
    public static final double SPREAD = 7.0;
    public static final double BLOWBACK = 0.75;
    /** Ticks between two shots. */
    public static final int FIRE_DELAY = 1;
    public static final int PELLETS = 8;

    /** Breaking Change: speed given in the air (or by a shot at the floor), on the ground, and the most sideways speed it can build. */
    public static final double KICK_AIR = 0.95;
    public static final double KICK_GROUND = 0.2;
    public static final double KICK_MAX_SPEED = 1.3;

    /** The cracks round what it hits: how far, and what they do to whoever no pellet met. */
    public static final double FRACTURE_RADIUS = 3;
    public static final double FRACTURE_DAMAGE = 4.5;
    /** Ticks until the halves meet again, and until the front is back that flew off with the last shell. */
    public static final int SNAP_TICKS = 6, FRONT_TICKS = 13;
    /** Blocks. */
    public static final double FRONT_FAR = 4.5;
}
