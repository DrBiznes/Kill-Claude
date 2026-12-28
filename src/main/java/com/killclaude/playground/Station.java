package com.killclaude.playground;

import java.util.List;
import net.minecraft.core.Vec3i;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * One page of the playground's menu, and the ground that belongs to it if it asks for any.
 * Implement it in a class of its own with a constructor without arguments and mark it {@link PlaygroundStation}.
 * Where its ground goes is worked out by {@link BoardLayout}; a station never names coordinates for it.
 */
public interface Station {
    /** Lower case, one word, unique. */
    String id();

    /** The name of the page, and the big text over its ground. In capitals: the menu writes it small. */
    String title();

    /** Which tab of the menu it is under. A new feature with ground of its own goes to {@link District#PLOTS}. */
    default District district() {
        return District.PLOTS;
    }

    /** Its picture in the menu, and what its gate is made of. */
    Block colour();

    /** Asked again at every rebuild, so a page may fill itself from a registry. */
    List<StationButton> buttons();

    /** Pages of one district come in this order, then by id. */
    default int order() {
        return 100;
    }

    /** How many buttons stand side by side, for a page that is read as a table. 0 leaves it to the menu. */
    default int columns() {
        return 0;
    }

    // ---- Ground of its own ----

    /** Its ground: width, height, depth away from the gate. Null for a page alone. */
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
