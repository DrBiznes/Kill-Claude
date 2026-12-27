package com.killclaude.subagent;

import net.minecraft.server.level.ServerPlayer;

/** What one kind does while it is up. One object for each body, so it may remember things. Server only. */
interface Job {
    Job NONE = (pet, owner) -> false;

    /** Once a tick. @return true if it is busy, and nobody else should walk it about */
    boolean tick(SubagentEntity pet, ServerPlayer owner);

    /** Knocked out, sent home or on a shoulder where it can't work: lets go of everything. */
    default void drop() {}

    /** Whether it can also do it from its owner's shoulder. */
    default boolean fromShoulder() {
        return false;
    }
}
