package com.killclaude.combat.summon;

/** Numbers for the summoner line (COMBAT §2.3b). Mirrored in docs/m1b/arsenal.md §4b; change both together. */
public final class SummonTuning {
    private SummonTuning() {}

    /** Companions per player, across every summon item. */
    public static final int CAP = 2;

    // --- Wolf (Wolf Whistle)
    public static final int WHISTLE_COOLDOWN = 100;
    public static final float WOLF_HEALTH = 20f;
    public static final double WOLF_SPEED = 0.33;
    public static final double WOLF_CHASE_SPEED = 1.4;
    /** Bite reach past both hit boxes. */
    public static final double WOLF_REACH = 0.9;
    public static final double WOLF_BITE_DAMAGE = 4.0;
    /** 4 per 16 ticks = 5 DPS a wolf, 10 for a pair; 13 on a tagged enemy. */
    public static final int WOLF_BITE_INTERVAL = 16;
    /** Only hunts enemies this close to its owner, and drops a target that gets farther. */
    public static final double WOLF_LEASH = 14.0;

    // --- Tagging Whip
    public static final double WHIP_RANGE = 5.0;
    public static final double WHIP_ARC = 40.0;
    public static final double WHIP_DAMAGE = 5.0;
    public static final int WHIP_COOLDOWN = 12;
    /** A whipped enemy stays tagged this long: your companions switch to it and hit it harder. */
    public static final int TAG_TICKS = 100;
    public static final double TAG_COMPANION_BONUS = 0.30;
}
