package com.killclaude.combat.gun.own.edgecase;

/** The numbers of Edge Case. What they may add up to is in docs/m1b/gun_rework.md §5. */
public final class EdgeCaseTuning {
    private EdgeCaseTuning() {}

    public static final int MAGAZINE = 6;
    /** One for its trick and one for each of Iron's Arms' modifiers it is built with. */
    public static final int SLOTS = 5;
    public static final int RELOAD_TICKS = 40;
    /** Before its modifiers and {@code power()}. */
    public static final double DAMAGE = 10.0;
    /** Degrees. */
    public static final double SPREAD = 1.0;
    public static final double BLOWBACK = 0.125;
    /** Ticks between two shots. */
    public static final int FIRE_DELAY = 10;

    /** Edge Case: damage added per bounce up to the maximum, how far a bounce looks for an enemy, and reload speed. */
    public static final double BANK_PER_BOUNCE = 0.5;
    public static final double BANK_MAX = 1.5;
    public static final double BANK_RANGE = 24;
    public static final double BANK_RELOAD = 1.5;
}
