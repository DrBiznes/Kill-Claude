package com.killclaude.combat.thrown;

/** Numbers for the grenades and the weapons one throws. Mirrored in docs/m1b/arsenal.md §4 and §4c; change both together. */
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

    /** Zip Bomb: packs everybody near together, then bursts. */
    public static final int ZIP_TICKS = 24;
    public static final double ZIP_RADIUS = 7.0;
    /** Blocks a tick, at most. */
    public static final double ZIP_PULL = 0.55;
    public static final double ZIP_DAMAGE = 40.0;
    public static final double ZIP_BURST_RADIUS = 3.5;

    // Cherry Picks: many small ones that stay where they hit, and all of them back at once.
    public static final double PICK_DAMAGE = 9, PICK_BACK_DAMAGE = 5;
    public static final double PICK_SPEED = 2.2, PICK_GRAVITY = 0.012, PICK_BACK_SPEED = 1.7, PICK_WIDE = 0.25, PICK_BACK_WIDE = 0.45;
    public static final int PICK_COOLDOWN = 6, PICK_BACK_COOLDOWN = 10;
    /** So many are out at most: one more and the oldest is gone. They lie there for so long. */
    public static final int PICKS = 12, PICK_LIFE = 400;

    // Throw Exception, a javelin: the longer you aim, the farther and harder.
    public static final double JAVELIN_DAMAGE = 20, JAVELIN_FULL_DAMAGE = 54;
    public static final double JAVELIN_SPEED = 1.7, JAVELIN_FULL_FASTER = 1.75, JAVELIN_GRAVITY = 0.025, JAVELIN_WIDE = 0.35;
    public static final int JAVELIN_AIM = 20, JAVELIN_COOLDOWN = 12, JAVELIN_STAYS = 50;
    /** Up and back, and three in a fan from up there. */
    public static final double VAULT_BACK = 0.75, VAULT_UP = 0.72, VAULT_FAN = 11;
    public static final int VAULT_THROWS = 6, VAULT_RECHARGE = 160;
}
