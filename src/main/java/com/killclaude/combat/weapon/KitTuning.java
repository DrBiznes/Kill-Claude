package com.killclaude.combat.weapon;

/**
 * Every player-kit tuning number. Mirrored in docs/m1/player-kit.md; change both.
 * Times are game ticks, distances blocks, speeds blocks/tick, angles degrees.
 */
public final class KitTuning {
    private KitTuning() {}

    // ---- Blade primary: 3-hit combo ----
    public static final double BLADE_SWING_INTERVAL = 6;
    /** Recovery after the cleave (hit 3) before hit 1 can start again. */
    public static final double BLADE_CLEAVE_RECOVERY = 9;
    /** The combo drops back to hit 1 this long after the last swing started (at least recovery + 7). */
    public static final int BLADE_COMBO_RESET = 16;
    public static final int BLADE_COMBO_RESET_SLACK = 7;
    public static final double BLADE_LIGHT_DAMAGE = 12;
    public static final double BLADE_LIGHT_RANGE = 3.2;
    public static final double BLADE_LIGHT_ARC = 110;
    public static final double BLADE_LIGHT_KNOCKBACK = 0.35;
    public static final double BLADE_LIGHT_KNOCKBACK_Y = 0.1;
    public static final double BLADE_CLEAVE_DAMAGE = 20;
    public static final double BLADE_CLEAVE_RANGE = 3.8;
    public static final double BLADE_CLEAVE_ARC = 360; // hit 3 is a spin (arsenal §6)
    public static final double BLADE_CLEAVE_KNOCKBACK = 0.9;
    public static final double BLADE_CLEAVE_KNOCKBACK_Y = 0.25;
    public static final int BLADE_CLEAVE_HIT_STOP = 3;
    /** Impulse the client gives itself when its cleave is confirmed: where the movement keys point, forward with none held. */
    public static final double BLADE_CLEAVE_STEP = 0.45;
    /** Targets closer than this (plus their half width) are hit regardless of facing. */
    public static final double BLADE_POINT_BLANK = 0.9;
    /** Vertical reach below the feet / above the feet; each grows by up to PITCH_BONUS when looking that way. */
    public static final double BLADE_REACH_DOWN = 1.0;
    public static final double BLADE_REACH_UP = 2.6;
    public static final double BLADE_REACH_PITCH_BONUS = 1.5;

    // ---- Blade secondary: rising slash ----
    public static final double RISING_COOLDOWN = 80;
    public static final double RISING_DAMAGE = 15;
    public static final double RISING_RADIUS = 2.6;
    public static final double RISING_REACH_DOWN = 1.0;
    public static final double RISING_REACH_UP = 3.5;
    public static final double RISING_PLAYER_LAUNCH = 0.95;
    /** Fraction of the player's horizontal velocity kept through the launch. */
    public static final double RISING_HORIZONTAL_KEEP = 0.6;
    public static final double RISING_ENEMY_LAUNCH = 0.9;
    /** Knockback for enemies too big to launch. */
    public static final double RISING_HEAVY_KNOCKBACK = 0.3;
    public static final double RISING_HEAVY_KNOCKBACK_Y = 0.2;
    /** Primary lockout after the slash, so the launch reads before the air combo starts. */
    public static final int RISING_PRIMARY_LOCKOUT = 3;

    // ---- Double jump ----
    /** Client constant in M1; the server checks Stat.AIR_JUMPS. */
    public static final int AIR_JUMPS_CLIENT = 1;
    public static final double AIR_JUMP_BASE = 0.42;
    public static final double AIR_JUMP_SCALE = 1.1;
    // What it does to your speed along the ground is in combat/Momentum.

    /** Cooldown length in ticks after a rate stat, never below one tick. */
    public static double scaled(double baseTicks, double rate) {
        return Math.max(1.0, baseTicks / Math.max(0.1, rate));
    }

    public static int comboResetTicks(int swingCooldownTicks) {
        return Math.max(BLADE_COMBO_RESET, swingCooldownTicks + BLADE_COMBO_RESET_SLACK);
    }
}
