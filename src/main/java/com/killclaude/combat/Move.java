package com.killclaude.combat;

/**
 * The movement upgrades found during a run (COMBAT_AND_ITEMS §2.5). Double Jump is not here: everyone
 * always has it, and its count is {@link Stat#AIR_JUMPS}. {@link #bit()} builds the mask the server
 * sends to the client.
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

        // Wall Kick: jump in the air while touching a wall.
        /** How close a wall must be to the player's side, in blocks. */
        public static final double WALL_REACH = 0.2;
        public static final double WALL_KICK_UP = 0.6;
        public static final double WALL_KICK_PUSH = 0.42;
        /** Brief slow fall after a kick: falling speed is capped for this many ticks. */
        public static final int WALL_KICK_SLOW_TICKS = 8;
        public static final double WALL_KICK_FALL_CAP = 0.12;

        // Leap: jump while sneaking, on the ground.
        public static final double LEAP_SPEED = 1.15;
        public static final double LEAP_UP = 0.5;
        public static final int LEAP_COOLDOWN = 30;
        public static final double LEAP_DAMAGE = 15;
        public static final double LEAP_RADIUS = 2.0;
        public static final double LEAP_KNOCKBACK = 0.5;
    }
}
