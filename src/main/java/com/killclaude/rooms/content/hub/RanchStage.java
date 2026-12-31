package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBannerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;

/**
 * The sparring stage (docs/RANCH.md §4): a mat, a ring with ropes, a stage with lamps and a crowd. Warm red and cream throughout, and a
 * little gold. The ring is the same seven by seven at every level, so whoever plays there finds it where it was.
 */
public final class RanchStage {
    private RanchStage() {}

    private static final int CX = RanchLand.CX, CZ = RanchLand.CZ, G = RanchLand.G, F = G + 1;
    /** The ring's blocks from the meadow's middle, both ends included, and its middle. */
    private static final int X0 = 2, X1 = 8, Z0 = -13, Z1 = -7, MX = 5, MZ = -10;
    /** The truss over the stage, over the ground. */
    private static final int TRUSS = 9;

    private static final Mix GROUND = Mix.patches(Blocks.COARSE_DIRT, 4, Blocks.PACKED_MUD, 3, Blocks.ROOTED_DIRT, 2);

    /** What level 1 looks like, in a few boxes, for the hologram while nothing stands there. In level coordinates. */
    public static final List<AABB> OUTLINE = outline();

    private static List<AABB> outline() {
        List<AABB> out = new java.util.ArrayList<>();
        out.add(new AABB(CX + X0, F, CZ + Z0, CX + X1 + 1, F + 0.1, CZ + Z1 + 1));
        for (int x : new int[] {X0, X1}) for (int z : new int[] {Z0, Z1}) out.add(new AABB(CX + x + 0.3, F, CZ + z + 0.3, CX + x + 0.7, F + 2.1, CZ + z + 0.7));
        out.add(new AABB(CX, F, CZ - 11, CX + 1, F + 1, CZ - 9));
        return List.copyOf(out);
    }

    public static void paint(Sculpt s, RanchSites.Spot spot, int level) {
        s.clear(CX, F, CZ - 14, CX + 10, F + 15, CZ - 5);
        ground(s);
        if (level == 1) mat(s);
        else ring(s);
        if (level == 2) corners(s);
        if (level >= 3) stage(s);
    }

    // ---- Small things ------------------------------------------------------------------------

    private static void put(Sculpt s, int x, int up, int z, BlockState state) {
        s.set(CX + x, F + up, CZ + z, state);
    }

    private static void put(Sculpt s, int x, int up, int z, Block block) {
        put(s, x, up, z, block.defaultBlockState());
    }

    private static BlockState chain(Direction.Axis axis) {
        return Blocks.CHAIN.defaultBlockState().setValue(BlockStateProperties.AXIS, axis);
    }

