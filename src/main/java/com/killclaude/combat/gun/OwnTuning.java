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

    // --- Signatures: one per gun of the playtest pool ----------------------------------------------------

    /** Token Stream: damage added by each hit in a row, how many count, and the pause that ends the row. */
    public static final double STREAM_PER_HIT = 0.03;
    public static final int STREAM_MAX_HITS = 25;
    public static final int STREAM_GAP_TICKS = 25;

    /** Hot Path: burn damage every BURN_EVERY ticks for BURN_TICKS after the last hit, and the burst when a burning enemy dies. */
    public static final double BURN_DAMAGE = 1.5;
    public static final int BURN_EVERY = 10;
    public static final int BURN_TICKS = 60;
    public static final double FLARE_DAMAGE = 8;
    public static final double FLARE_RADIUS = 4;

    /** Breaking Change: speed given in the air (or by a shot at the floor), on the ground, and the most sideways speed it can build. */
    public static final double KICK_AIR = 0.95;
    public static final double KICK_GROUND = 0.2;
    public static final double KICK_MAX_SPEED = 1.3;

    /** Full Stop: damage and fire rate over the plain Arquebus, the last round's multiplier, and its shockwave. */
    public static final double PUNCTUATION_DAMAGE = 1.4;
    public static final double PUNCTUATION_FIRE_RATE = 1.4;
    public static final double PUNCTUATION_LAST = 3.0;
    public static final double PUNCTUATION_WAVE = 12;
    public static final double PUNCTUATION_RADIUS = 3.5;

    /** Edge Case: damage added per bounce up to the maximum, how far a bounce looks for an enemy, and reload speed. */
    public static final double BANK_PER_BOUNCE = 0.5;
    public static final double BANK_MAX = 1.5;
    public static final double BANK_RANGE = 24;
    public static final double BANK_RELOAD = 1.5;

    /** Long Context: damage and reload speed over the plain Musket, and damage added per enemy already hit, up to the maximum. */
    public static final double LINE_DAMAGE = 2.5;
    public static final double LINE_RELOAD = 1.6;
    public static final double LINE_PER_ENEMY = 0.4;
    public static final double LINE_MAX = 2.0;
}
