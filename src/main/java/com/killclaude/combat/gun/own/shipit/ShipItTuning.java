package com.killclaude.combat.gun.own.shipit;

/** The numbers of Ship It. What they may add up to is in docs/m1b/gun_rework.md §5. */
public final class ShipItTuning {
    private ShipItTuning() {}

    /** The rocket: all of it within SHIP_FULL blocks, falling to SHIP_EDGE of it at SHIP_RADIUS. */
    public static final double SHIP_DAMAGE = 41;
    public static final double SHIP_RADIUS = 4.5;
    public static final double SHIP_FULL = 2;
    public static final double SHIP_EDGE = 0.5;

    /** What comes out of the blast: so many, each for this much of the rocket, at enemies within SHIP_HOTFIX_RANGE. */
    public static final int SHIP_HOTFIXES = 4;
    public static final double SHIP_HOTFIX = 0.1;
    public static final double SHIP_HOTFIX_RANGE = 14;

    /** Every so many rockets are a big release: a container comes down where it hit, so many ticks later, and does so many times the rocket to everybody within SHIP_CONTAINER_RADIUS. */
    public static final int SHIP_CHARGE = 4;
    public static final int SHIP_CONTAINER_FALL = 14;
    public static final double SHIP_CONTAINER = 90 / 41.0;
    public static final double SHIP_CONTAINER_RADIUS = 4.5;

    public static final int SHIP_FIRE_DELAY = 20;
    public static final int SHIP_MAGAZINE = 2;
    public static final int SHIP_RELOAD_TICKS = 50;

    /** Blocks a tick as it leaves, what that is multiplied by each tick, and where it stops growing. */
    public static final double SHIP_SPEED = 0.7;
    public static final double SHIP_FASTER = 1.12;
    public static final double SHIP_TOP_SPEED = 2.6;
    public static final int SHIP_LIFE = 70;
    public static final double SHIP_PUSH = 0.8;
    public static final double HOTFIX_SPEED = 0.85;
    public static final int HOTFIX_LIFE = 50;
}
