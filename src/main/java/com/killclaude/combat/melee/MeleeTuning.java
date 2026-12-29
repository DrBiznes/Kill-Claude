package com.killclaude.combat.melee;

/**
 * The numbers of the melee weapons with chains (docs/m1b/arsenal.md §4c). Distances in blocks, times in ticks, speeds in blocks a tick.
 * On one enemy a Common does about 40 a second, an Uncommon 46, a Rare 54, a Legendary 64 ({@code combat/loot/TierPower}, docs/TIERS.md §2a).
 */
public final class MeleeTuning {
    private MeleeTuning() {}

    // Pointer, a spear: long and narrow.
    public static final double THRUST_DAMAGE = 17, LONG_THRUST_DAMAGE = 28;
    public static final double THRUST_REACH = 5, LONG_THRUST_REACH = 6, THRUST_WIDTH = 1;
    public static final int THRUST_TICKS = 9, LONG_THRUST_TICKS = 13;

    public static final double SKEWER_DAMAGE = 34;
    /** How far ahead of you the tip is, and how wide the lane. */
    public static final double SKEWER_REACH = 3, SKEWER_WIDTH = 1.8;
    public static final double SKEWER_SPEED = 1.15;
    public static final int SKEWER_TICKS = 8, SKEWER_RECHARGE = 100;

    // Tab and Shift, two curved swords: quick and close.
    public static final double CUT_DAMAGE = 12, CROSS_DAMAGE = 19;
    public static final double CUT_REACH = 3, CUT_ARC = 110, CROSS_ARC = 150, CUT_STEP = 0.22, CROSS_STEP = 0.4;
    public static final int CUT_TICKS = 5, CROSS_TICKS = 9;

    public static final double DANCE_DAMAGE = 10, DANCE_RADIUS = 3.2;
    /** How much faster you walk while you spin. */
    public static final double DANCE_SPEED = 0.35;
    public static final int DANCE_EVERY = 4, DANCE_TICKS = 50, DANCE_RECHARGE = 100;

    // Legacy Code, a slab of old stone: slow and huge.
    public static final double SLAB_DAMAGE = 48, SMASH_DAMAGE = 76, SMASH_HELD_DAMAGE = 120;
    public static final double SLAB_REACH = 4.4, SLAB_ARC = 160, SMASH_REACH = 5, SMASH_ARC = 80;
    public static final int SLAB_TICKS = 18, SLAB_LANDS = 6, SMASH_TICKS = 28, SMASH_LANDS = 8, SMASH_HOLD = 20;

    public static final double PLUNGE_DAMAGE = 66, PLUNGE_RADIUS = 4.5, PLUNGE_LAUNCH = 0.7;
    public static final double LEAP_AHEAD = 0.75, LEAP_UP = 0.85, PLUNGE_DOWN = 1.1;
    /** When the slab tips over and pulls you down, and when a leap that never lands is given up. */
    public static final int PLUNGE_FROM = 11, PLUNGE_GIVE_UP = 80, PLUNGE_RECHARGE = 160;

    // Git Pull, a halberd with a hook: wide, and nobody stays away.
    public static final double POLE_DAMAGE = 28, ROUND_DAMAGE = 38;
    public static final double POLE_REACH = 4.2, POLE_ARC = 150, ROUND_ARC = 360;
    public static final int POLE_TICKS = 12, ROUND_TICKS = 17;

    public static final double HOOK_DAMAGE = 26, HOOK_REACH = 16, HOOK_WIDTH = 1;
    /** Blocks a tick, and how much room is left between the two. */
    public static final double HOOK_SPEED = 1.3, HOOK_STOPS = 1.4;
    public static final int HOOK_TICKS = 16, HOOK_STUN = 12, HOOK_RECHARGE = 120, HOOK_MISSED = 30;

    // Ban Hammer: two blows, and light ones fly.
    public static final double HAMMER_DAMAGE = 49, POUND_DAMAGE = 75;
    public static final double HAMMER_REACH = 3.8, HAMMER_ARC = 140, POUND_REACH = 4.2, POUND_ARC = 90;
    public static final int HAMMER_TICKS = 19, HAMMER_LANDS = 6, POUND_TICKS = 27, POUND_LANDS = 8;

