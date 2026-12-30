package com.killclaude.physics.turtle;

/** Every number of the turtle that is a matter of taste. Blocks, seconds, blocks per second, degrees. */
public final class TurtleTuning {
    private TurtleTuning() {}

    // ---- Waking

    /** How long the sand takes to run off, and then how long it takes to stand up. */
    static final double POUR = 3, RISE = 2;
    /** Up, before it sets off for the first time. */
    static final double FIRST_REST = 2;
    /** One in so many blocks of the hill is seen to fall. */
    static final int FALLS = 14;

    // ---- Crawling: it heaves itself forward and settles

    /** Slowest and fastest within a heave. The mean of the two is its speed on the way. */
    public static final double SLOW = 2, PEAK = 10;
    /** Seconds for one heave, and the share of it until it is fastest. */
    static final double HEAVE = 1.8, SURGE = 0.4;
    /** How quickly it gets going, and how it slows down for a stop. */
    static final double START = 8, BRAKE = 5;
    /** Seconds at a stop, and how long it still lies there once it is called somewhere else. */
    public static final double REST = 6;
    static final double CALLED = 1;

    // ---- How it holds itself

    /** Between its belly and the sand: lying, on the way, and how much more at the height of a heave. */
    static final double LIES = 0.2, CRAWLS = 0.5, HOPS = 0.15;
    /** Nose up as it surges, and over to one side, then the other. */
    static final double PITCH = 1.3, ROLL = 1.1;
    /** Of the flippers: how far they lie back, how far the front and the hind ones swing to either side of that, and how high they are lifted on their way forward. */
    static final double BACK = 18, SWEEP = 20, SWEEP_HIND = 12, LIFT = 0.15;

    // ---- People

    /** Whoever is right in front of its head is thrown aside this hard, and up. It looks this many seconds ahead. */
    static final double ASIDE = 0.9, ASIDE_UP = 0.5, LOOKS = 0.3;
    /** Where that is, from the middle of its belly: this far to either side (its head is 2.5), from its neck on, and its nose. */
    static final double HEAD = 3.5, NECK = 12.5, NOSE = 19;
    /** Nobody within this far for so many seconds, and it is given up: whoever made it puts the hill back. */
    static final double ALONE = 130, ALONE_FOR = 5;
}
