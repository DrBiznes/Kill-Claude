package com.killclaude.combat.gun.own.coldcache;

/** The numbers of Cold Cache. What they may add up to is in docs/m1b/gun_rework.md §5. */
public final class ColdCacheTuning {
    private ColdCacheTuning() {}

    public static final int MAGAZINE = 1;
    /** One for its trick and one for each of Iron's Arms' modifiers it is built with. */
    public static final int SLOTS = 3;
    public static final int RELOAD_TICKS = 40;
    /** Before its modifiers and {@code power()}. */
    public static final double DAMAGE = 20.0;
    /** Degrees. */
    public static final double SPREAD = 3.0;
    public static final double BLOWBACK = 0.5;
    /** Ticks between two shots. */
    public static final int FIRE_DELAY = 1;
}
