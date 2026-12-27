package com.killclaude.combat.thrown;

/** Numbers for the Chakram and grenades. Mirrored in docs/m1b/arsenal.md §4; change both together. */
public final class ThrownTuning {
    private ThrownTuning() {}

    // --- Chakram (shared by every tier; per-tier numbers are ChakramStats) ------------------------
    public static final float CHAKRAM_SIZE = 0.5f;
    /** No drop for this many blocks after a throw or a bounce. */
    public static final double CHAKRAM_FLAT_BLOCKS = 14.0;
    public static final double CHAKRAM_GRAVITY = 0.03;
    /** Each bounce takes this much off the distance travelled, so it flies flat again. */
    public static final double CHAKRAM_BOUNCE_AIRTIME = 6.0;
    /** Speed kept through a bounce. */
    public static final double CHAKRAM_BOUNCE_KEEP = 0.95;
    public static final double CHAKRAM_HIT_INFLATE = 0.35;
    /** Extra reach up and down: a flat disc still clips short enemies (Tokens) when thrown level. */
    public static final double CHAKRAM_HIT_INFLATE_Y = 0.7;
    public static final double CHAKRAM_KNOCKBACK = 0.35;
    /** Reaching you inside this radius is a plain (automatic) catch. */
    public static final double CHAKRAM_CATCH_RADIUS = 1.3;
    /** Return speed inside the catch window (blocks/tick): slow enough to react to the cue. */
    public static final double CHAKRAM_WINDOW_SPEED = 0.9;
    /** Hard limit: it vanishes and the item is ready again. */
    public static final int CHAKRAM_MAX_TICKS = 200;

    // --- Grenades ---------------------------------------------------------------------------------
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
