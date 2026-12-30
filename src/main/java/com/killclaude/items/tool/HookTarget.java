package com.killclaude.items.tool;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * An entity that decides for itself what the Hookshot does to it, such as a boss with a handle. The hook
 * does no damage to it. The mark on screen shows only while {@link #canHook} says so.
 */
public interface HookTarget {
    enum Answer {
        /** The hook clinks off. */
        SLIP,
        /** The player is pulled over to it. */
        REEL,
        /** The hook holds and the player stays put: the target moves itself. */
        HOLD
    }

    /**
     * The hook has arrived. Server only.
     * @param marked it was {@link #canHook} when the player fired, so it should hold if that is at all possible
     */
    Answer hooked(ServerPlayer player, boolean marked);

    /** Whether this player can hook it now, from where they are. Works on both sides. */
    boolean canHook(Player player);

    /** It will come to the player, not the player to it: the colour of the mark. Works on both sides. */
    boolean comesToYou();

    /** Where to aim, and where the mark goes. Works on both sides. */
    Vec3 aimPoint();

    /** Degrees off the crosshair it is still caught. More for what goes by fast. */
    default double cone() {
        return HookAim.ENEMY_CONE;
    }

    /** Where the chain ends once it holds. Players who reel in hang {@link HookMotion#HANG_DISTANCE} from it. */
    Vec3 hookPoint();

    /** Asked every tick while the hook is in it. False lets go. */
    boolean holdsHook();
}
