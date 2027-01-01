package com.killclaude.combat.gun.own.ducklauncher;

/** The numbers of Rubber Duck Launcher. What they may add up to is in docs/m1b/gun_rework.md §5. */
public final class DuckLauncherTuning {
    private DuckLauncherTuning() {}

    /** Everybody within DUCK_RADIUS of the burst takes all of it. */
    public static final double DUCK_DAMAGE = 18;
    public static final double DUCK_RADIUS = 2.5;
    public static final int DUCK_FIRE_DELAY = 10;
    public static final int DUCK_MAGAZINE = 6;
    public static final int DUCK_RELOAD_TICKS = 36;
    public static final double DUCK_SPREAD = 1;

    /** Blocks a tick, and what it loses to gravity in each. */
    public static final double DUCK_SPEED = 1.15;
    public static final double DUCK_GRAVITY = 0.05;

    /** How often it bounces before it bursts, how much speed a bounce gives back, and how high it hops off a floor at least. */
    public static final int DUCK_BOUNCES = 2;
    public static final double DUCK_BOUNCE = 0.65;
    public static final double DUCK_HOP = 0.28;
    public static final int DUCK_LIFE = 80;
    public static final double DUCK_PUSH = 0.35;
}
