package com.killclaude.combat.gun.own.garbagecollector;

/** The numbers of Garbage Collector. What they may add up to is in docs/m1b/gun_rework.md §5. */
public final class GarbageCollectorTuning {
    private GarbageCollectorTuning() {}

    public static final int MAGAZINE = 1;
    /** One for its trick and one for each of Iron's Arms' modifiers it is built with. */
    public static final int SLOTS = 4;
    public static final int RELOAD_TICKS = 60;
    /** Before its modifiers and {@code power()}. */
    public static final double DAMAGE = 18.0;
    /** Degrees. */
    public static final double SPREAD = 0.5;
    public static final double BLOWBACK = 0;
    /** Ticks between two shots. */
    public static final int FIRE_DELAY = 1;
}
