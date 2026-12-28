package com.killclaude.rooms.content.frontier;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;

/**
 * The ranch east of town, where The Derby is run (README §5b): a white-fenced oval 104 by 68, a barn and a paddock. The track is
 * packed earth without a single half step, so that a gallop on it is smooth.
 */
final class Ranch {
    private Ranch() {}

    private static final int F = Frontier.FLOOR;
    /** The oval: two straights between (WEST, z) and (EAST, z), joined by half circles of {@link #BEND} round those two points. */
    static final int MID_Z = 62, WEST = 120, EAST = 156;
    static final double BEND = 29.5, HALF_WIDE = 4.5;
    /** Where every heat starts and ends, on the south straight. */
    static final int LINE_X = 138;

    /** How far (x, z) is from the middle line of the track's two straights: on the track's own middle it is {@link #BEND}. */
    static double ring(double x, double z) {
        double cx = Math.max(WEST, Math.min(EAST, x));
        return Math.hypot(x - cx, z - MID_Z);
    }

    static boolean near(int x, int z) {
        return ring(x, z) < BEND + 12 || x > 92 && x < 120 && z > 100 && z < 124;
    }

    static void build(Site site, Sculpt s) {
        for (int x = WEST - 40; x <= EAST + 40; x++) for (int z = MID_Z - 40; z <= MID_Z + 40; z++) {
            double r = ring(x + 0.5, z + 0.5);
            if (r > BEND + HALF_WIDE + 1.5) continue;
            if (Math.abs(r - BEND) <= HALF_WIDE) {
                boolean line = x == LINE_X && z > MID_Z;
                s.set(x, F, z, line ? Mix.of(Blocks.WHITE_CONCRETE) : Mesa.EARTH);
                s.clear(x, F + 1, z, x, F + 6, z);
            } else if (r > BEND + HALF_WIDE) {
                // The way in from town, on the west bend.
                boolean gate = x < WEST && Math.abs(z - MID_Z) <= 2;
                s.set(x, F, z, Mesa.EARTH);
                s.set(x, F + 1, z, gate ? Sculpt.AIR : Blocks.BIRCH_FENCE.defaultBlockState());
            } else if (r > BEND - HALF_WIDE - 1) {
                s.set(x, F + 1, z, Blocks.BIRCH_FENCE);
            } else {
                // The infield: scrub, where the second heat's fences stand.
                s.set(x, F, z, s.roll(x, F, z, 3) < 0.3 ? Blocks.COARSE_DIRT : Blocks.MOSS_BLOCK);
                s.clear(x, F + 1, z, x, F + 6, z);
            }
        }
        // The posts at the line, and a banner between them.
        for (int z : new int[] {MID_Z + 24, MID_Z + 35}) s.box(LINE_X, F + 1, z, LINE_X, F + 7, z, Blocks.STRIPPED_BIRCH_LOG);
        for (int z = MID_Z + 24; z <= MID_Z + 35; z++) s.set(LINE_X, F + 7, z, (z & 1) == 0 ? Blocks.WHITE_WOOL : Blocks.RED_WOOL);
        stand(s);
        barn(s);
    }

    /** Three rows of benches south of the line, and the board that says who is ahead. */
    private static void stand(Sculpt s) {
        for (int row = 0; row < 3; row++) {
            int z = MID_Z + 38 + row;
            s.box(LINE_X - 12, F + 1, z, LINE_X + 12, F + 1 + row, z, Blocks.SPRUCE_PLANKS);
            s.box(LINE_X - 12, F + 2 + row, z, LINE_X + 12, F + 2 + row, z, Sculpt.stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH, false));
        }
        for (int x = LINE_X - 12; x <= LINE_X + 12; x += 6) s.box(x, F + 1, MID_Z + 41, x, F + 8, MID_Z + 41, Blocks.SPRUCE_FENCE);
        s.box(LINE_X - 13, F + 9, MID_Z + 37, LINE_X + 13, F + 9, MID_Z + 41, Sculpt.slab(Blocks.SPRUCE_SLAB, false));
        // The board, on the infield side so that riders and benches both read it.
        s.box(BOARD_X - 5, F + 1, BOARD_Z, BOARD_X + 5, F + 1, BOARD_Z, Blocks.SPRUCE_FENCE);
        s.box(BOARD_X - 5, F + 2, BOARD_Z, BOARD_X + 5, F + 6, BOARD_Z, Blocks.BLACK_CONCRETE);
        for (int x : new int[] {BOARD_X - 6, BOARD_X + 6}) s.box(x, F + 1, BOARD_Z, x, F + 7, BOARD_Z, Blocks.STRIPPED_SPRUCE_LOG);
    }

    static final int BOARD_X = LINE_X, BOARD_Z = MID_Z + 20;

    private static void barn(Sculpt s) {
        int x0 = 96, x1 = 112, z0 = 104, z1 = 116;
        s.box(x0, F, z0, x1, F, z1, Mesa.EARTH);
        s.box(x0, F + 1, z0, x1, F + 6, z1, Blocks.MANGROVE_PLANKS);
        s.clear(x0 + 1, F + 1, z0 + 1, x1 - 1, F + 6, z1 - 1);
        for (int k = 0; k <= 6; k++) {
            s.box(x0 - 1, F + 7 + k, z0 - 1 + k, x1 + 1, F + 7 + k, z0 - 1 + k, k == 6 ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : Sculpt.stairs(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
            s.box(x0 - 1, F + 7 + k, z1 + 1 - k, x1 + 1, F + 7 + k, z1 + 1 - k, k == 6 ? Blocks.DARK_OAK_PLANKS.defaultBlockState() : Sculpt.stairs(Blocks.DARK_OAK_STAIRS, Direction.NORTH, false));
            for (int x : new int[] {x0, x1}) s.box(x, F + 7 + k, z0 + k, x, F + 7 + k, z1 - k, Blocks.MANGROVE_PLANKS);
        }
        // Doors a horse goes through, at both ends, with white crosses on them as every barn has.
        for (int x : new int[] {x0, x1}) {
            s.clear(x, F + 1, 108, x, F + 4, 112);
            for (int z : new int[] {107, 113}) s.box(x, F + 1, z, x, F + 5, z, Blocks.STRIPPED_BIRCH_LOG);
            s.box(x, F + 5, 108, x, F + 5, 112, Blocks.STRIPPED_BIRCH_WOOD);
        }
        s.box(x0 + 1, F + 5, z0 + 1, x0 + 7, F + 5, z1 - 1, Blocks.SPRUCE_PLANKS);
        for (int z = z0 + 2; z < z1 - 1; z += 2) s.set(x0 + 3, F + 6, z, Blocks.HAY_BLOCK);
        // A paddock beside it.
        for (int x = x1 + 2; x <= x1 + 14; x++) for (int z = z0; z <= z1; z++) {
            boolean rim = x == x1 + 2 || x == x1 + 14 || z == z0 || z == z1;
            if (rim && !(x == x1 + 2 && z == 110)) s.set(x, F + 1, z, Blocks.SPRUCE_FENCE);
        }
        s.set(x1 + 2, F + 1, 110, Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.EAST));
    }
}
