package com.killclaude.rooms.content.frontier.built.derby;

import com.killclaude.rooms.content.frontier.Frontier;
import com.killclaude.rooms.content.frontier.Mesa;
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
public final class Ranch {
    private Ranch() {}

    private static final int F = Frontier.FLOOR;
    /** The oval: two straights between (WEST, z) and (EAST, z), joined by half circles of {@link #BEND} round those two points. */
    public static final int MID_Z = 62, WEST = 120, EAST = 156;
    public static final double BEND = 29.5, HALF_WIDE = 4.5;
    /** Where every heat starts and ends, on the south straight. */
    public static final int LINE_X = 138;

    /** How far (x, z) is from the middle line of the track's two straights: on the track's own middle it is {@link #BEND}. */
    static double ring(double x, double z) {
        double cx = Math.max(WEST, Math.min(EAST, x));
        return Math.hypot(x - cx, z - MID_Z);
    }

    public static boolean near(int x, int z) {
        return ring(x, z) < BEND + 12 || x > 80 && x < 124 && z > 96 && z < 128 || RIDDEN.contains(net.minecraft.core.BlockPos.asLong(x, 0, z));
    }

    /** The ground the last heat is ridden over, out in the country: nothing grows on it. */
    private static final java.util.Set<Long> RIDDEN = new java.util.HashSet<>();

    static {
        Course out = Course.outAndBack();
        for (double s = 0; s <= out.length(); s += 0.5) {
            double[] at = out.at(s);
            for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) RIDDEN.add(net.minecraft.core.BlockPos.asLong((int) Math.floor(at[0]) + dx, 0, (int) Math.floor(at[1]) + dz));
        }
    }

    public static void build(Site site, Sculpt s) {
        for (int x = WEST - 40; x <= EAST + 40; x++) for (int z = MID_Z - 40; z <= MID_Z + 40; z++) {
            double r = ring(x + 0.5, z + 0.5);
            if (r > BEND + HALF_WIDE + 1.5) continue;
            if (Math.abs(r - BEND) <= HALF_WIDE) {
                boolean line = x == LINE_X && z > MID_Z;
                s.set(x, F, z, line ? Mix.of(Blocks.WHITE_CONCRETE) : Mesa.EARTH);
                s.clear(x, F + 1, z, x, F + 6, z);
            } else if (r > BEND + HALF_WIDE) {
                // The way in from town, on the west bend, and where the second heat comes back from the barn.
                boolean gate = x < WEST && Math.abs(z - MID_Z) <= 2 || z > MID_Z && x >= 124 && x <= 129;
                s.set(x, F, z, Mesa.EARTH);
                s.set(x, F + 1, z, gate ? Sculpt.AIR : Blocks.BIRCH_FENCE.defaultBlockState());
            } else if (r > BEND - HALF_WIDE - 1) {
                // Two ways into the infield, for the second heat.
                boolean gap = z < MID_Z && Math.abs(x - Course.INFIELD_X) <= 3 || x < WEST && Math.abs(z - MID_Z) <= 3;
                if (!gap) s.set(x, F + 1, z, Blocks.BIRCH_FENCE);
            } else {
                // The infield: scrub, where the second heat's fences stand.
                s.set(x, F, z, s.roll(x, F, z, 3) < 0.3 ? Blocks.COARSE_DIRT : Blocks.MOSS_BLOCK);
                s.clear(x, F + 1, z, x, F + 6, z);
            }
        }
        // The posts at the line, and a banner between them.
        for (int z : new int[] {MID_Z + 24, MID_Z + 35}) s.box(LINE_X, F + 1, z, LINE_X, F + 7, z, Blocks.STRIPPED_BIRCH_LOG);
        for (int z = MID_Z + 24; z <= MID_Z + 35; z++) s.set(LINE_X, F + 7, z, (z & 1) == 0 ? Blocks.WHITE_WOOL : Blocks.RED_WOOL);
        // The steeplechase's fences, each wider than anybody would go round, and its water.
        for (int[] fence : Course.FENCES) for (int k = -7; k <= 7; k++) {
            int x = fence[0] + (fence[2] == 1 ? k : 0), z = fence[1] + (fence[2] == 1 ? 0 : k);
            if (ring(x + 0.5, z + 0.5) < BEND - HALF_WIDE - 1) s.set(x, F + 1, z, Math.abs(k) == 7 ? Blocks.STRIPPED_BIRCH_LOG.defaultBlockState() : Blocks.SPRUCE_FENCE.defaultBlockState());
        }
        for (int x = Course.WATER_X - 1; x <= Course.WATER_X + 1; x++) for (int z = MID_Z - 7; z <= MID_Z + 7; z++) {
            s.set(x, F, z, Blocks.WATER);
            s.set(x, F - 1, z, Blocks.TERRACOTTA);
        }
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
        for (int x = 98; x <= 110; x++) for (int z = 119; z <= 124; z++) {
            boolean rim = x == 98 || x == 110 || z == 119 || z == 124;
            if (rim && !(x == 104 && z == 119)) s.set(x, F + 1, z, Blocks.SPRUCE_FENCE);
        }
        s.set(104, F + 1, 119, Blocks.SPRUCE_FENCE_GATE.defaultBlockState().setValue(FenceGateBlock.FACING, Direction.NORTH));
    }
}
