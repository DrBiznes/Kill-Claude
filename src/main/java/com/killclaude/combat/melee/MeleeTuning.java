package com.killclaude.combat.melee;

/**
 * The numbers of the melee weapons with chains (docs/m1b/arsenal.md §4c). Distances in blocks, times in ticks, speeds in blocks a tick.
 * On one enemy a Common does about 40 a second, an Uncommon 44, a Rare 50.
 */
public final class MeleeTuning {
    private MeleeTuning() {}

    // Pointer, a spear: long and narrow.
    public static final double THRUST_DAMAGE = 17, LONG_THRUST_DAMAGE = 28;
    public static final double THRUST_REACH = 5, LONG_THRUST_REACH = 6, THRUST_WIDTH = 1;
    public static final int THRUST_TICKS = 9, LONG_THRUST_TICKS = 13;

    public static final double SKEWER_DAMAGE = 34;
    /** How far ahead of you the tip is, and how wide the lane. */
    public static final double SKEWER_REACH = 3, SKEWER_WIDTH = 1.8;
    public static final double SKEWER_SPEED = 1.15;
    public static final int SKEWER_TICKS = 8, SKEWER_RECHARGE = 100;

    // Tab and Shift, two curved swords: quick and close.
    public static final double CUT_DAMAGE = 11, CROSS_DAMAGE = 19;
    public static final double CUT_REACH = 3, CUT_ARC = 110, CROSS_ARC = 150, CUT_STEP = 0.22, CROSS_STEP = 0.4;
    public static final int CUT_TICKS = 5, CROSS_TICKS = 9;

    public static final double DANCE_DAMAGE = 9, DANCE_RADIUS = 3.2;
    /** How much faster you walk while you spin. */
    public static final double DANCE_SPEED = 0.35;
    public static final int DANCE_EVERY = 4, DANCE_TICKS = 50, DANCE_RECHARGE = 100;

    // Legacy Code, a slab of old stone: slow and huge.
    public static final double SLAB_DAMAGE = 45, SMASH_DAMAGE = 70, SMASH_HELD_DAMAGE = 110;
    public static final double SLAB_REACH = 4.4, SLAB_ARC = 160, SMASH_REACH = 5, SMASH_ARC = 80;
    public static final int SLAB_TICKS = 18, SLAB_LANDS = 6, SMASH_TICKS = 28, SMASH_LANDS = 8, SMASH_HOLD = 20;

    public static final double PLUNGE_DAMAGE = 60, PLUNGE_RADIUS = 4.5, PLUNGE_LAUNCH = 0.7;
    public static final double LEAP_AHEAD = 0.75, LEAP_UP = 0.85, PLUNGE_DOWN = 1.1;
    /** When the slab tips over and pulls you down, and when a leap that never lands is given up. */
    public static final int PLUNGE_FROM = 11, PLUNGE_GIVE_UP = 80, PLUNGE_RECHARGE = 160;
}
