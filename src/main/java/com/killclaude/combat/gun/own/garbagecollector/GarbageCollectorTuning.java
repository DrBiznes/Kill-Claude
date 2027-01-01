package com.killclaude.combat.gun.own.garbagecollector;

/** The numbers of Garbage Collector. What they may add up to is in docs/m1b/gun_rework.md §5. */
public final class GarbageCollectorTuning {
    private GarbageCollectorTuning() {}

    public static final int MAGAZINE = 1;
    /** One for its trick and one for each of Iron's Arms' modifiers it is built with. */
    public static final int SLOTS = 1;
    public static final int RELOAD_TICKS = 60;
    /** Before its modifiers and {@code power()}. */
    public static final double DAMAGE = 18.0;
    /** Degrees. */
    public static final double SPREAD = 0.5;
    public static final double BLOWBACK = 0;
    /** Ticks between two shots. */
    public static final int FIRE_DELAY = 1;

    /** The cube: blocks a tick, how it falls, how long it flies. */
    public static final double CUBE_SPEED = 3, CUBE_GRAVITY = 0.02;
    public static final int CUBE_LIFE = 45;
    /** Where it lands it pulls for so long, from so far, so fast (blocks a tick); then the press closes, on whoever is so near, for so much of the shot. */
    public static final int PULL_TICKS = 14;
    public static final double PULL_RADIUS = 4.5, PULL_SPEED = 0.5, CRUNCH_RADIUS = 2.4, CRUNCH = 0.09;
    /** Every so many shots it is a bale: this much of a cube's damage, and this much of its reach. */
    public static final int BALE_EVERY = 3;
    public static final double BALE_DAMAGE = 1.5, BALE_REACH = 1.55;
    /** While it reloads: how far and how wide it breathes in, to which spot before one, how fast, and until which part of the reload. */
    public static final double BREATH_REACH = 11, BREATH_ARC = 70, BREATH_SPOT = 5, BREATH_PULL = 0.16;
    public static final float BREATHES_UNTIL = 0.74f;
}