    private static BlockState log(Block block, Direction.Axis axis) {
        return block.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    /** A trapdoor standing open, flat against the block behind it. */
    private static BlockState board(Block block, Direction out) {
        return block.defaultBlockState().setValue(TrapDoorBlock.FACING, out).setValue(TrapDoorBlock.OPEN, true);
    }

    private static void stool(Sculpt s, int x, int z, Block towel) {
        put(s, x, 0, z, Blocks.SPRUCE_FENCE);
        put(s, x, 1, z, towel);
    }

    private static void rope(Sculpt s, int x, int z, Direction.Axis along) {
        put(s, x, 1, z, chain(along));
        put(s, x, 2, z, chain(along));
    }

    private static void bale(Sculpt s, int x, int up, int z, Direction.Axis axis) {
        put(s, x, up, z, log(Blocks.HAY_BLOCK, axis));
    }

    private static void water(Sculpt s, int x, int z) {
        put(s, x, 0, z, Blocks.WATER_CAULDRON.defaultBlockState().setValue(LayeredCauldronBlock.LEVEL, 3));
    }

    private static void lamppost(Sculpt s, int x, int z, int high) {
        put(s, x, 0, z, Blocks.STONE_BRICK_WALL);
        for (int up = 1; up < high; up++) put(s, x, up, z, Blocks.SPRUCE_FENCE);
        put(s, x, high, z, Blocks.LANTERN);
    }

    /** A punching bag on a little gallows, hanging out towards {@code to}. */
    private static void bag(Sculpt s, int x, int z, Direction to) {
        int bx = x + to.getStepX(), bz = z + to.getStepZ();
        put(s, x, 0, z, Blocks.STONE_BRICK_WALL);
        for (int up = 1; up <= 3; up++) put(s, x, up, z, Blocks.SPRUCE_FENCE);
        put(s, x, 4, z, Blocks.SPRUCE_SLAB);
        put(s, bx, 3, bz, Blocks.SPRUCE_FENCE);
        put(s, bx, 2, bz, chain(Direction.Axis.Y));
        put(s, bx, 1, bz, Blocks.RED_WOOL);
    }

    /** Worn bare where people circle, and thinning out into the grass. */
    private static void ground(Sculpt s) {
        for (int x = 0; x <= 10; x++) for (int z = -14; z <= -5; z++) {
            int out = Math.max(Math.abs(x - MX), Math.abs(z - MZ)) - 3;
            if (out <= 0 || s.roll(CX + x, G, CZ + z, 41) < 0.85 - out * 0.3) s.set(CX + x, G, CZ + z, GROUND);
        }
    }

    // ---- Level 1 -----------------------------------------------------------------------------

    /** Cream with a red border, a red ring and a sun in the middle. */
    private static Block pattern(int x, int z, Block red, Block cream, Block ring, Block sun) {
        int dx = Math.abs(x - MX), dz = Math.abs(z - MZ), d = Math.max(dx, dz);
        if (d == 3) return red;
        if (d == 2) return dx == 2 && dz == 2 ? ring : cream;
        if (dx + dz <= 1) return sun;
        return ring;
    }

    private static void mat(Sculpt s) {
        for (int x = X0; x <= X1; x++) for (int z = Z0; z <= Z1; z++) put(s, x, 0, z, pattern(x, z, Blocks.RED_CARPET, Blocks.WHITE_CARPET, Blocks.ORANGE_CARPET, Blocks.YELLOW_CARPET));
        for (int x : new int[] {X0, X1}) for (int z : new int[] {Z0, Z1}) {
            put(s, x, 0, z, Blocks.MANGROVE_FENCE);
            put(s, x, 1, z, Blocks.MANGROVE_FENCE);
            put(s, x, 2, z, x == X0 == (z == Z0) ? Blocks.RED_CARPET : Blocks.WHITE_CARPET);
        }
        // The line: at the back and the sides, open to the front.
        for (int x = X0 + 1; x < X1; x++) put(s, x, 1, Z0, chain(Direction.Axis.X));
        for (int z = Z0 + 1; z < Z1; z++) {
            put(s, X0, 1, z, chain(Direction.Axis.Z));
            put(s, X1, 1, z, chain(Direction.Axis.Z));
        }
        bale(s, 0, 0, -11, Direction.Axis.Z);
        bale(s, 0, 0, -10, Direction.Axis.Z);
        bale(s, 0, 1, -11, Direction.Axis.Z);
        put(s, 0, 1, -10, Blocks.RED_CARPET);
        stool(s, 9, -12, Blocks.WHITE_CARPET);
        water(s, 10, -12);
        put(s, 10, 0, -11, Blocks.BARREL);
        put(s, 10, 1, -11, Blocks.POTTED_RED_TULIP);
        bag(s, 10, -8, Direction.WEST);
        lamppost(s, 1, -6, 2);
    }

    // ---- Levels 2 and 3 ----------------------------------------------------------------------

    /** A platform on timber feet with a skirt of red cloth, ropes round it, steps up to it from the front and the bell beside them. */
    private static void ring(Sculpt s) {
        for (int x = X0; x <= X1; x++) for (int z = Z0; z <= Z1; z++) {
            boolean ex = x == X0 || x == X1, ez = z == Z0 || z == Z1;
            boolean foot = ex && ez || ex && z == MZ || z == Z0 && x == MX;
            put(s, x, 0, z, foot ? log(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Y) : pattern(x, z, Blocks.RED_WOOL, Blocks.SMOOTH_SANDSTONE, Blocks.RED_TERRACOTTA, Blocks.YELLOW_TERRACOTTA).defaultBlockState());
        }
        // The skirt's trim: white and red in turns.
        for (int x = X0; x <= X1; x++) if (Math.abs(x - MX) > 1) put(s, x, 0, Z1 + 1, board((x & 1) == 0 ? Blocks.BIRCH_TRAPDOOR : Blocks.MANGROVE_TRAPDOOR, Direction.SOUTH));
        for (int z = Z0; z <= Z1; z++) for (int side : new int[] {-1, 1}) {
            put(s, side < 0 ? X0 - 1 : X1 + 1, 0, z, board((z & 1) == 0 ? Blocks.BIRCH_TRAPDOOR : Blocks.MANGROVE_TRAPDOOR, side < 0 ? Direction.WEST : Direction.EAST));
        }
        for (int x = MX - 1; x <= MX + 1; x++) put(s, x, 0, Z1 + 1, stairs(x == MX ? Blocks.SMOOTH_QUARTZ_STAIRS : Blocks.MANGROVE_STAIRS, Direction.NORTH, false));

        for (int x : new int[] {X0, X1}) for (int z : new int[] {Z0, Z1}) {
            put(s, x, 1, z, Blocks.MANGROVE_FENCE);
            put(s, x, 2, z, Blocks.MANGROVE_FENCE);
            put(s, x, 3, z, x == X0 == (z == Z0) ? Blocks.RED_CARPET : Blocks.WHITE_CARPET);
        }
        for (int x : new int[] {MX - 2, MX + 2}) {
            put(s, x, 1, Z1, Blocks.MANGROVE_FENCE);
            put(s, x, 2, Z1, Blocks.MANGROVE_FENCE);
        }
        // Two ropes, thin enough to see the benches through.
        for (int x = X0 + 1; x < X1; x++) rope(s, x, Z0, Direction.Axis.X);
        for (int z = Z0 + 1; z < Z1; z++) {
            rope(s, X0, z, Direction.Axis.Z);
            rope(s, X1, z, Direction.Axis.Z);
        }
        stool(s, 2, -6, Blocks.WHITE_CARPET);
        stool(s, 8, -6, Blocks.RED_CARPET);
        // A block to stand the bell on by the front corner. The bell itself is a model, and this is what one clicks.
        put(s, 9, 0, -6, Blocks.STRIPPED_SPRUCE_LOG);
        put(s, 9, 1, -6, Blocks.BARRIER);
    }

    /** What stands round the ring at level 2: the bag, the bales and two lanterns at the back. */
    private static void corners(Sculpt s) {
        board(s);
        lamppost(s, 0, -14, 3);
        lamppost(s, 10, -14, 3);
        bag(s, 0, -9, Direction.SOUTH);
        bale(s, 1, 0, -14, Direction.Axis.X);
        bale(s, 2, 0, -14, Direction.Axis.X);
        put(s, 1, 1, -14, Blocks.RED_CARPET);
        put(s, 8, 0, -14, Blocks.BARREL);
        put(s, 8, 1, -14, Blocks.POTTED_RED_TULIP);
        water(s, 9, -14);
        bale(s, 10, 0, -10, Direction.Axis.Z);
        put(s, 10, 0, -9, Blocks.BARREL);
        put(s, 10, 1, -9, Blocks.LANTERN);
        put(s, 0, 0, -5, Blocks.BARREL);
        put(s, 0, 1, -5, Blocks.POTTED_DANDELION);
    }

    /** A painted board behind the ring, with a little gold star: the first of what the stage hangs up later. */
    private static void board(Sculpt s) {
        for (int x : new int[] {MX - 2, MX + 2}) {
            for (int up = 0; up <= 4; up++) put(s, x, up, -14, Blocks.MANGROVE_FENCE);
            put(s, x, 5, -14, Blocks.LANTERN);
        }
        for (int x = MX - 1; x <= MX + 1; x++) {
            put(s, x, 2, -14, Blocks.RED_WOOL);
            put(s, x, 3, -14, x == MX ? Blocks.YELLOW_WOOL : Blocks.RED_WOOL);
            put(s, x, 4, -14, slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        }
    }

    // ---- Level 3 -----------------------------------------------------------------------------

    private static void stage(Sculpt s) {
        benches(s);
        curtain(s);
        star(s);
        truss(s);
        for (int x : new int[] {0, 10}) {
            put(s, x, 0, -5, Blocks.BARREL);
            put(s, x, 1, -5, x == 0 ? Blocks.POTTED_DANDELION : Blocks.POTTED_RED_TULIP);
        }
    }

    /** Two rows each side: the front one for whoever watches, the back one, a step up, for the crowd of straw. */
    private static void benches(Sculpt s) {
        for (int side : new int[] {-1, 1}) {
            int front = side < 0 ? 1 : 9, back = side < 0 ? 0 : 10;
            for (int z = Z0; z <= Z1; z++) {
                put(s, front, 0, z, slab(Blocks.MANGROVE_SLAB, false));
                put(s, back, 0, z, z == Z0 || z == Z1 || z == MZ ? log(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.Y) : Blocks.SPRUCE_PLANKS.defaultBlockState());
                put(s, back, 1, z, slab(Blocks.SPRUCE_SLAB, false));
            }
        }
    }

    /** Red pleats across the back, tied to a beam, with a scalloped edge that stands out over the ring. */
    private static void curtain(Sculpt s) {
        for (int x = 1; x <= 9; x++) {
            boolean fold = (x & 1) == 0;
            for (int up = 0; up <= 6; up++) put(s, x, up, -14, fold ? Blocks.RED_TERRACOTTA : Blocks.RED_WOOL);
            put(s, x, 0, -14, fold ? Blocks.SMOOTH_QUARTZ : Blocks.RED_WOOL);
            put(s, x, 7, -14, log(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X));
            put(s, x, 7, -13, stairs(fold ? Blocks.SMOOTH_QUARTZ_STAIRS : Blocks.MANGROVE_STAIRS, Direction.NORTH, true));
        }
    }

    private static final String[] STAR = {"...y...", "..yyy..", "yyyGyyy", ".yGGGy.", "..yyy..", ".yy.yy.", "yy...yy"};

    /** The crest over the curtain. */
    private static void star(Sculpt s) {
        for (int row = 0; row < STAR.length; row++) for (int i = 0; i < 7; i++) {
            char c = STAR[row].charAt(i);
            if (c != '.') put(s, X0 + i, 14 - row, -14, c == 'G' ? Blocks.GOLD_BLOCK : Blocks.YELLOW_WOOL);
        }
    }

    /** Four masts and the beams between them, with the lamps, the pennants and a flag on every mast. */
    private static void truss(Sculpt s) {
        BlockState lit = Blocks.WAXED_COPPER_BULB.defaultBlockState().setValue(BlockStateProperties.LIT, true);
        for (int z : new int[] {-14, -6}) {
            for (int x = 1; x <= 9; x++) {
                put(s, x, TRUSS, z, log(Blocks.STRIPPED_SPRUCE_LOG, Direction.Axis.X));
                if (z == -6) put(s, x, TRUSS + 1, z, x == 3 || x == 7 ? lit : x == MX ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.SPRUCE_FENCE.defaultBlockState());
            }
        }
        for (int x : new int[] {0, 10}) for (int z = -13; z <= -7; z++) {
            put(s, x, TRUSS, z, Blocks.SPRUCE_FENCE);
            if (z == MZ) put(s, x, TRUSS - 1, z, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        }
        for (int x : new int[] {0, 10}) for (int z : new int[] {-14, -6}) {
            int in = x == 0 ? 1 : -1;
            put(s, x, 0, z, Blocks.STONE_BRICKS);
            // Stout below, then slender up to where the beams meet.
            for (int up = 1; up <= TRUSS; up++) put(s, x, up, z, up <= 2 ? Blocks.STRIPPED_SPRUCE_LOG : up == 3 ? Blocks.STRIPPED_MANGROVE_LOG : up == TRUSS ? Blocks.SPRUCE_LOG : Blocks.SPRUCE_FENCE);
            // Braces under the beams.
            put(s, x + in, TRUSS - 1, z, stairs(Blocks.SPRUCE_STAIRS, in > 0 ? Direction.WEST : Direction.EAST, true));
            put(s, x, TRUSS - 1, z == -14 ? -13 : -7, stairs(Blocks.SPRUCE_STAIRS, z == -14 ? Direction.NORTH : Direction.SOUTH, true));
            put(s, x, TRUSS + 1, z, Blocks.MANGROVE_FENCE);
            put(s, x, TRUSS + 2, z, Blocks.MANGROVE_FENCE);
            put(s, x, TRUSS + 3, z, Blocks.MANGROVE_FENCE);
            put(s, x + in, TRUSS + 3, z, x == 0 == (z == -6) ? Blocks.RED_WOOL : Blocks.WHITE_WOOL);
        }
        // Pennants along the front beam, clear of the two lamps.
        for (int x = 3; x <= 7; x++) {
            Block colour = x == MX ? Blocks.YELLOW_WALL_BANNER : (x & 1) == 0 ? Blocks.WHITE_WALL_BANNER : Blocks.RED_WALL_BANNER;
            put(s, x, TRUSS, -5, colour.defaultBlockState().setValue(WallBannerBlock.FACING, Direction.SOUTH));
        }
    }
}
