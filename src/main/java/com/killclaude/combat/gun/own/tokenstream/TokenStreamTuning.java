package com.killclaude.combat.gun.own.tokenstream;

/** The numbers of Token Stream. What they may add up to is in docs/m1b/gun_rework.md §5. */
public final class TokenStreamTuning {
    private TokenStreamTuning() {}

    public static final double TOKEN_STREAM_DAMAGE = 3.0;
    /** Degrees. Wide on purpose: it is a close-range gun, whatever the size of the map. */
    public static final double TOKEN_STREAM_SPREAD = 4.0;
    public static final int TOKEN_STREAM_FIRE_DELAY = 2;
    public static final int TOKEN_STREAM_MAGAZINE = 30;
    public static final int TOKEN_STREAM_RELOAD_TICKS = 30;
    public static final int TOKEN_STREAM_SLOTS = 6;
    public static final double TOKEN_STREAM_KNOCKBACK = 0.08;

    /** Token Stream: damage added by each hit in a row, how many count, and the pause that ends the row. */
    public static final double STREAM_PER_HIT = 0.03;
    public static final int STREAM_MAX_HITS = 25;
    public static final int STREAM_GAP_TICKS = 25;
}
