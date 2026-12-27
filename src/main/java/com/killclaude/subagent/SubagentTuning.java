package com.killclaude.subagent;

/** Numbers for the Subagents. All of them are first guesses. Mirrored in docs/SUBAGENTS.md; change both together. */
public final class SubagentTuning {
    private SubagentTuning() {}

    // --- Health
    public static final float HEALTH = 20;
    /** What any hit takes, whoever deals it. */
    public static final float HIT = 2;
    /** Nothing hurts it for this long after a hit. */
    public static final int SAFE_TICKS = 20;
    /** This long without a fight, and it is back at full health. */
    public static final int REST_TICKS = 60;
    /** Outside a run's fights, enemies this near and after somebody count as one. */
    public static final double FIGHT_RANGE = 16;

    // --- Getting around
    public static final double SPEED = 0.40;
    public static final double FOLLOW_FROM = 4, FOLLOW_TO = 2.4;
    /** It pops back to its owner from this far, or when it has been stuck for a while. */
    public static final double POP_RANGE = 16, DOWN_POP_RANGE = 24;
    public static final int STUCK_TICKS = 50;
    /** Off the ground for longer than a plain jump takes, its owner has it on the shoulder. */
    public static final int CLIMB_TICKS = 14, HOP_OFF_TICKS = 12;

    // --- Fetch
    /** Tokens within 6 blocks of a player come by themselves, so this has to be a good deal more. */
    public static final double FETCH_RANGE = 14;
    public static final int FETCH_EVERY = 60, FETCH_LOAD = 6, FETCH_GIVE_UP = 100;
    /** Out there it goes on to the next thing if that is this near. */
    public static final double FETCH_ROUND = 5;

    // --- Distract
    public static final double DISTRACT_RANGE = 12;
    public static final int DISTRACT_TICKS = 40, DISTRACT_EVERY = 400;

    // --- Scout
    public static final double SCOUT_RANGE = 16;
    public static final int SCOUT_EVERY = 20, SCOUT_SHOTS = 3, SCOUT_GAP = 2;
    /** A burst a second, 5 in all: as much as one wolf, a third of the Spark Wand. */
    public static final double SCOUT_DAMAGE = 5.0 / SCOUT_SHOTS;
    /** Three quick shots roll for items about as often as one ordinary hit. */
    public static final double SCOUT_PROC = 0.35;
}
