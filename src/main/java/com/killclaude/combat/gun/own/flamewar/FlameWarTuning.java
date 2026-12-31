package com.killclaude.combat.gun.own.flamewar;

/** The numbers of Flame War. What they may add up to is in docs/m1b/gun_rework.md §5. */
public final class FlameWarTuning {
    private FlameWarTuning() {}

    public static final int MAGAZINE = 10;
    /** One for its trick and one for each of Iron's Arms' modifiers it is built with. */
    public static final int SLOTS = 4;
    public static final int RELOAD_TICKS = 30;
    /** Before its modifiers and {@code power()}. */
    public static final double DAMAGE = 7.0;
    /** Degrees. */
    public static final double SPREAD = 2.0;
    public static final double BLOWBACK = 0.05;
    /** Ticks between two shots. */
    public static final int FIRE_DELAY = 4;
}
