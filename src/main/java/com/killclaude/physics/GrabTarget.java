package com.killclaude.physics;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * Somebody Tool Use can take hold of, though it is no loose body: an enemy that sits in the ground and has to be pulled out. It is never
 * carried. A grab only tells it, and what happens then is its own business. The crosshair shows it as something in reach.
 */
public interface GrabTarget {
    /** Whether this player's tool finds a grip on it now. Server only. */
    boolean canGrab(Player player);

    /** The tool took hold. Server only. */
    void grabbed(ServerPlayer player);
}
