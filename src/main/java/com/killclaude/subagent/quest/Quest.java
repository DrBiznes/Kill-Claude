package com.killclaude.subagent.quest;

import com.killclaude.subagent.SubagentKind;
import java.util.Set;
import net.minecraft.world.level.block.Block;

/**
 * One quest. It has no state: what happens in a run is in the {@link QuestRun} it starts.
 */
public interface Quest {
    SubagentKind kind();

    /** The id of the world it is in. The level marks its place with {@code site.quest(kind().id(), ...)}. */
    String world();

    /** False until it is built. A world without a built quest keeps the old corner tasks. */
    default boolean ready() {
        return false;
    }

    /** Blocks of it that are clicked. Our weapons leave such a click to it. */
    default Set<Block> clicks() {
        return Set.of();
    }

    /** A new one for each run. */
    default QuestRun start(QuestContext context) {
        throw new IllegalStateException("The " + kind().id() + " quest is not built");
    }
}