    public static final double BAN_DAMAGE = 76, BAN_REACH = 4, BAN_ARC = 110, BAN_PUSH = 2.6, BAN_LIFT = 0.55;
    /** For whoever flies into a wall at more than so many blocks a tick. */
    public static final double BAN_WALL_DAMAGE = 40, BAN_WALL_SPEED = 0.35;
    public static final int BAN_LANDS = 7, BAN_FLIES = 24, BAN_RECHARGE = 160;

    // Zero Latency, a katana: three clean cuts, and patience.
    public static final double KATANA_DAMAGE = 25, KATANA_LAST_DAMAGE = 40;
    public static final double KATANA_REACH = 3.6, KATANA_ARC = 120, KATANA_LAST_ARC = 90, KATANA_STEP = 0.25;
    public static final int KATANA_TICKS = 8, KATANA_LAST_TICKS = 12;

    public static final double DRAW_DAMAGE = 70, DRAW_SHARP_DAMAGE = 110, DRAW_REACH = 10, DRAW_DOWN = 3, DRAW_UP = 5;
    /** After a draw right at the glint the blade stays live: every cut throws a crescent of light this far, for whoever the cut itself didn't reach. */
    public static final double WAVE_DAMAGE = 22, WAVE_REACH = 16, WAVE_WIDTH = 3, WAVE_SPEED = 2;
    public static final int WAVE_TICKS = 160;
    /** How much slower you walk with the sword sheathed. */
    public static final double DRAW_SLOW = -0.45;
    /** Until the glint, how long after it still counts as right on it, how long one can hold it, and how late the cuts show. */
    public static final int DRAW_READY = 16, DRAW_SHARP = 6, DRAW_HOLD = 70, DRAW_LATE = 7;
    public static final int DRAW_RECHARGE = 160, DRAW_CALLED_OFF = 10;

    // Singularity, a sword as long as two people: slow, and nothing gets away from it.
    public static final double HEAVY_DAMAGE = 58, CRUSH_DAMAGE = 90;
    public static final double HEAVY_REACH = 5.2, HEAVY_ARC = 160, CRUSH_REACH = 5.6, CRUSH_ARC = 80;
    public static final int HEAVY_TICKS = 18, HEAVY_LANDS = 6, CRUSH_TICKS = 28, CRUSH_LANDS = 8;

    /** The star over the blade draws in everyone within so far, light ones off their feet, and then the blade comes down. */
    public static final double COLLAPSE_REACH = 14, COLLAPSE_PULL = 0.95, COLLAPSE_HEAVY_PULL = 0.18;
    public static final double COLLAPSE_DAMAGE = 120, COLLAPSE_RADIUS = 6.5, COLLAPSE_LAUNCH = 0.9;
    /** How much slower you walk with the blade up. */
    public static final double COLLAPSE_SLOW = -0.6;
    public static final int COLLAPSE_TICKS = 34, COLLAPSE_RECHARGE = 240;

    // Hard Fork, a trident: long, and what it does once it does again, and again.
    public static final double TINE_DAMAGE = 27, LONG_TINE_DAMAGE = 45;
    public static final double TINE_REACH = 5.5, LONG_TINE_REACH = 6.5, TINE_WIDTH = 1.6;
    public static final int TINE_TICKS = 9, LONG_TINE_TICKS = 13;

    /** Thrown at the sky, it comes down as big as a tower where you look. From there the ground splits in two, and each crack in two again. */
    public static final double FORK_AIM = 28, FORK_DAMAGE = 110, FORK_RADIUS = 5.5, FORK_LAUNCH = 0.8;
    public static final double CRACK_DAMAGE = 55, CRACK_LENGTH = 10, CRACK_WIDTH = 2.2, CRACK_ANGLE = 28, CRACK_SPEED = 1.25;
    public static final int FORK_FALLS = 16, FORK_RECHARGE = 240;

