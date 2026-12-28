package com.killclaude.combat.thrown;

/** Numbers for the grenades. Mirrored in docs/m1b/arsenal.md §4; change both together. */
public final class ThrownTuning {
    private ThrownTuning() {}

    public static final double GRENADE_THROW_SPEED = 1.1;
    public static final double GRENADE_LOB_SPEED = 0.6;
    public static final int GRENADE_COOLDOWN = 10;
    public static final int GRENADE_STACK = 16;

    public static final int FRAG_FUSE = 30;
    public static final int FRAG_BOUNCES = 2;
    public static final double FRAG_BOUNCE_KEEP = 0.45;
    /** Four light swings of the Blade, to everything near. */
    public static final double FRAG_DAMAGE = 45.0;
    public static final double FRAG_RADIUS = 4.0;
    /** Damage at the edge of the radius, as a fraction. */
    public static final double FRAG_EDGE = 0.5;

    /** Stasis charge: arms when it sticks, lasts this long. */
    public static final int STASIS_TICKS = 100;
    public static final double STASIS_RADIUS = 5.0;
    /** Slowness amplifier 3 = 60%. */
    public static final int STASIS_SLOW_AMPLIFIER = 3;
    /** Unarmed stasis charges give up after this (fell into the void). */
    public static final int STASIS_MAX_FLIGHT = 100;
}
