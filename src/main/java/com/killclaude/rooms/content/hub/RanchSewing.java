package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

/** The west half upstairs in the ranch house, where the sewing room goes: the tailor's bench, a desk and books so far. It keeps to its spot in {@link RanchSites}. */
final class RanchSewing {
    private RanchSewing() {}

    private static final int X0 = RanchHouse.X0, Z1 = RanchHouse.Z1, UP = RanchHouse.UP, RIDGE = RanchHouse.RIDGE;

    static void build(Sculpt s) {
        s.set(X0 + 1, UP + 1, RIDGE, stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH, true));
        s.set(X0 + 1, UP + 1, RIDGE + 1, stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH, true));
        s.set(X0 + 2, UP + 1, RIDGE, stairs(Blocks.SPRUCE_STAIRS, Direction.EAST, false));
        s.set(X0 + 1, UP + 2, RIDGE, Blocks.LANTERN);
        for (int x = X0 + 1; x <= X0 + 3; x++) s.set(x, UP + 1, Z1 - 1, Blocks.BOOKSHELF);
        s.set(X0 + 2, UP + 2, Z1 - 1, Blocks.FLOWER_POT);
        // The bench, with bolts of cloth beside it.
        s.set(HubRanch.BENCH.getX(), HubRanch.BENCH.getY(), HubRanch.BENCH.getZ(), facing(Blocks.LOOM, Direction.EAST));
        s.set(X0 + 1, UP + 1, RIDGE + 2, Blocks.RED_WOOL);
        s.set(X0 + 1, UP + 2, RIDGE + 2, Blocks.YELLOW_WOOL);
    }
}
