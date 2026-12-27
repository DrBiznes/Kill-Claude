package com.killclaude.combat;

import com.killclaude.items.Stacking;

/**
 * The moves that come from an item found during a run ({@code items/Passive.of}), or are lent by a branch
 * (COMBAT_AND_ITEMS §2.5). Double Jump is not here: everyone always has it, and its count is
 * {@link Stat#AIR_JUMPS}. {@link #bit()} builds the mask the server sends to the client.
 */
public enum Move {
    WALL_KICK("wall_kick"),
    SLAM("slam"),
    LEAP("leap");

    private final String id;

    Move(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    public int bit() {
        return 1 << ordinal();
    }

    public boolean in(int mask) {
        return (mask & bit()) != 0;
    }

    /** Shared by client prediction and the server, so both agree. v0 numbers, tune in playtest. */
    public static final class Tuning {
        private Tuning() {}

        // Slam: press sneak in the air at least SLAM_MIN_HEIGHT above the floor.
        public static final double SLAM_MIN_HEIGHT = 2.0;
        public static final double SLAM_SPEED = 1.6;
        /** Height at which the shockwave stops growing; also a full height bar on the HUD. */
        public static final double SLAM_FULL_HEIGHT = 12.0;
        public static final double SLAM_DAMAGE_BASE = 10;
        public static final double SLAM_DAMAGE_PER_BLOCK = 2;
        public static final double SLAM_RADIUS_BASE = 2.0;
        public static final double SLAM_RADIUS_PER_BLOCK = 0.25;
        public static final double SLAM_KNOCKBACK = 0.6;
        /** Jump within this many ticks of a Slam's landing and you shoot off, faster from higher up. */
        public static final int SLAM_DASH_WINDOW = 6;
        public static final double SLAM_DASH_BASE = 0.35;
        public static final double SLAM_DASH_PER_BLOCK = 0.03;
        public static final double SLAM_DASH_MAX = 0.65;

        // Wall Kick: jump in the air while touching a wall.
        /** How close a wall must be to the player's side, in blocks. */
        public static final double WALL_REACH = 0.3;
        public static final double WALL_KICK_UP = 0.6;
        public static final double WALL_KICK_PUSH = 0.42;
        /** Speed along the wall is kept, up to this. */
        public static final double WALL_KICK_ALONG = 0.5;
        /** Brief slow fall after a kick: falling speed is capped for this many ticks. */
        public static final int WALL_KICK_SLOW_TICKS = 8;
        public static final double WALL_KICK_FALL_CAP = 0.12;
        /** After a kick you hit this much harder for a while. Each copy adds as much again. */
        public static final double WALL_KICK_DAMAGE = 0.15;
        public static final int WALL_KICK_DAMAGE_TICKS = 60;

        // Leap: jump while sprinting, on the ground.
        public static final double LEAP_SPEED = 1.15;
        public static final double LEAP_UP = 0.5;
        /** For this long the lunge holds its speed while you hold the way you fly; holding back brakes. */
        public static final int LEAP_GLIDE_TICKS = 20;
        public static final double LEAP_GLIDE = 1.03;
        public static final int LEAP_COOLDOWN = 30;
        /** More copies bring it back sooner, but never in less than half the time: it must not become flying. Its damage has no limit. */
        public static final Stacking LEAP_COOLDOWN_STACKING = Stacking.upTo(2);
        public static final double LEAP_DAMAGE = 15;
        public static final double LEAP_RADIUS = 2.0;
        public static final double LEAP_KNOCKBACK = 0.5;

        /** Ticks until the next Leap. Never how far one goes: no gap in any level would hold (COMBAT_AND_ITEMS §2.5). */
        public static int leapCooldown(int copies) {
            return (int) Math.ceil(LEAP_COOLDOWN / LEAP_COOLDOWN_STACKING.of(Math.max(1, copies)));
        }
    }
}
