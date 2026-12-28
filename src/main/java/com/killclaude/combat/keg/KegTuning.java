package com.killclaude.combat.keg;

/** Numbers of the powder keg. A first guess, for james to play. */
public final class KegTuning {
    private KegTuning() {}

    /** From the hit to the burst, in ticks. Long enough to get out of the ring. */
    public static final int FUSE = 20;
    /** A keg that another one sets off goes a little later, so that a row of them runs along. */
    public static final int CHAIN_FUSE = 7;
    public static final double RADIUS = 4;
    /** To enemies in the middle; at the edge it is {@link #EDGE} of that. */
    public static final double DAMAGE = 34;
    public static final double EDGE = 0.55;
    public static final double PLAYER_DAMAGE = 3;
    /** To loose bodies, mass times blocks a second ({@link com.killclaude.physics.Push}). */
    public static final double PUSH = 6;
    /** How hard a blade knocks one away, along and up. It flies about eight blocks. */
    public static final double BAT = 1.25, BAT_UP = 0.36;
    /** To an enemy that draws them ({@link KegTarget#drawsKegs}): how far a blow and a shot can send one, and how many degrees off still count. */
    public static final double DRAW_BLOW = 13, DRAW_SHOT = 8, DRAW_ANGLE = 40;
    /** To a wall it is meant to open ({@link KegEntity#meantFor}), whatever it was hit with. */
    public static final double DRAW_WALL = 17;
    /** What a shot does to it. */
    public static final double NUDGE = 0.12;
}
