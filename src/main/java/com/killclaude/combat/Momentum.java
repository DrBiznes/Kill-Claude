package com.killclaude.combat;

import com.killclaude.items.tool.HookMotion;
import net.minecraft.world.phys.Vec3;

/**
 * How speed carries between jumps (COMBAT_AND_ITEMS §2.5). The double jump turns all your speed to
 * where the keys point and adds some; a jump right after landing keeps it. Only flat speed is handled
 * here: heights are what they always were. The player's own client runs this, like all movement.
 * Speeds are blocks a tick.
 */
public final class Momentum {
    private Momentum() {}

    /** What a double jump adds, and the speed past which it adds nothing. Faster (off a rope) is kept, never raised. */
    public static final double PUSH = 0.22;
    public static final double CAP = 0.65;
    /** Speed that survives a double jump straight back the way you came. Any turn up to a right angle keeps it all. */
    public static final double REVERSE_KEEP = 0.5;

    /** For this long after a double jump or a kept landing, holding a direction holds the speed up: vanilla's 0.91 a tick times GLIDE. */
    public static final int CARRY_TICKS = 20;
    public static final double GLIDE = 1.04;
    /** How far the keys can bend the flight each tick without losing speed. */
    public static final double STEER_DEGREES = 5;
    /** Keys pointing further back than this (as a cosine) brake, like off a Hookshot rope. */
    private static final double BRAKE_COS = -0.3;

    /** Jump again within this many ticks of landing and the landing speed is kept, up to HOP_KEEP. */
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

    /** The flat velocity after a double jump. */
    public static Vec3 airJump(Vec3 motion, Vec3 wish) {
        Vec3 flat = flat(motion);
        double push = wish.length();
        if (push < 1.0e-3) return flat;
        double kept = turned(flat, wish);
        double speed = kept + Math.max(0, Math.min(PUSH, CAP - kept)) * Math.min(1, push);
        return wish.scale(speed / push);
    }

    /** The speed left after turning all the way to {@code wish}. */
    private static double turned(Vec3 flat, Vec3 wish) {
        double speed = flat.length();
        if (speed < 1.0e-4) return 0;
        double cos = flat.dot(wish) / (speed * wish.length());
        return cos >= 0 ? speed : speed * (1 + cos * (1 - REVERSE_KEEP));
    }

    /** One tick in the air while speed is being carried. */
    public static Vec3 carry(Vec3 motion, Vec3 wish) {
        Vec3 flat = flat(motion);
        double speed = flat.length(), push = wish.length();
        if (speed < 1.0e-3 || push < 1.0e-3) return flat;
        double cos = flat.dot(wish) / (speed * push);
        if (cos < BRAKE_COS) return flat.scale(HookMotion.BRAKE);
        double angle = Math.atan2(flat.x * wish.z - flat.z * wish.x, flat.dot(wish));
        double most = Math.toRadians(STEER_DEGREES), turn = Math.max(-most, Math.min(most, angle));
        double sin = Math.sin(turn), c = Math.cos(turn);
        double scale = cos > 0 && speed * GLIDE <= CAP ? GLIDE : 1;
        return new Vec3((flat.x * c - flat.z * sin) * scale, 0, (flat.x * sin + flat.z * c) * scale);
    }

    /** The speed a jump from the ground keeps, or 0 when it is an ordinary jump. */
    public static double hop(double landingSpeed, int ticksSinceLanding, Vec3 leaving, Vec3 wish) {
        if (ticksSinceLanding > HOP_WINDOW || landingSpeed < HOP_MIN) return 0;
        if (wish.length() < 1.0e-3 || flat(leaving).dot(wish) < 0) return 0;
        return Math.min(landingSpeed, HOP_KEEP);
    }

    public static Vec3 flat(Vec3 v) {
        return new Vec3(v.x, 0, v.z);
    }
}
