package com.killclaude.combat.reply;

/** Reply All's numbers. Distances in blocks, times in ticks. */
public final class ReplyTuning {
    private ReplyTuning() {}

    // LMB: a wide swing, again and again while held. By itself a little under the Blade.
    public static final double DAMAGE = 18;
    public static final double RANGE = 3.8;
    public static final double ARC = 150;
    public static final int INTERVAL = 10;
    public static final double KNOCKBACK = 0.45;

    // RMB: once all the way round.
    public static final double ROUND_DAMAGE = 24;
    public static final double ROUND_RANGE = 4.4;
    public static final int ROUND_RECOVERY = 24;

    /** A shot this much farther out than the swing reaches is still caught. */
    public static final double CATCH_FARTHER = 0.8;
    /** Closer than this it is caught from any side. */
    public static final double CATCH_CLOSE = 1.1;
    /** How long a swing catches shots. Less than the interval, so timing still counts. */
    public static final int CATCH_TICKS = 5;
    /** So many shots a swing sends back. The rest it only knocks out of the air. */
    public static final int REPLIES = 5;
    public static final int ROUND_REPLIES = 10;

    /** To whoever fired it. */
    public static final double REPLY_DAMAGE = 14;
    /** To everyone else who gets a copy. */
    public static final double COPY_DAMAGE = 7;
    public static final int COPIES = 4;
    /** How far away someone may be to get one. */
    public static final double REPLY_RANGE = 24;
    public static final double REPLY_SPEED = 1.3;
    public static final int REPLY_TICKS = 40;
}
