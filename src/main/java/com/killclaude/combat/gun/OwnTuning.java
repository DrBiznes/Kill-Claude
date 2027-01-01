package com.killclaude.combat.gun;

/** Numbers for the modifiers of ours that go on Iron's Arms' frames. A gun of our own has its numbers in its folder ({@code combat/gun/own}). */
public final class OwnTuning {
    private OwnTuning() {}

    // --- Modifiers ------------------------------------------------------------------------------------

    /** High Temperature: each trigger pull multiplies its damage by a random number in this range. */
    public static final double TEMPERATURE_MIN = 0.5;
    public static final double TEMPERATURE_MAX = 2.0;

    /** First Token: damage multiplier of the first shot of a full magazine. */
    public static final double FIRST_TOKEN_MULTIPLIER = 2.0;
    /** Stop Sequence: damage multiplier of the last shot in the magazine. */
    public static final double STOP_SEQUENCE_MULTIPLIER = 3.0;

    /** Far Lookup: no bonus up to this many blocks from the shooter... */
    public static final double FAR_LOOKUP_START = 12.0;
    /** ...then this much per block (0.025 = +2.5%)... */
    public static final double FAR_LOOKUP_PER_BLOCK = 0.025;
    /** ...up to this much in total (1.0 = double damage, reached at 52 blocks). */
    public static final double FAR_LOOKUP_MAX = 1.0;

    /** Cache Hit: rounds a kill puts back in the magazine. */
    public static final int CACHE_HIT_ROUNDS = 3;

    /** Hot Path: burn damage every BURN_EVERY ticks for BURN_TICKS after the last hit, and the burst when a burning enemy dies. */
    public static final double BURN_DAMAGE = 1.5;
    public static final int BURN_EVERY = 10;
    public static final int BURN_TICKS = 60;
    public static final double FLARE_DAMAGE = 8;
    public static final double FLARE_RADIUS = 4;
}
