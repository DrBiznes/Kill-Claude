package com.killclaude.subagent;

/** Numbers for the Subagents. All of them are first guesses. Mirrored in docs/SUBAGENTS.md §2; change both together. */
public final class SubagentTuning {
    private SubagentTuning() {}

    /** Nothing hurts it. This is only what a mob has to have. */
    public static final float HEALTH = 20;
    /** Anywhere but in a run's fights, enemies this near and after somebody count as one ({@link Fights}). */
    public static final double FIGHT_RANGE = 16;

    // --- Walking, at the ranch
    public static final double SPEED = 0.40;
    public static final double FOLLOW_FROM = 4, FOLLOW_TO = 2.4;
    /** It pops back to its owner from this far, walking or flying, or when it has been stuck for a while. */
    public static final double POP_RANGE = 16;
    public static final int STUCK_TICKS = 50;
    /** Off the ground for longer than a plain jump takes, its owner has it on the shoulder. */
    public static final int CLIMB_TICKS = 14, HOP_OFF_TICKS = 12;

    // --- Flying: where it keeps itself wherever there can be a fight
    /** To the side of where its owner looks, in degrees, blocks out from their eyes and blocks above them. */
    public static final float FLY_ANGLE = 42;
    public static final double FLY_OUT = 3.6, FLY_UP = 0.7;
    /** The same while a wall is between it and what its owner looks at: close by, so that the line is theirs. */
    public static final float TIGHT_ANGLE = 16;
    public static final double TIGHT_OUT = 1.5, TIGHT_UP = 0.3;
    /** How much of the way it flies each tick, and how far at most. */
    public static final double FLY_EASE = 0.22, FLY_FASTEST = 1.3;
    /** How long it takes to its owner's side, for what happens round them. That is the wind-up. */
    public static final int DART_TICKS = 8;
}
