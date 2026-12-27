package com.killclaude.combat;

import com.killclaude.items.Passive;
import com.killclaude.items.tool.HookMotion;
import net.minecraft.world.phys.Vec3;

/**
 * How speed carries between jumps (COMBAT_AND_ITEMS §2.5). The double jump turns all your speed to
 * where the keys point and adds a little. Keeping it through a landing, and pushing harder, is the Tail Call
 * item: {@code tailCalls} is how many of them the player carries. Only flat speed is handled
 * here: heights are what they always were. The player's own client runs this, like all movement.
 * Speeds are blocks a tick.
 */
public final class Momentum {
    private Momentum() {}

    /** What a double jump adds, and the speed past which it adds nothing. Faster (off a rope) is kept, never raised. */
    public static final double PUSH = 0.12;
    public static final double CAP = 0.5;
    /** The same with one Tail Call. Further copies raise the cap towards its limit by the item's Stacking, so 17 blocks stay out of reach (ROOMS §2d). */
    public static final double TAIL_PUSH = 0.22;
    public static final double TAIL_CAP = 0.65;
    public static final double TAIL_CAP_LIMIT = 0.7;
    /** Speed that survives a double jump straight back the way you came. Any turn up to a right angle keeps it all. */
    public static final double REVERSE_KEEP = 0.5;

    /** For this long after a double jump or a kept landing, holding a direction holds the speed up: vanilla's 0.91 a tick times GLIDE. */
    public static final int CARRY_TICKS = 20;
    public static final double GLIDE = 1.04;
    /** How far the keys can bend the flight each tick without losing speed. */
    public static final double STEER_DEGREES = 5;
    /** Keys pointing further back than this (as a cosine) brake, like off a Hookshot rope. */
    private static final double BRAKE_COS = -0.3;

    /** With a Tail Call: jump again within this many ticks of landing and the landing speed is kept, up to HOP_KEEP. */
    public static final int HOP_WINDOW = 3;
    public static final double HOP_KEEP = 0.9;
    /** Slower landings are ordinary ones. Plain sprint jumps land at about 0.27, so they are as they were. */
    public static final double HOP_MIN = 0.36;
    /** What walking off the ground adds in the tick of a jump. */
    public static final double GROUND_STEP = 0.13;

    /** A press this many ticks before touching down is meant for the ground: it waits, and the double jump is not spent. */
    public static final int BUFFER_TICKS = 2;
    /** The same with no double jump left to spend. */
    public static final int BUFFER_TICKS_SPENT = 4;

    /** This soon after bobbing out of the water, a press still means the water's surface. */
    public static final int SURFACE_TICKS = 3;
    /** The least flat speed a jump out of the water leaves with: what a sprint jump adds. Swimming is too slow to reach a bank. */
    public static final double SURFACE_SPEED = 0.2;

    /**
     * Whether a fresh press is a jump off the water's surface, which is like one off the ground: the double jump stays for the air.
     *
     * @param sinceWater 0 in the water, else ticks since
     * @param deep       water half a block over the eyes. Treading water, the head goes under now and then
     * @param sinceHop   ticks since the last jump off the surface
     */
    public static boolean offWater(int sinceWater, boolean deep, double rising, int sinceHop) {
        if (sinceWater == 0) return !deep;
        // Thrown up out of it by the jump itself, or by anything else, is being in the air.
        return sinceWater <= SURFACE_TICKS && sinceHop > 10 && rising < 0.3;
    }

    /** How fast up from this deep: water takes a fifth of it every tick until the feet are out. */
    public static double offWaterUp(double depth) {
        return 0.42 + 0.1 * Math.min(depth, 1.8);
    }

    /** From 0 with one Tail Call towards 1 with many. */
    private static double tail(int tailCalls) {
        return (Passive.TAIL_CALL.strength(tailCalls) - 1) / (Passive.TAIL_CALL.stacking.limit() - 1);
    }

    public static double cap(int tailCalls) {
        return tailCalls <= 0 ? CAP : TAIL_CAP + (TAIL_CAP_LIMIT - TAIL_CAP) * tail(tailCalls);
    }

    /** The flat velocity after a double jump. */
    public static Vec3 airJump(Vec3 motion, Vec3 wish, int tailCalls) {
        Vec3 flat = flat(motion);
        double push = wish.length();
        if (push < 1.0e-3) return flat;
        double kept = turned(flat, wish);
        double speed = kept + Math.max(0, Math.min(tailCalls > 0 ? TAIL_PUSH : PUSH, cap(tailCalls) - kept)) * Math.min(1, push);
        return wish.scale(speed / push);
    }

    /** The speed left after turning all the way to {@code wish}. */
    private static double turned(Vec3 flat, Vec3 wish) {
        double speed = flat.length();
        if (speed < 1.0e-4) return 0;
        double cos = flat.dot(wish) / (speed * wish.length());
        return cos >= 0 ? speed : speed * (1 + cos * (1 - REVERSE_KEEP));
    }

    /**
     * One tick in the air while speed is being carried.
     *
     * @param top   the speed past which it no longer holds
     * @param glide what each tick multiplies it by, against vanilla's drag
     */
    public static Vec3 carry(Vec3 motion, Vec3 wish, double top, double glide) {
        Vec3 flat = flat(motion);
        double speed = flat.length(), push = wish.length();
        if (speed < 1.0e-3 || push < 1.0e-3) return flat;
        double cos = flat.dot(wish) / (speed * push);
        if (cos < BRAKE_COS) return flat.scale(HookMotion.BRAKE);
        double angle = Math.atan2(flat.x * wish.z - flat.z * wish.x, flat.dot(wish));
        double most = Math.toRadians(STEER_DEGREES), turn = Math.max(-most, Math.min(most, angle));
        double sin = Math.sin(turn), c = Math.cos(turn);
        double scale = cos > 0 && speed * glide <= top ? glide : 1;
        return new Vec3((flat.x * c - flat.z * sin) * scale, 0, (flat.x * sin + flat.z * c) * scale);
    }

    /** The speed a jump from the ground keeps, or 0 when it is an ordinary jump. */
    public static double hop(double landingSpeed, int ticksSinceLanding, Vec3 leaving, Vec3 wish, int tailCalls) {
        if (tailCalls <= 0 || ticksSinceLanding > HOP_WINDOW || landingSpeed < HOP_MIN) return 0;
        if (!along(leaving, wish)) return 0;
        return Math.min(landingSpeed, HOP_KEEP);
    }

    /** The speed a jump right after a Slam shoots you off with: height turned into speed. */
    public static double slamDash(double height, int ticksSinceLanding, Vec3 leaving, Vec3 wish) {
        if (ticksSinceLanding > Move.Tuning.SLAM_DASH_WINDOW || !along(leaving, wish)) return 0;
        return Math.min(Move.Tuning.SLAM_DASH_MAX, Move.Tuning.SLAM_DASH_BASE + height * Move.Tuning.SLAM_DASH_PER_BLOCK);
    }

    private static boolean along(Vec3 leaving, Vec3 wish) {
        return wish.length() >= 1.0e-3 && flat(leaving).dot(wish) >= 0;
    }

    public static Vec3 flat(Vec3 v) {
        return new Vec3(v.x, 0, v.z);
    }
}
