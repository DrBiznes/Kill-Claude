package com.killclaude.rooms.content.hub;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What the buildings round the town square share (docs/HUB.md §2f). Whoever runs a place built it, so each has a shape, a wall
 * and a roof of its own. These few things are the same everywhere, so that it is still one town: the stone foot, the paving, the
 * dark timber of doors and trim, and the warm lanterns. No copper: here it is the mail's.
 */
final class Town {
    private Town() {}

    /** Under every wall, two or three courses high. */
    static final Mix FOOT = Lodge.FOOT;
    /** Trodden stone, for the square, forecourts and steps. */
    static final Mix PAVING = Mix.patches(Blocks.STONE_BRICKS, 5, Blocks.ANDESITE, 3, Blocks.POLISHED_ANDESITE, 2, Blocks.COBBLESTONE, 1, Blocks.MOSSY_STONE_BRICKS, 1);
    /** Doors, frames, benches, sign posts. */
    static final BlockState TRIM = Blocks.DARK_OAK_LOG.defaultBlockState();
    static final Mix TRIM_BOARDS = Mix.of(Blocks.DARK_OAK_PLANKS);

    /** The town's lamp: a stone foot, a dark post, and a lantern hanging to one side. */
    static void lamp(Sculpt s, int x, int y, int z, Direction arm) {
        s.set(x, y, z, Blocks.STONE_BRICK_WALL);
        s.box(x, y + 1, z, x, y + 3, z, Blocks.DARK_OAK_FENCE);
        s.set(x + arm.getStepX(), y + 3, z + arm.getStepZ(), Blocks.DARK_OAK_FENCE);
        s.set(x + arm.getStepX(), y + 2, z + arm.getStepZ(), Lodge.HANGING);
    }
}