    // Backslash, a sabre: three cuts, and never there when the answer comes.
    public static final double SABRE_DAMAGE = 14, SABRE_LAST_DAMAGE = 20, SABRE_REACH = 3.4, SABRE_ARC = 120;
    public static final int SABRE_TICKS = 7, SABRE_LAST_TICKS = 10;
    public static final double BACK_DAMAGE = 26, BACK_REACH = 4, BACK_ARC = 180, BACK_SPEED = 1.05, BACK_UP = 0.38;
    public static final int BACK_RECHARGE = 80;

    // Brute Force, a club: two blows, and patience pays.
    public static final double CLUB_DAMAGE = 36, CLUB_DOWN_DAMAGE = 54, CLUB_REACH = 3.6, CLUB_ARC = 130, CLUB_DOWN_ARC = 80;
    public static final int CLUB_TICKS = 18, CLUB_LANDS = 6, CLUB_DOWN_TICKS = 27, CLUB_DOWN_LANDS = 8;
    public static final double BRUTE_LEAST = 40, BRUTE_MOST = 100, BRUTE_REACH = 4.2, BRUTE_ARC = 120, BRUTE_SLOW = -0.35;
    /** Until it is at its fullest, and how long one can keep it there. */
    public static final int BRUTE_FULL = 30, BRUTE_HOLD = 60, BRUTE_RECHARGE = 120;

    // Cron Job, a scythe: wide sweeps, and what it did once it does again on time.
    public static final double SCYTHE_DAMAGE = 28, SCYTHE_ROUND_DAMAGE = 38, SCYTHE_REACH = 4.6, SCYTHE_ARC = 170;
    public static final int SCYTHE_TICKS = 12, SCYTHE_ROUND_TICKS = 17;
    public static final double CRON_DAMAGE = 30, CRON_RADIUS = 5;
    /** After the first, so many more, one every so many ticks. */
    public static final int CRON_RUNS = 4, CRON_EVERY = 30, CRON_RECHARGE = 280;

    // Ping, a rapier: quick and thin, and there and back before anyone has answered.
    public static final double RAPIER_DAMAGE = 13, RAPIER_LONG_DAMAGE = 22, RAPIER_REACH = 4.5, RAPIER_LONG_REACH = 5.2, RAPIER_WIDTH = 1;
    public static final int RAPIER_TICKS = 6, RAPIER_LONG_TICKS = 9;
    public static final double PING_DAMAGE = 40, PING_REACH = 14, PING_WIDTH = 1.4, PING_SPEED = 1.6;
    public static final int PING_TICKS = 12, PING_RECHARGE = 100, PING_MISSED = 20;

    // Force Quit, an axe for both hands: three slow blows, and an end for whoever is nearly done.
    public static final double AXE_DAMAGE = 46, AXE_DOWN_DAMAGE = 70, AXE_REACH = 4, AXE_ARC = 140, AXE_DOWN_ARC = 80;
    public static final int AXE_TICKS = 17, AXE_LANDS = 6, AXE_DOWN_TICKS = 26, AXE_DOWN_LANDS = 8;
    /** Whoever has this part of their health or less takes it so many times over. */
    public static final double QUIT_DAMAGE = 80, QUIT_BELOW = 0.35, QUIT_TIMES = 3, QUIT_REACH = 4.5, QUIT_ARC = 70;
    public static final int QUIT_LANDS = 8, QUIT_RECHARGE = 200, QUIT_AGAIN = 30;

    // Daisy Chain, a sword of links on a chain: far and narrow, and from one to the next.
    public static final double LINK_DAMAGE = 36, LINK_LAST_DAMAGE = 52, LINK_REACH = 6.5, LINK_ARC = 70, LINK_LAST_ARC = 100;
    public static final int LINK_TICKS = 13, LINK_LAST_TICKS = 20;
    public static final double LASH_DAMAGE = 50, LASH_REACH = 12, LASH_WIDTH = 1.2, LASH_JUMP = 6;
    /** How many more after the first, one every so many ticks. */
    public static final int LASH_LINKS = 5, LASH_EVERY = 2, LASH_RECHARGE = 160, LASH_MISSED = 30;
}
