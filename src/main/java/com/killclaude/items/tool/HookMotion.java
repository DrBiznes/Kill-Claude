package com.killclaude.items.tool;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The Hookshot's numbers and how it moves the player. Speed builds up along the rope, what you were
 * already doing sideways bends the path, and all of it is yours to keep when you let go. The player's
 * own client runs this every tick (movement is client-driven, like the double jump); game tests run
 * it on the server.
 */
public final class HookMotion {
    private HookMotion() {}

    public static final double RANGE = 24;
    /** Blocks per tick. */
    public static final double FLY_SPEED = 5.0;
    /** The rope starts at this speed, gains this much a tick, and tops out here. */
    public static final double REEL_START = 0.6;
    public static final double REEL_ACCEL = 0.22;
    public static final double REEL_MAX = 1.45;
    /** Sideways speed: how much stays each tick, what the movement keys add, and the most there can be. */
    public static final double SWAY_KEEP = 0.9;
    public static final double SWAY_STEER = 0.07;
    public static final double SWAY_MAX = 0.6;
    /** The last blocks before the grip, where the sway fades so you always arrive. */
    public static final double SWAY_FADE = 4;
    public static final double PULL_SPEED = 0.9;
    /** The player stops with their chest this far from a grip that is no anchor and hangs there. */
    public static final double HANG_DISTANCE = 1.2;
    /** Under an anchor: the chest this far below the grip and this far short of it, so letting go carries you past beneath the block. */
    public static final double HANG_BELOW = 1.15;
    public static final double HANG_SHORT = 0.35;
    /** Coming from higher above an anchor than this, the player stops over it instead. */
    public static final double HANG_ABOVE = 1.5;
    /** Flying past an anchor: how far to its side the block is out of the way, and from how far ahead to stay below it. */
    public static final double PASS_WIDTH = 1.5;
    public static final double PASS_AHEAD = 5;
    /** Longest time on one grip. Under the 80 ticks after which a dedicated server kicks for flying. */
    public static final int MAX_ATTACHED_TICKS = 70;
    /** For this long after arriving, letting go still throws you with the speed you came in at. */
    public static final int LATE_RELEASE_TICKS = 6;
    public static final double RELEASE_LIFT = 0.1;
    public static final double RELEASE_MAX_SIDE = 1.35;
    public static final double RELEASE_MAX_UP = 0.95;
    /** Jumping off adds this much height, and at least gives this much. */
    public static final double JUMP_LIFT = 0.3;
    public static final double JUMP_MIN_UP = 0.6;
    public static final double JUMP_PUSH = 0.25;
    /** After letting go, holding the way you fly keeps more of the speed: vanilla's 0.91 a tick times this. */
    public static final double GLIDE = 1.05;
    public static final int GLIDE_TICKS = 24;
    /** Holding against it sheds speed instead, so a fast swing can still end on a small ledge. */
    public static final double BRAKE = 0.8;
    /** After a shot that caught nothing. A shot that held can be followed at once. */
    public static final int MISS_COOLDOWN_TICKS = 5;
    public static final double HOOK_DAMAGE = 2;
    /** Physics bodies up to this mass come to the player; heavier ones pull the player over (COMBAT §2.7a). */
    public static final double LIGHT_MASS = 3.0;

    public static Vec3 chest(Player player) {
        return player.position().add(0, player.getBbHeight() * 0.75, 0);
    }

    /** Where the movement keys point, flat, at most 1 long. Same rotation vanilla applies: left is x, forward is z. */
    public static Vec3 wish(float yaw, double left, double forward) {
        double length = Math.max(1, Math.sqrt(left * left + forward * forward));
        double sin = Mth.sin(yaw * Mth.DEG_TO_RAD), cos = Mth.cos(yaw * Mth.DEG_TO_RAD);
        return new Vec3((left * cos - forward * sin) / length, 0, (forward * cos + left * sin) / length);
    }

    /** Where the player's chest ends up. */
    public static Vec3 hang(Vec3 chest, Vec3 grip, boolean anchor) {
        Vec3 to = grip.subtract(chest);
        if (anchor && to.y > -HANG_ABOVE) {
            Vec3 flat = new Vec3(to.x, 0, to.z);
            double far = flat.length();
            return grip.add(0, -HANG_BELOW, 0).subtract(far < 1.0e-3 ? Vec3.ZERO : flat.scale(Math.min(HANG_SHORT, far) / far));
        }
        double distance = to.length();
        return distance <= HANG_DISTANCE ? chest : grip.subtract(to.scale(HANG_DISTANCE / distance));
    }

    /** Sets this tick's velocity along the rope toward {@link #hang}, or holds still there. */
    public static void reel(Player player, Vec3 grip, boolean anchor, Vec3 wish) {
        player.resetFallDistance();
        Vec3 to = hang(chest(player), grip, anchor).subtract(chest(player));
        double left = to.length();
        if (left <= 0.05) {
            player.setDeltaMovement(Vec3.ZERO);
            return;
        }
        Vec3 along = to.scale(1 / left);
        // The rope carries your weight: a fall you came in with swings out, gravity adds nothing to it.
        Vec3 now = player.getDeltaMovement().add(0, player.onGround() ? 0 : player.getGravity(), 0);
        double speed = now.dot(along);
        Vec3 sway = now.subtract(along.scale(speed)).scale(SWAY_KEEP).add(wish.subtract(along.scale(wish.dot(along))).scale(SWAY_STEER));
        if (sway.length() > SWAY_MAX) sway = sway.normalize().scale(SWAY_MAX);
        speed = Math.min(REEL_MAX, Math.max(speed, REEL_START) + REEL_ACCEL);
        player.setDeltaMovement(along.scale(Math.min(speed, left)).add(sway.scale(Math.min(1, left / SWAY_FADE))));
    }

    /**
     * Let go of an anchor while still rising toward it, the player would hit the block they just used.
     *
     * @return the highest upward speed that passes below it, or infinity once it is behind or beside them
     */
    public static double under(Player player, Vec3 grip, Vec3 speed) {
        Vec3 from = chest(player).subtract(grip);
        double far = Math.sqrt(from.x * from.x + from.z * from.z);
        boolean leaving = from.x * speed.x + from.z * speed.z > 0;
        if (from.y > 0 || far > PASS_WIDTH && (leaving || far > PASS_AHEAD)) return Double.POSITIVE_INFINITY;
        return Math.max(-0.4, -HANG_BELOW - from.y);
    }

    /** The velocity to leave the rope with, having moved at {@code speed}. */
    public static Vec3 release(Vec3 speed, Vec3 wish, boolean jump) {
        // Hanging still: let go and you drop.
        double up = speed.lengthSqr() < 0.01 ? speed.y : speed.y + RELEASE_LIFT;
        double x = speed.x, z = speed.z;
        if (jump) {
            up = Math.max(up + JUMP_LIFT, JUMP_MIN_UP);
            x += wish.x * JUMP_PUSH;
            z += wish.z * JUMP_PUSH;
        }
        double side = Math.sqrt(x * x + z * z), keep = side > RELEASE_MAX_SIDE ? RELEASE_MAX_SIDE / side : 1;
        return new Vec3(x * keep, Math.min(up, RELEASE_MAX_UP), z * keep);
    }
}
