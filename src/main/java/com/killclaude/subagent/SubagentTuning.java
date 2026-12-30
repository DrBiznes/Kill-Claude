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

    // --- Scout: a burst at the crosshair
    public static final double SCOUT_RANGE = 24;
    /** The wait, and a burst of three seconds. */
    public static final int SCOUT_WAIT = 600, SCOUT_SHOTS = 20, SCOUT_GAP = 3;
    /** 60 in all. */
    public static final double SCOUT_DAMAGE = 3;
    /** Twenty quick shots roll for items about as often as five ordinary hits. */
    public static final double SCOUT_PROC = 0.25;

    // --- Torch: a ring of fire round its owner
    public static final int TORCH_WAIT = 800;
    /** Five blocks wide. Enemies within NEAR are reason enough to light it. */
    public static final double TORCH_RADIUS = 2.5, TORCH_NEAR = 12;
    /** 15 when it lights, then 4 a second for five seconds. */
    public static final double TORCH_HIT = 15, TORCH_BURN = 1, TORCH_PROC = 0.1;
    public static final int TORCH_EVERY = 5, TORCH_TICKS = 100;

    // --- Rocket: four that find their way
    public static final int ROCKET_WAIT = 900, ROCKET_COUNT = 4, ROCKET_GAP = 5, ROCKET_LIFE = 80;
    public static final double ROCKET_RANGE = 24, ROCKET_DAMAGE = 20, ROCKET_SPLASH = 6, ROCKET_BLAST = 2;
    /** Blocks a tick, and how hard it turns each tick (0..1). */
    public static final double ROCKET_SPEED = 0.6, ROCKET_TURN = 0.25;

    // --- Wizard: frost round its owner, then lightning at the crosshair, in turn
    public static final int WIZARD_WAIT = 700;
    public static final double WIZARD_FROST_RADIUS = 8, WIZARD_FROST_DAMAGE = 10, WIZARD_SLOW = 0.5;
    public static final int WIZARD_SLOW_TICKS = 100;
    /** Lightning: to the first, to each of up to five more, and how far it jumps. */
    public static final double WIZARD_RANGE = 24, WIZARD_DAMAGE = 25, WIZARD_NEXT = 15, WIZARD_JUMP_RANGE = 6;
    public static final int WIZARD_JUMPS = 6;

    // --- Medic: the whole party
    public static final int MEDIC_WAIT = 1200;
    /** Three hearts. */
    public static final double MEDIC_HEALS = 6, MEDIC_RANGE = 16;

    // --- Distract: the wave looks at it
    public static final int DISTRACT_WAIT = 900, DISTRACT_TICKS = 80, DISTRACT_BOSS_TICKS = 20;
    public static final double DISTRACT_RANGE = 16;

    // --- Fetch: the room, and bullets on top
    public static final int FETCH_WAIT = 1000, FETCH_BULLETS = 12;
    public static final double FETCH_RANGE = 24;
    /** After this long out there it turns back with what it has. */
    public static final int FETCH_TICKS = 100;

    // --- Carry: throws what lies loose, or itself
    public static final int CARRY_WAIT = 400;
    /** How far from its owner a loose thing may be that they don't look at. */
    public static final double CARRY_RANGE = 12;
    public static final double CARRY_SELF_RANGE = 16, CARRY_SELF_DAMAGE = 20;
    public static final int CARRY_SELF_TICKS = 30;

    // --- Search: what is left to take
    public static final int SEARCH_WAIT = 1200, SEARCH_FINDS = 3;
    /** How long it looks round, and how high above its owner. */
    public static final int SEARCH_TICKS = 20;
    public static final double SEARCH_UP = 5;
}
