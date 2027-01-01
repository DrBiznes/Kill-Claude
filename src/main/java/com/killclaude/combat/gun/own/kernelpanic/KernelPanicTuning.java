package com.killclaude.combat.gun.own.kernelpanic;

/** The numbers of Kernel Panic. What they may add up to is in docs/m1b/gun_rework.md §5. */
public final class KernelPanicTuning {
    private KernelPanicTuning() {}

    /** The first blast, to everybody within PANIC_RADIUS. The second comes PANIC_GAP ticks later, PANIC_AGAIN times as strong and over PANIC_AGAIN_RADIUS. */
    public static final double PANIC_DAMAGE = 14;
    public static final double PANIC_RADIUS = 3;
    public static final double PANIC_AGAIN = 1.6;
    public static final double PANIC_AGAIN_RADIUS = 4.5;
    public static final int PANIC_GAP = 12;
    public static final int PANIC_FIRE_DELAY = 14;
    public static final int PANIC_MAGAZINE = 4;
    public static final int PANIC_RELOAD_TICKS = 40;
    public static final double PANIC_SPREAD = 1;
    public static final double PANIC_SPEED = 1.3;
    public static final double PANIC_GRAVITY = 0.045;
    public static final int PANIC_LIFE = 80;

    /** How hard the first blast throws up, and the second away. */
    public static final double PANIC_LIFT = 0.55;
    public static final double PANIC_PUSH = 0.6;
}
