package com.killclaude.combat.gun;

/** Numbers for our own guns and modifiers. Mirrored in docs/m1b/arsenal.md §2a and §2b; change both together. */
public final class OwnTuning {
    private OwnTuning() {}

    // --- Token Stream ---------------------------------------------------------------------------------

    public static final double TOKEN_STREAM_DAMAGE = 3.5;
    /** Degrees. Wide on purpose: it is a close-range gun, whatever the size of the map. */
    public static final double TOKEN_STREAM_SPREAD = 4.0;
    public static final int TOKEN_STREAM_FIRE_DELAY = 2;
    public static final int TOKEN_STREAM_MAGAZINE = 30;
    public static final int TOKEN_STREAM_RELOAD_TICKS = 30;
    public static final int TOKEN_STREAM_SLOTS = 6;
    public static final double TOKEN_STREAM_KNOCKBACK = 0.08;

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
}
