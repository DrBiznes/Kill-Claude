package com.killclaude.physics;

/** Every number of the physics gameplay (COMBAT §2.7a), in one place for playtest tuning. Speeds are blocks per second. */
public final class PhysicsTuning {
    private PhysicsTuning() {}

    // ---- Tool Use: grab -------------------------------------------------------------------------
    public static final double GRAB_RANGE = 8.0;
    /** Somebody who can be taken hold of ({@link GrabTarget}) counts this far beside the line of sight. */
    public static final float GRAB_SLACK = 0.35f;
    /** How far in front of the eyes a held body floats. */
    public static final double HOLD_DISTANCE = 2.5;
    /** One holder carries up to this mass freely; each extra holder adds as much. */
    public static final double LIFT_MASS = 1.0;
    /** One holder drags up to this mass along the floor; each extra holder adds as much. Heavier does not move. */
    public static final double DRAG_MASS = 3.0;
    /** Spring: the held body heads for its hold point at this many blocks per second per block of distance. */
    public static final double HOLD_GAIN = 10.0;
    public static final double HOLD_MAX_SPEED = 14.0;
    /** Share of the speed error corrected per physics substep while carrying, and while dragging. */
    public static final double HOLD_PULL = 0.6, DRAG_PULL = 0.25;
    public static final double HOLD_CALM = 0.25;
    /** A carried body goes over a step this high by itself, and this far above it, in blocks. */
    public static final double HOLD_STEP = 1.25, HOLD_CLEAR = 0.06;
    /** The grip breaks when the body is this far from its hold point (something is in the way) or from the holder. */
    public static final double GRIP_BREAK = 5.0, GRIP_BREAK_HOLDER = 11.0;

    // ---- Tool Use: catching what is thrown to be caught (GrabController.offer) -------------------
    /** From the eyes to the body's middle. At the edge of the cone that is still less than {@link #GRIP_BREAK} from the hold point. */
    public static final double CATCH_RANGE = 5.0;
    /** Cosine of how far beside the look it may be (55 degrees), and how near it is taken whichever way they look. */
    public static final double CATCH_CONE = 0.57, CATCH_CLOSE = 1.6;

    // ---- Tool Use: launch and shove -------------------------------------------------------------
    /** Speed given to a body of mass 1 or less; heavier ones get proportionally less. */
    public static final double LAUNCH_SPEED = 22.0;
    public static final int LAUNCH_COOLDOWN_TICKS = 12;
    /** A throw is aimed at what the look ends on, up to this far off. */
    public static final double LAUNCH_AIM_RANGE = 48.0;
    /** A throw is aimed above its target by what it falls on the way: all of it up to the first distance, none from the second on. */
    public static final double LAUNCH_LOB_FULL = 14.0, LAUNCH_LOB_NONE = 24.0;
    public static final double SHOVE_RANGE = 4.0;
    /** Cosine of the shove cone's half angle (about 40 degrees). */
    public static final double SHOVE_CONE = 0.76;
    public static final double SHOVE_SPEED = 9.0;
    public static final int SHOVE_COOLDOWN_TICKS = 12;
    /** Knockback on a light enemy: along the look direction, and up. */
    public static final double SHOVE_ENEMY_PUSH = 0.9, SHOVE_ENEMY_LIFT = 0.35;
    /** Enemies with more max health than this are too heavy to shove. */
    public static final double SHOVE_ENEMY_MAX_HEALTH = 40.0;

    // ---- Physics damage -------------------------------------------------------------------------
    /** A body must close on an entity faster than this to hurt it. */
    public static final double DAMAGE_MIN_SPEED = 6.0;
    /** The most of a target's own speed that is taken off a body's: faster than this it was pushed, not running. */
    public static final double DAMAGE_TARGET_SPEED = 6.0;
    /** Damage = mass x (speed - min) x this. */
    public static final double DAMAGE_PER_MASS_SPEED = 1.0;
    /** The same two for a barrel on a roll. */
    public static final double ROLL_MIN_SPEED = 3.0, ROLL_PER_MASS_SPEED = 6.0;
    public static final double DAMAGE_CAP_PLAYER = 6.0, DAMAGE_CAP_ENEMY = 20.0;
    /** The same body cannot hurt the same entity again for this long. */
    public static final int DAMAGE_REHIT_TICKS = 12;
    /** A launch or shove is credited to its player for this long. */
    public static final int CREDIT_TICKS = 60;
    /** The player who launched a body is safe from it for this long, so a throw never hits its thrower on the way out. */
    public static final int LAUNCHER_SAFE_TICKS = 10;
    public static final double DAMAGE_KNOCKBACK = 0.5;
    /** A rolling barrel throws whoever it hits: this much along its way, more for each block a second it has, up to the most, and this much up. Blocks a tick. */
    public static final double ROLL_KNOCKBACK = 0.6, ROLL_KNOCKBACK_PER_SPEED = 0.08, ROLL_KNOCKBACK_MOST = 1.4, ROLL_KNOCKUP = 0.42;

    // ---- Being hit (Push) -----------------------------------------------------------------------
    /** Hits never drive a body faster than this along their own direction. */
    public static final double HIT_MAX_SPEED = 12.0;

    // ---- Walking into things (PlayerPush) -------------------------------------------------------
    /** The most a walking player brings a body to. */
    public static final double PUSH_MAX_SPEED = 4.5;
    /** Up to this mass a body goes at full pace. A heavier one goes slower by as much as it is heavier; over the most it ignores a walking player. */
    public static final double PUSH_EASY_MASS = 1.0, PUSH_MAX_MASS = 3.0;
    /** How far in front of a player a body may be to be taken by its side, in blocks. */
    public static final double PUSH_REACH = 0.4;
    /** Seconds a client may be behind: a body in hand is kept over a gap of twice this times its speed. */
    public static final double PUSH_LAG = 0.15;
    /** Walking at a side less squarely than this (the cosine: 0.35 is 70 degrees off) is walking past it. */
    public static final double PUSH_SQUARE = 0.35;
    /** The server sees a client's walk in bursts: what they have in hand stays theirs through this many game ticks without a step. */
    public static final int PUSH_KEPT_TICKS = 6;
    /** For so long after a plate caught a crate, walking into it does not move it ({@link PlateCatch}). */
    public static final int CATCH_TICKS = 20;
    /** Game ticks of pushing before the pose shows, and without before it goes. */
    public static final int PUSH_POSE_IN_TICKS = 2, PUSH_POSE_OUT_TICKS = 4;
}
