package com.killclaude.combat.gun.own.uplink;

/** The numbers of Uplink. What they may add up to is in docs/m1b/gun_rework.md §5. */
public final class UplinkTuning {
    private UplinkTuning() {}

    /** One pulse, to everybody within UPLINK_RADIUS of the pillar. It comes down UPLINK_LOCK ticks after the first shot, which is a pulse too, and follows the aim at UPLINK_SPEED blocks a tick. */
    public static final double UPLINK_DAMAGE = 8;
    public static final double UPLINK_RADIUS = 2.5;
    public static final int UPLINK_LOCK = 10;
    public static final double UPLINK_SPEED = 0.7;
    public static final double UPLINK_RANGE = 48;
    public static final int UPLINK_FIRE_DELAY = 4;
    public static final int UPLINK_MAGAZINE = 20;
    public static final int UPLINK_RELOAD_TICKS = 40;

    /** Every so many rounds the light opens up: that many pulses in one, on top, to everybody within UPLINK_FULL_RADIUS. */
    public static final int UPLINK_CHARGE = 20;
    public static final double UPLINK_FULL = 9;
    public static final double UPLINK_FULL_RADIUS = 5;

    /** Ticks it stays after the last shot. */
    public static final int UPLINK_LINGER = 8;
}
