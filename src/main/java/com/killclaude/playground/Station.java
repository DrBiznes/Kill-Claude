package com.killclaude.playground;

import java.util.List;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * One button board in the playground, with a big title over it, and the ground behind it if it asks for any.
 * Implement it in a class of its own with a constructor without arguments and mark it {@link PlaygroundStation}.
 * Where the board goes is worked out by {@link BoardLayout}; a station never names coordinates for it.
 */
public interface Station {
    /** Lower case, one word, unique. */
    String id();

    /** The big text over the board. */
    String title();

    /** Which part of the playground it belongs to. A new feature with ground of its own goes to {@link District#PLOTS}. */
    default District district() {
        return District.PLOTS;
    }

    /** The colour of the board. */
    Block colour();

    /** Asked again at every rebuild, so a board may fill itself from a registry. */
    List<StationButton> buttons();

    /** Boards of one district stand in this order, then by id. */
    default int order() {
        return 100;
    }

    // ---- Ground of its own, only in District.PLOTS ----

    /** Ground behind the board: width, height, depth away from the board. Null for a board alone. */
    default @Nullable Vec3i ground() {
        return null;
    }

    /** Builds on the ground, which is flat grass when this is called. */
    default void build(ServerLevel level, Plot plot) {}

    /** Once a second while the plot is awake, for whatever isn't saved with the world and has to be put back. */
    default void keep(ServerLevel level, Plot plot) {}

    /** Raise it when {@link #build} changes, so that worlds that exist build it again. */
    default int version() {
        return 1;
    }
}
