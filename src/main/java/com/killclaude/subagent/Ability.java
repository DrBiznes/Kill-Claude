package com.killclaude.subagent;

import net.minecraft.server.level.ServerPlayer;

/**
 * What one kind does when its owner presses F (docs/SUBAGENTS.md §2): once, and then a wait. One object for each body, so it may remember
 * things. Server only. A kind without one is still as it was before 2.0, and F is not its key.
 */
interface Ability {
    /** How long until it can be used again, in ticks. */
    int waitTicks();

    /** @return false if there is nothing for it to do right now. That costs nothing. */
    boolean start(SubagentEntity pet, ServerPlayer owner);

    /** Once a tick while it goes on. @return false when it is over */
    boolean tick(SubagentEntity pet, ServerPlayer owner);

    /** Sent home in the middle of it: lets go of everything. */
    default void drop() {}
}
