package com.killclaude.world.plane;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * How a paper plane flies, as sums alone. It has no engine: diving makes it faster, climbing slower, and too slow it stops
 * carrying and drops until its nose goes down again. So every flight ends lower than it began.
 */
public final class PlaneFlight {
    private PlaneFlight() {}

    /** Blocks a tick: off the deck, the least it ever does, and the most. */
    public static final double LAUNCH = 0.8, SLOWEST = 0.25, FASTEST = 1.4;
    /** Below this it carries less and less. */
    static final double STALL = 0.55;
    /** What a tick of pointing straight down adds, what the air takes for each block a tick, and what it sinks while it carries. */
    static final double PULL = 0.035, DRAG = 0.004, SINK = 0.04;
    /** Degrees a tick it turns and tips, and how far its nose goes up and down. */
    static final float TURN = 4.5f, TIP = 3, UP = -35, DOWN = 55;
    /** For this many ticks the throw off the deck still lifts it. */
    public static final int KICK = 10;

    /** Where it points and how fast it is after a tick, and how far that tick takes it. */
    public record Step(float yaw, float pitch, double speed, Vec3 move) {}

    /**
     * @param wantYaw   where the rider looks
     * @param wantPitch the same, down being more
     * @param age       ticks since it left the deck
     */
    public static Step step(float yaw, float pitch, double speed, float wantYaw, float wantPitch, int age) {
        float y = yaw + Mth.clamp(Mth.wrapDegrees(wantYaw - yaw), -TURN, TURN);
        float p = pitch + Mth.clamp(Mth.clamp(wantPitch, UP, DOWN) - pitch, -TIP, TIP);
        double v = Mth.clamp(speed + Math.sin(Math.toRadians(p)) * PULL - DRAG * speed, SLOWEST, FASTEST);
        double carries = Mth.clamp((v - SLOWEST) / (STALL - SLOWEST), 0, 1);
        Vec3 way = Vec3.directionFromRotation(p, y);
        // It climbs only as far as it still carries.
        double rise = way.y > 0 ? way.y * carries : way.y;
        double sink = SINK * (1 + (1 - carries) * 5), kick = Math.max(0, KICK - age) * 0.02;
        return new Step(y, p, v, new Vec3(way.x * v, rise * v - sink + kick, way.z * v));
    }
}
