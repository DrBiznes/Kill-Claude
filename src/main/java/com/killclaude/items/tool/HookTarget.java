package com.killclaude.items.tool;

import net.minecraft.server.level.ServerPlayer;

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

    /** Asked every tick while the hook is in it. False lets go. */
    boolean holdsHook();
}
