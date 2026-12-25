package com.killclaude.items.tool;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The Hookshot's numbers and how it moves the player. The player's own client runs {@link #reel}
 * every tick (movement is client-driven, like the double jump); game tests run it on the server.
 */
public final class HookMotion {
    private HookMotion() {}

    public static final double RANGE = 24;
    /** Blocks per tick. */
    public static final double FLY_SPEED = 3.0;
    public static final double REEL_SPEED = 1.1;
    public static final double PULL_SPEED = 0.9;
    /** The player stops with their chest this far from the grip and hangs there. */
    public static final double HANG_DISTANCE = 1.2;
    /** Longest time on one grip. Under the 80 ticks after which a dedicated server kicks for flying. */
    public static final int MAX_ATTACHED_TICKS = 70;
    /** Momentum kept when letting go. */
    public static final double RELEASE_KEEP = 0.6;
    public static final int COOLDOWN_TICKS = 6;
    public static final double HOOK_DAMAGE = 2;
    /** Physics bodies up to this mass come to the player; heavier ones pull the player over (COMBAT §2.7a). */
    public static final double LIGHT_MASS = 3.0;

    public static Vec3 chest(Player player) {
        return player.position().add(0, player.getBbHeight() * 0.75, 0);
    }

    /** Sets this tick's velocity toward the grip, or holds still under it. */
    public static void reel(Player player, Vec3 grip) {
        Vec3 to = grip.subtract(chest(player));
        double distance = to.length();
        double left = distance - HANG_DISTANCE;
        player.setDeltaMovement(left <= 0.02 || distance < 1.0e-4 ? Vec3.ZERO : to.scale(Math.min(REEL_SPEED, left) / distance));
        player.resetFallDistance();
    }
}
