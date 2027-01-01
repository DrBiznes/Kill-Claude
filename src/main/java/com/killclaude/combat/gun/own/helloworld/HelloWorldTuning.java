package com.killclaude.combat.gun.own.helloworld;

/** The numbers of Hot Take. What they may add up to is in docs/m1b/gun_rework.md §5. */
public final class HelloWorldTuning {
    private HelloWorldTuning() {}

    public static final int MAGAZINE = 6;
    /** One for its trick and one for each of Iron's Arms' modifiers it is built with. */
    public static final int SLOTS = 2;
    public static final int RELOAD_TICKS = 40;
    /** Before its modifiers and {@code power()}. */
    public static final double DAMAGE = 10.0;
    /** Degrees. */
    public static final double SPREAD = 1.0;
    public static final double BLOWBACK = 0.125;
    /** Ticks between two shots. */
    public static final int FIRE_DELAY = 10;
}
