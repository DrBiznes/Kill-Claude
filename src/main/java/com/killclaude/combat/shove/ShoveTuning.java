package com.killclaude.combat.shove;

/** Force Push's numbers. Distances in blocks, times in ticks, speeds in blocks a tick. */
public final class ShoveTuning {
    private ShoveTuning() {}

    /** The blow itself, before anything crashes. */
    public static final double DAMAGE = 6;
    /** On top, for whoever is too heavy to throw: they take at once what a light one gets from the wall. */
    public static final double HEAVY_BONUS = 20;
    /** Thrown into a wall. */
    public static final double CRASH_WALL = 22;
    /** Thrown into another enemy: to both. */
    public static final double CRASH_ENEMY = 16;
    /** How much of the speed the enemy that was hit flies on with, and how often that goes on. */
    public static final double PASS_ON = 0.7;
    public static final int MAX_PASSES = 3;

    public static final double RANGE = 4.2;
    public static final double ARC = 120;
    public static final int INTERVAL = 14;
    public static final double THROW = 1.3;
    public static final double LIFT = 0.35;
    /** A heavy one slides back by this, less with knockback resistance. */
    public static final double NUDGE = 0.35;

    // --force: held, then let go.
    public static final int CHARGE = 16;
    public static final double FORCE_RANGE = 7;
    public static final double FORCE_ARC = 60;
    /** To its damage, throw and crashes. */
    public static final double FORCE_POWER = 1.7;
    public static final double FORCE_THROW = 1.4;
    public static final int FORCE_RECOVERY = 20;

    /** How long a throw can still end in a crash, and how fast it must be going. */
    public static final int FLIGHT = 24;
    public static final double CRASH_SPEED = 0.4;
}
