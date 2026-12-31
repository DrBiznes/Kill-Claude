package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

/** The west half upstairs in the ranch house, the sewing room (docs/RANCH.md §5): a loom, a sewing machine, a dye pot and a mirror. It keeps to its spot in {@link RanchSites}. */
public final class RanchSewing {
    private RanchSewing() {}

    private static final int X0 = RanchHouse.X0, Z1 = RanchHouse.Z1, UP = RanchHouse.UP, RIDGE = RanchHouse.RIDGE;

    /** What one clicks, at every level in the same place: against the west wall, and the mirror, two high, against the south wall. */
    public static final BlockPos LOOM = HubRanch.BENCH, MACHINE = new BlockPos(X0 + 1, UP + 1, RIDGE), POT = new BlockPos(X0 + 1, UP + 1, RIDGE - 3), MIRROR = new BlockPos(X0 + 5, UP + 1, Z1 - 1);

    /** Levels 2 and 3, on level 1. */
    public static void paint(Sculpt s, RanchSites.Spot spot, int level) {}

    static void build(Sculpt s) {
        for (int x = X0 + 1; x <= X0 + 3; x++) s.set(x, UP + 1, Z1 - 1, Blocks.BOOKSHELF);
        s.set(LOOM.getX(), LOOM.getY(), LOOM.getZ(), facing(Blocks.LOOM, Direction.EAST));
        s.set(MACHINE.getX(), MACHINE.getY(), MACHINE.getZ(), facing(Blocks.STONECUTTER, Direction.EAST));
        s.set(POT.getX(), POT.getY(), POT.getZ(), Blocks.WATER_CAULDRON);
        s.set(MIRROR.getX(), MIRROR.getY(), MIRROR.getZ(), Blocks.GRAY_STAINED_GLASS);
        s.set(MIRROR.getX(), MIRROR.getY() + 1, MIRROR.getZ(), Blocks.GRAY_STAINED_GLASS);
    }
}
