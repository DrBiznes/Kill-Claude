package com.killclaude.subagent;

import com.killclaude.ranch.Sheet;
import net.minecraft.server.level.ServerPlayer;

/**
 * What one kind does when its owner presses F (docs/SUBAGENTS.md §2): once, and then a wait. One object for each body, so it may remember
 * things. Server only.
 */
interface Ability {
    /** How long until it can be used again, in ticks. */
    int waitTicks();

    /**
     * @param has what its owner's ranch makes better (docs/RANCH.md §4), the same from here to its end. Its {@link com.killclaude.ranch.Boost#RECHARGE}
     *            is not the ability's business: {@link SubagentEntity#use} shortens the wait
     * @return false if there is nothing for it to do right now. That costs nothing.
     */
    boolean start(SubagentEntity pet, ServerPlayer owner, Sheet has);

    /** Once a tick while it goes on. @return false when it is over */
    boolean tick(SubagentEntity pet, ServerPlayer owner);

    /** Sent home in the middle of it: lets go of everything. */
    default void drop() {}
}
