package com.killclaude.combat.thrown;

/** Numbers for the Chakram and grenades. Mirrored in docs/m1b/arsenal.md §4; change both together. */
public final class ThrownTuning {
    private ThrownTuning() {}

    // --- Chakram ----------------------------------------------------------------------------------
    public static final float CHAKRAM_SIZE = 0.5f;
    /** Blocks per tick on the way out. */
    public static final double CHAKRAM_SPEED = 1.6;
    public static final double CHAKRAM_RETURN_SPEED = 1.5;
    /** No drop for this many blocks after a throw or a bounce. */
    public static final double CHAKRAM_FLAT_BLOCKS = 14.0;
    public static final double CHAKRAM_GRAVITY = 0.03;
    /** Turns back after this far, or after {@link #CHAKRAM_OUT_TICKS}. */
    public static final double CHAKRAM_RANGE = 20.0;
    public static final int CHAKRAM_OUT_TICKS = 36;
    public static final int CHAKRAM_BOUNCES = 3;
    /** Each bounce: +25% damage. */
    public static final double CHAKRAM_BOUNCE_BONUS = 0.25;
    /** Each bounce takes this much off the distance travelled, so it flies flat again. */
    public static final double CHAKRAM_BOUNCE_AIRTIME = 6.0;
    /** Speed kept through a bounce. */
    public static final double CHAKRAM_BOUNCE_KEEP = 0.95;
    public static final double CHAKRAM_DAMAGE = 9.0;
    public static final double CHAKRAM_HIT_INFLATE = 0.35;
    /** Extra reach up and down: a flat disc still clips short enemies (Tokens) when thrown level. */
    public static final double CHAKRAM_HIT_INFLATE_Y = 0.7;
    public static final double CHAKRAM_CATCH_RADIUS = 1.3;
    /** Hard limit: it vanishes and the item is ready again. */
    public static final int CHAKRAM_MAX_TICKS = 200;
    /** Cooldown after a catch on the ground. An airborne catch has none. */
    public static final int CHAKRAM_CATCH_RECOVERY = 8;

    // --- Grenades ---------------------------------------------------------------------------------
    public static final double GRENADE_THROW_SPEED = 1.1;
    public static final double GRENADE_LOB_SPEED = 0.6;
    public static final int GRENADE_COOLDOWN = 10;
    public static final int GRENADE_STACK = 8;

    public static final int FRAG_FUSE = 30;
    public static final int FRAG_BOUNCES = 2;
    public static final double FRAG_BOUNCE_KEEP = 0.45;
    public static final double FRAG_DAMAGE = 12.0;
    public static final double FRAG_RADIUS = 3.5;
    /** Damage at the edge of the radius, as a fraction. */
    public static final double FRAG_EDGE = 0.5;

    /** Stasis charge: arms when it sticks, lasts this long. */
    public static final int STASIS_TICKS = 60;
    public static final double STASIS_RADIUS = 4.0;
    /** Slowness amplifier 2 = 45%; the closest vanilla step to "60% speed". */
    public static final int STASIS_SLOW_AMPLIFIER = 2;
    /** Unarmed stasis charges give up after this (fell into the void). */
    public static final int STASIS_MAX_FLIGHT = 100;
}
