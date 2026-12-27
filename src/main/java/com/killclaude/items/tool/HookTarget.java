package com.killclaude.items.tool;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/**
 * An entity that decides for itself what the Hookshot does to it, such as a boss with a handle. The hook
 * does no damage to it. Server only.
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

    Answer hooked(ServerPlayer player);

    /** Where the chain ends. Players who reel in hang {@link HookMotion#HANG_DISTANCE} from it. */
    Vec3 hookPoint();

    /** Asked every tick while the hook is in it. False lets go. */
    boolean holdsHook();
}
