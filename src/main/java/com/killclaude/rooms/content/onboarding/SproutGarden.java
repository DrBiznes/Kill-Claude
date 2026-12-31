package com.killclaude.rooms.content.onboarding;

import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Garden;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;

/**
 * The garden steps on the south-east lawn, the place of the Sprout's quest (docs/SUBAGENTS.md §4): a cistern at the top, three
 * troughs going down a step at a time with a sluice above each, and a dry flower bed at the bottom. The troughs are walled all
 * round, so that water the quest puts in stays where it is put.
 */
final class SproutGarden {
    private SproutGarden() {}

    /** The channel's middle, the lawn's ground, and where the stair walk begins. */
    private static final int X = 50, LAWN = Terraces.LAWN, WALK = 52;
    /** The sluices, top first: the row of the end wall each stands on. The water above it is at {@code LAWN + 4 - number}. */
    private static final int[] SLUICES = {88, 92, 96};
    private static final int HEAD = 100, BED_END = 103, BACK = 85;

    private static int ground(int z) {
        return LAWN + (z <= SLUICES[0] ? 3 : z <= SLUICES[1] ? 2 : z <= SLUICES[2] ? 1 : 0);
    }

    static void build(Site site, Sculpt s) {
        // Whatever grew here makes room. North of BACK a house stands.
        s.clear(45, LAWN + 1, BACK, 55, LAWN + 24, BED_END);
        BlockState wall = Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        for (int z = BACK; z <= SLUICES[2]; z++) {
            int g = ground(z);
            for (int x = 47; x <= 53; x++) {
                for (int y = LAWN + 1; y < g; y++) s.set(x, y, z, Garden.ROCK);
                if (g > LAWN) s.set(x, g, z, Garden.GROUND);
                if (x >= WALK) s.set(x, g, z, Blocks.SMOOTH_SANDSTONE.defaultBlockState());
            }
        }
        for (int z = SLUICES[2] + 1; z <= HEAD; z++) for (int x = WALK; x <= 53; x++) s.set(x, LAWN, z, Blocks.SMOOTH_SANDSTONE.defaultBlockState());

        // The cistern: always full.
        int top = LAWN + 4;
        for (int x = X - 2; x <= X + 1; x++) for (int z = BACK; z <= SLUICES[0]; z++) s.set(x, top, z, wall);
        for (int x = X - 1; x <= X; x++) for (int z = BACK + 1; z < SLUICES[0]; z++) s.set(x, top, z, Blocks.WATER.defaultBlockState());

        // The three troughs, each a step below the one before.
        int[] ends = {SLUICES[1], SLUICES[2], HEAD};
        for (int i = 0; i < 3; i++) {
            int water = top - 1 - i;
            for (int z = SLUICES[i] + 1; z <= ends[i]; z++) {
                for (int x = X - 1; x <= X + 1; x++) {
                    s.set(x, water - 1, z, wall);
                    s.set(x, water, z, x == X && z < ends[i] ? Sculpt.AIR : wall);
                }
            }
        }

        // The sluices: a gate on the end wall and its lever beside it.
        BlockPos[] levers = new BlockPos[3], gates = new BlockPos[3];
        for (int i = 0; i < 3; i++) {
            int z = SLUICES[i], water = top - i;
            s.set(X, water, z, wall);
            s.set(X - 1, water, z, wall);
            s.set(X + 1, water, z, wall);
            gates[i] = new BlockPos(X, water + 1, z);
            levers[i] = new BlockPos(X + 1, water + 1, z);
            s.set(X, water + 1, z, Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.NORTH));
            s.set(X + 1, water + 1, z, Blocks.LEVER.defaultBlockState().setValue(FaceAttachedHorizontalDirectionalBlock.FACE, AttachFace.FLOOR)
                    .setValue(FaceAttachedHorizontalDirectionalBlock.FACING, Direction.NORTH).setValue(LeverBlock.POWERED, false));
            s.set(X - 1, water + 1, z, Blocks.STONE_BRICK_WALL.defaultBlockState());
            s.set(X - 1, water + 2, z, Blocks.LANTERN.defaultBlockState());
            // A step up the walk to the shelf the sluice holds.
            for (int x = WALK; x <= 53; x++) s.set(x, ground(z + 1) + 1, z + 1, Sculpt.stairs(Blocks.SMOOTH_SANDSTONE_STAIRS, Direction.NORTH, false));
        }

        // The flower bed, dry.
        for (int x = 47; x <= 51; x++) {
            s.set(x, LAWN + 1, HEAD, wall);
            for (int z = HEAD + 1; z <= BED_END; z++) {
                s.set(x, LAWN, z, Blocks.COARSE_DIRT.defaultBlockState());
                if ((x + z) % 2 == 0) s.set(x, LAWN + 1, z, Blocks.DEAD_BUSH.defaultBlockState());
            }
        }

        // The quest takes them in this order: levers, gates, the two ends of each trough, two corners of the bed.
        site.quest("sprout", new BlockPos(53, LAWN + 1, 101), levers[0], levers[1], levers[2], gates[0], gates[1], gates[2],
                new BlockPos(X, top - 1, SLUICES[0] + 1), new BlockPos(X, top - 1, SLUICES[1] - 1),
                new BlockPos(X, top - 2, SLUICES[1] + 1), new BlockPos(X, top - 2, SLUICES[2] - 1),
                new BlockPos(X, top - 3, SLUICES[2] + 1), new BlockPos(X, top - 3, HEAD - 1),
                new BlockPos(47, LAWN + 1, HEAD + 1), new BlockPos(51, LAWN + 1, BED_END));
    }
}
