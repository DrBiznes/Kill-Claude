package com.killclaude.combat.gun.own.fullstop;

/** The numbers of Full Stop. What they may add up to is in docs/m1b/gun_rework.md §5. */
public final class FullStopTuning {
    private FullStopTuning() {}

    public static final int MAGAZINE = 4;
    /** One for its trick and one for each of Iron's Arms' modifiers it is built with. */
    public static final int SLOTS = 2;
    public static final int RELOAD_TICKS = 50;
    /** Before its modifiers and {@code power()}. */
    public static final double DAMAGE = 12.0;
    /** Degrees. */
    public static final double SPREAD = 1.0;
    public static final double BLOWBACK = 0;
    /** Ticks between two shots. */
    public static final int FIRE_DELAY = 20;

    /** Full Stop: damage and fire rate over the plain Arquebus, how many hits in a row end in the big one, its multiplier, and its shockwave. */
    public static final int PUNCTUATION_ROW = 4;
    public static final double PUNCTUATION_DAMAGE = 1.4;
    public static final double PUNCTUATION_FIRE_RATE = 1.4;
    public static final double PUNCTUATION_LAST = 3.0;
    public static final double PUNCTUATION_WAVE = 12;
    public static final double PUNCTUATION_RADIUS = 3.5;
}
