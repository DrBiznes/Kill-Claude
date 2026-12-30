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
    public static final double SCOUT_RANGE = 24;
    /** The wait, and a burst of three seconds. */
    public static final int SCOUT_WAIT = 600, SCOUT_SHOTS = 20, SCOUT_GAP = 3;
    /** 60 in all. */
    public static final double SCOUT_DAMAGE = 3;
    /** Twenty quick shots roll for items about as often as five ordinary hits. */
    public static final double SCOUT_PROC = 0.25;

    // --- Flying (2.0): where one that is equipment keeps itself
    /** To the side of where its owner looks, in degrees, blocks out from their eyes and blocks above them. */
    public static final float FLY_ANGLE = 42;
    public static final double FLY_OUT = 3.6, FLY_UP = 0.7;
    /** The same while a wall is between it and what its owner looks at: close by, so that the line is theirs. */
    public static final float TIGHT_ANGLE = 16;
    public static final double TIGHT_OUT = 1.5, TIGHT_UP = 0.3;
    /** How much of the way it flies each tick, and how far at most. */
    public static final double FLY_EASE = 0.22, FLY_FASTEST = 1.3;

    // --- Torch
    /** Whom it walks up to, and how far the flame reaches. */
    public static final double TORCH_SEEK = 9, TORCH_RANGE = 4;
    /** To each enemy in the flame, about three times a second: whole numbers read better over an enemy. */
    public static final double TORCH_DAMAGE = 1;
    public static final int TORCH_EVERY = 7;
    public static final double TORCH_PROC = 0.1;
    /** How far to the side still burns, as the cosine of the angle. */
    public static final double TORCH_CONE = 0.7;

    // --- Rocket
    public static final double ROCKET_RANGE = 18, ROCKET_DAMAGE = 12, ROCKET_SPLASH = 5, ROCKET_BLAST = 2.2;
    public static final int ROCKET_EVERY = 80, ROCKET_LIFE = 80;
    /** Blocks a tick, and how hard it turns each tick (0..1). */
    public static final double ROCKET_SPEED = 0.6, ROCKET_TURN = 0.25;

    // --- Wizard
    public static final double WIZARD_RANGE = 14, WIZARD_DAMAGE = 10;
    /** For everybody but the first that a spell hits. */
    public static final double WIZARD_NEXT = 5;
    public static final int WIZARD_EVERY = 120, WIZARD_JUMPS = 3, WIZARD_SLOW_TICKS = 60;
    public static final double WIZARD_FROST_RADIUS = 2.5, WIZARD_JUMP_RANGE = 6, WIZARD_SLOW = 0.45;

    // --- Medic
    /** Half a heart, for whoever is under this share of their health. */
    public static final double MEDIC_HEALS = 1, MEDIC_BELOW = 0.6, MEDIC_RANGE = 16;
    public static final int MEDIC_EVERY = 200;
}
