package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** The kitchen of the ranch house at level 1: its north-west corner downstairs, and the long table. It keeps to its spot in {@link RanchSites}. */
final class RanchKitchen {
    private RanchKitchen() {}

    private static final int X0 = RanchHouse.X0, Z0 = RanchHouse.Z0, H = RanchHouse.H, RIDGE = RanchHouse.RIDGE;

    static void build(Sculpt s) {
        // The long table, laid, with benches.
        for (int x = X0 + 3; x <= X0 + 6; x++) {
            s.set(x, H + 1, RIDGE + 1, x == X0 + 3 || x == X0 + 6 ? Blocks.SPRUCE_FENCE.defaultBlockState() : slab(Blocks.SPRUCE_SLAB, true));
            s.set(x, H + 1, RIDGE, stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH, false));
            s.set(x, H + 1, RIDGE + 2, stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH, false));
        }
        s.set(X0 + 3, H + 2, RIDGE + 1, Blocks.LANTERN);
        s.set(X0 + 6, H + 2, RIDGE + 1, Blocks.CAKE);
        // The kitchen in the north-west corner.
        for (int z = Z0 + 1; z <= Z0 + 4; z++) s.set(X0 + 1, H + 1, z, facing(Blocks.BARREL, Direction.EAST));
        s.set(X0 + 1, H + 1, Z0 + 2, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        s.set(X0 + 2, H + 1, Z0 + 1, Blocks.SMOOTH_STONE);
        s.set(X0 + 3, H + 1, Z0 + 1, facing(Blocks.BARREL, Direction.SOUTH));
        s.set(X0 + 1, H + 2, Z0 + 1, Blocks.FLOWER_POT);
        s.set(X0 + 1, H + 3, Z0 + 4, facing(Blocks.DARK_OAK_TRAPDOOR, Direction.EAST));
    }
}
