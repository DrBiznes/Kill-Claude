package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.sculpt.Sculpt;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.AABB;

/**
 * The swimming pool (docs/RANCH.md §4): a paddling tub, a pool with a slide, a diving tower. White tiles and teal, with warm yellow here
 * and there. The places are {@code ranch/play/PlaySpots}' and the boards are {@code ranch/play/Pads}': both are offsets from the meadow's
 * middle, as everything here is. What bends and floats is drawn by {@code ranch/play/client/PoolView}.
 */
public final class RanchPool {
    private RanchPool() {}

    private static final int CX = RanchLand.CX, CZ = RanchLand.CZ, G = RanchLand.G, F = G + 1;

    /** The pool's water, both ends included, from the meadow's middle block: {@link #BED} to {@link #TOP} over F, three deep. */
    private static final int WEST = -12, EAST = -7, NORTH = 5, SOUTH = 11;
    private static final int BED = -3, TOP = -1;

    /** What level 1 looks like, in a few boxes, for the hologram while nothing stands there. In level coordinates. */
    public static final List<AABB> OUTLINE = List.of(
            new AABB(CX - 12, F, CZ + 6, CX - 7, F + 1, CZ + 11),
            new AABB(CX - 13, F, CZ + 8, CX - 12, F + 5, CZ + 9),
            new AABB(CX - 12, F + 4, CZ + 8, CX - 9, F + 5, CZ + 9),
            new AABB(CX - 11, F, CZ + 12, CX - 6, F + 2, CZ + 13));

    public static void paint(Sculpt s, RanchSites.Spot spot, int level) {
        for (int x = -14; x <= -6; x++) for (int z = 4; z <= 12; z++) for (int k = 0; k <= 15; k++) set(s, x, k, z, Sculpt.AIR);
        if (level == 1) {
            tub(s);
            return;
        }
        basin(s);
        deck(s);
        slide(s);
        poolside(s);
        if (level >= 3) tower(s);
    }

    /** {@code k} is over F, so -1 is the ground block. */
    private static void set(Sculpt s, int x, int k, int z, BlockState state) {
        s.set(CX + x, F + k, CZ + z, state);
    }

    private static void set(Sculpt s, int x, int k, int z, Block block) {
        set(s, x, k, z, block.defaultBlockState());
    }

    private static void column(Sculpt s, int x, int k0, int k1, int z, Block block) {
        for (int k = k0; k <= k1; k++) set(s, x, k, z, block);
    }

    private static BlockState leaf(Block trapdoor, Direction out) {
        return facing(trapdoor, out).setValue(BlockStateProperties.OPEN, true);
    }

    // ---- Level 1: the tub --------------------------------------------------------------------------

    /** A half barrel of staves with copper hoops and a rim to sit on, a bucket shower over it, a towel line and a wooden duck. */
    private static void tub(Sculpt s) {
        for (int x = -11; x <= -9; x++) for (int z = 7; z <= 9; z++) {
            set(s, x, -1, z, x == -10 && z == 8 ? Blocks.YELLOW_CONCRETE : (x + z) % 2 == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.CYAN_CONCRETE);
            set(s, x, 0, z, Blocks.WATER);
        }
        for (int i = -1; i <= 1; i++) {
            Block stave = Blocks.STRIPPED_BIRCH_WOOD;
            set(s, -10 + i, 0, 6, stave);
            set(s, -10 + i, 0, 10, stave);
            set(s, -12, 0, 8 + i, stave);
            set(s, -8, 0, 8 + i, stave);
        }
        // Rounded at the corners in teal.
        set(s, -12, 0, 6, stairs(Blocks.WARPED_STAIRS, Direction.EAST, false));
        set(s, -8, 0, 6, stairs(Blocks.WARPED_STAIRS, Direction.WEST, false));
        set(s, -12, 0, 10, stairs(Blocks.WARPED_STAIRS, Direction.EAST, false));
        set(s, -8, 0, 10, stairs(Blocks.WARPED_STAIRS, Direction.WEST, false));
        // A copper hoop's clasp in the middle of each side, between two teal ones.
        for (int i = -1; i <= 1; i++) {
            Block clasp = i == 0 ? Blocks.WAXED_COPPER_TRAPDOOR : Blocks.WARPED_TRAPDOOR;
            set(s, -13, 0, 8 + i, leaf(clasp, Direction.WEST));
            set(s, -7, 0, 8 + i, leaf(clasp, Direction.EAST));
            set(s, -10 + i, 0, 11, leaf(clasp, Direction.SOUTH));
        }
        // The step, at the north.
        for (int x = -11; x <= -9; x++) set(s, x, 0, 5, stairs(x == -10 ? Blocks.WARPED_STAIRS : Blocks.SMOOTH_QUARTZ_STAIRS, Direction.SOUTH, false));
        shower(s);
        towels(s, 12, -11);
        duck(s, -13, 11);
        set(s, -14, 0, 4, Blocks.HAY_BLOCK);
        set(s, -14, 1, 4, Blocks.LANTERN);
        set(s, -6, 0, 4, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        set(s, -6, 1, 4, Blocks.YELLOW_CARPET);
        // A towel left out on the grass.
        set(s, -14, 0, 7, Blocks.CYAN_CARPET);
        set(s, -14, 0, 8, Blocks.YELLOW_CARPET);
    }

    /** A post out of a barrel, an arm over the tub, and a little bucket on a chain that drips. */
    private static void shower(Sculpt s) {
        set(s, -13, 0, 8, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        column(s, -13, 1, 3, 8, Blocks.BIRCH_FENCE);
        set(s, -13, 4, 8, Blocks.STRIPPED_WARPED_HYPHAE);
        set(s, -13, 5, 8, Blocks.LANTERN);
        for (int x = -12; x <= -10; x++) set(s, x, 4, 8, facing(Blocks.LIGHTNING_ROD, Direction.EAST));
        set(s, -12, 3, 8, stairs(Blocks.WARPED_STAIRS, Direction.WEST, true));
        set(s, -10, 3, 8, Blocks.CHAIN);
        set(s, -10, 2, 8, facing(Blocks.BARREL, Direction.DOWN));
    }

    /** A line between two posts along x, with a towel of each colour over it. */
    private static void towels(Sculpt s, int z, int x) {
        for (int i = 0; i <= 4; i++) {
            set(s, x + i, 1, z, Blocks.SPRUCE_FENCE);
            if (i == 0 || i == 4) set(s, x + i, 0, z, Blocks.SPRUCE_FENCE);
        }
        Block[] towel = {Blocks.YELLOW_CARPET, Blocks.WHITE_CARPET, Blocks.CYAN_CARPET};
        for (int i = 1; i <= 3; i++) set(s, x + i, 2, z, towel[i - 1]);
    }

    /** A wooden duck as long as a sheep, sitting on the grass and looking north, at whoever comes. */
    private static void duck(Sculpt s, int x, int z) {
        set(s, x, 0, z, Blocks.BAMBOO_PLANKS);
        set(s, x, 0, z + 1, stairs(Blocks.BAMBOO_STAIRS, Direction.NORTH, false));
        set(s, x, 1, z, Blocks.BAMBOO_PLANKS);
        set(s, x, 1, z - 1, Blocks.ORANGE_CARPET);
        for (Direction side : new Direction[] {Direction.WEST, Direction.EAST}) set(s, x + side.getStepX(), 0, z + 1, leaf(Blocks.BAMBOO_TRAPDOOR, side));
        for (Direction side : new Direction[] {Direction.WEST, Direction.EAST}) {
            set(s, x + side.getStepX(), 1, z, facing(Blocks.POLISHED_BLACKSTONE_BUTTON, side));
        }
        set(s, x, 2, z, Blocks.YELLOW_CARPET);
    }

    // ---- The pool ----------------------------------------------------------------------------------

    /** Three deep, in tiles, with a sun on the floor, lamps under the water and steps out at the north-east. */
    private static void basin(Sculpt s) {
        for (int x = WEST - 1; x <= EAST + 1; x++) for (int z = NORTH - 1; z <= SOUTH + 1; z++) {
            boolean wall = x < WEST || x > EAST || z < NORTH || z > SOUTH;
            set(s, x, BED - 1, z, floor(x, z));
            for (int k = BED; k <= TOP; k++) {
                if (!wall) set(s, x, k, z, Blocks.WATER);
                else if (k == TOP) set(s, x, k, z, coping(x, z));
                else set(s, x, k, z, k == TOP - 1 ? Blocks.CYAN_CONCRETE : (x + z) % 3 == 0 ? Blocks.DIORITE : Blocks.SMOOTH_QUARTZ);
            }
        }
        for (int[] lamp : new int[][] {{WEST - 1, 7}, {WEST - 1, 10}, {EAST + 1, 7}, {EAST + 1, 10}, {-11, NORTH - 1}, {-8, NORTH - 1}, {-11, SOUTH + 1}, {-8, SOUTH + 1}}) {
            set(s, lamp[0], BED + 1, lamp[1], Blocks.SEA_LANTERN);
        }
        for (int i = 0; i < 3; i++) {
            int z = 7 + i, k = TOP - i;
            set(s, EAST, k, z, stairs(Blocks.SMOOTH_QUARTZ_STAIRS, Direction.NORTH, false).setValue(BlockStateProperties.WATERLOGGED, true));
            for (int below = BED; below < k; below++) set(s, EAST, below, z, Blocks.SMOOTH_QUARTZ);
        }
    }

    /** What one sees from above: a teal border, white, and a yellow sun with a teal eye in the middle. */
    private static BlockState floor(int x, int z) {
        if (x <= WEST || x >= EAST || z <= NORTH || z >= SOUTH) return Blocks.CYAN_CONCRETE.defaultBlockState();
        double dx = x - (WEST + EAST) / 2.0, dz = z - 8;
        double d = Math.abs(dx) + Math.abs(dz);
        Block block = d < 1 ? Blocks.CYAN_CONCRETE : d <= 2.5 ? Blocks.YELLOW_CONCRETE : (x + z) % 2 == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.WHITE_CONCRETE;
        return block.defaultBlockState();
    }

    private static Block coping(int x, int z) {
        boolean corner = (x == WEST - 1 || x == EAST + 1) && (z == NORTH - 1 || z == SOUTH + 1);
        if (corner) return Blocks.CHISELED_QUARTZ_BLOCK;
        return (x + z) % 3 == 0 ? Blocks.CYAN_CONCRETE : Blocks.SMOOTH_QUARTZ;
    }

    /** Boards along the west side, flush with the lawn. */
    private static void deck(Sculpt s) {
        for (int z = 4; z <= 12; z++) set(s, -14, -1, z, z % 2 == 0 ? Blocks.BIRCH_PLANKS : Blocks.STRIPPED_BIRCH_WOOD);
    }

    /** Lamps, a parasol, loungers and towels. */
    private static void poolside(Sculpt s) {
        for (int x : new int[] {-14, -6}) {
            set(s, x, 0, 4, Blocks.SMOOTH_QUARTZ_SLAB);
            column(s, x, 1, 2, 4, Blocks.BIRCH_FENCE);
            set(s, x, 3, 4, Blocks.LANTERN);
        }
        parasol(s, -6, 9);
        set(s, -6, 0, 6, Blocks.BIRCH_FENCE);
        set(s, -6, 1, 6, Blocks.CYAN_CARPET);
        set(s, -6, 0, 7, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        set(s, -6, 1, 7, Blocks.YELLOW_CARPET);
        for (int z : new int[] {5, 8}) {
            set(s, -14, 0, z, stairs(Blocks.SMOOTH_QUARTZ_STAIRS, Direction.NORTH, false));
            set(s, -14, 0, z + 1, slab(Blocks.BAMBOO_SLAB, false));
        }
        set(s, -14, 0, 7, Blocks.CYAN_CARPET);
        set(s, -14, 0, 10, Blocks.YELLOW_CARPET);
    }

    /** A post with a canopy whose edges hang a little lower than its middle. */
    private static void parasol(Sculpt s, int x, int z) {
        column(s, x, 0, 2, z, Blocks.BIRCH_FENCE);
        set(s, x, 3, z, slab(Blocks.BAMBOO_SLAB, false));
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (x + side.getStepX() > -6) continue;
            Block cloth = side.getAxis() == Direction.Axis.X ? Blocks.BIRCH_TRAPDOOR : Blocks.BAMBOO_TRAPDOOR;
            set(s, x + side.getStepX(), 2, z + side.getStepZ(), facing(cloth, side).setValue(BlockStateProperties.HALF, Half.TOP));
        }
    }

    /**
     * The slide's platform in the south-west, its floor's top five up, with a little striped roof, the way up on its east side and posts under
     * the chute. The chute itself is drawn.
     */
    private static void slide(Sculpt s) {
        for (int x = -14; x <= -13; x++) for (int z = 11; z <= 12; z++) set(s, x, 4, z, x == -13 ? Blocks.STRIPPED_BIRCH_WOOD : Blocks.WARPED_PLANKS);
        column(s, -14, 0, 3, 12, Blocks.SPRUCE_FENCE);
        column(s, -14, 0, 3, 11, Blocks.CHAIN);
        column(s, -13, 0, 3, 12, Blocks.STRIPPED_SPRUCE_LOG);
        for (int x = -14; x <= -13; x++) set(s, x, 3, 10, stairs(Blocks.SMOOTH_QUARTZ_STAIRS, Direction.SOUTH, true));
        climb(s, -12, 4);
        // The posts that carry the chute.
        column(s, -13, 0, 2, 9, Blocks.SPRUCE_FENCE);
        set(s, -13, 0, 7, Blocks.SPRUCE_FENCE);
        // Rails that take no room, and a striped roof on two thin posts on the far side.
        set(s, -14, 5, 11, leaf(Blocks.WARPED_TRAPDOOR, Direction.EAST));
        set(s, -13, 5, 12, leaf(Blocks.WARPED_TRAPDOOR, Direction.NORTH));
        column(s, -14, 5, 7, 12, Blocks.BIRCH_FENCE);
        column(s, -14, 6, 7, 11, Blocks.CHAIN);
        set(s, -13, 7, 12, stairs(Blocks.SPRUCE_STAIRS, Direction.WEST, true));
        for (int x = -14; x <= -13; x++) {
            Block stair = x == -14 ? Blocks.WARPED_STAIRS : Blocks.SMOOTH_QUARTZ_STAIRS;
            set(s, x, 8, 10, stairs(stair, Direction.SOUTH, false));
            set(s, x, 8, 11, x == -14 ? Blocks.WARPED_PLANKS : Blocks.SMOOTH_QUARTZ);
            set(s, x, 8, 12, stairs(stair, Direction.NORTH, false));
            set(s, x, 9, 11, slab(Blocks.BAMBOO_SLAB, false));
        }
        set(s, -13, 7, 10, Lodge.HANGING);
        set(s, -14, 10, 11, Blocks.BIRCH_FENCE);
        set(s, -14, 11, 11, Blocks.YELLOW_CARPET);
    }

    /**
     * The way up, on the south wall: scaffolding, which one climbs with the jump key, comes down by sneaking, and can stand on at its top.
     * A ladder's top is too thin for that.
     */
    private static void climb(Sculpt s, int x, int top) {
        for (int k = 0; k <= top; k++) set(s, x, k, 12, Blocks.SCAFFOLDING.defaultBlockState().setValue(ScaffoldingBlock.DISTANCE, 0));
    }

    // ---- The diving tower --------------------------------------------------------------------------

    /**
     * On legs on the south wall, a platform six up and one eleven up, each with its board to the north, the way up on the east and a striped
     * roof with a flag.
     */
    private static void tower(Sculpt s) {
        for (int x : new int[] {-10, -7}) {
            column(s, x, 0, 9, 12, Blocks.STRIPPED_SPRUCE_LOG);
            set(s, x, 3, 12, Blocks.YELLOW_WOOL);
            set(s, x, 8, 12, Blocks.SMOOTH_QUARTZ);
        }
        // The way off at the lower platform, through the eastern leg.
        column(s, -7, 6, 7, 12, Blocks.AIR);
        for (int x = -9; x <= -8; x++) {
            set(s, x, 3, 12, Blocks.SPRUCE_FENCE);
            set(s, x, 8, 12, Blocks.SPRUCE_FENCE);
        }
        floor(s, 5, -11, -7);
        floor(s, 10, -10, -7);
        for (int x : new int[] {-10, -7}) {
            set(s, x, 4, 11, stairs(Blocks.SMOOTH_QUARTZ_STAIRS, Direction.SOUTH, true));
            set(s, x, 9, 11, stairs(Blocks.SMOOTH_QUARTZ_STAIRS, Direction.SOUTH, true));
        }
        // Rails as thin as a leaf, so that the platforms are all floor. North of each board is left open.
        set(s, -11, 6, 11, leaf(Blocks.WARPED_TRAPDOOR, Direction.EAST));
        set(s, -11, 6, 12, leaf(Blocks.WARPED_TRAPDOOR, Direction.EAST));
        for (int x = -9; x <= -8; x++) set(s, x, 6, 12, leaf(Blocks.WARPED_TRAPDOOR, Direction.NORTH));
        for (int x = -9; x <= -7; x++) set(s, x, 6, 11, leaf(Blocks.WARPED_TRAPDOOR, Direction.SOUTH));
        set(s, -10, 11, 11, leaf(Blocks.WARPED_TRAPDOOR, Direction.EAST));
        set(s, -10, 11, 12, leaf(Blocks.WARPED_TRAPDOOR, Direction.EAST));
        for (int x = -9; x <= -8; x++) set(s, x, 11, 12, leaf(Blocks.WARPED_TRAPDOOR, Direction.NORTH));
        set(s, -9, 11, 11, leaf(Blocks.WARPED_TRAPDOOR, Direction.SOUTH));
        set(s, -7, 11, 11, leaf(Blocks.WARPED_TRAPDOOR, Direction.SOUTH));
        // The boards, of which only the drawn plank is seen.
        for (int z = 9; z <= 10; z++) {
            set(s, -10, 5, z, Blocks.BARRIER);
            set(s, -8, 10, z, Blocks.BARRIER);
        }
        climb(s, -6, 10);
        roof(s);
        set(s, -9, 4, 12, Lodge.HANGING);
        set(s, -9, 9, 12, Lodge.HANGING);
        set(s, -11, 4, 12, Lodge.HANGING);
    }

    /** A floor of the tower, two deep, pale boards edged in teal. */
    private static void floor(Sculpt s, int k, int x0, int x1) {
        for (int x = x0; x <= x1; x++) for (int z = 11; z <= 12; z++) set(s, x, k, z, x == x0 || x == x1 ? Blocks.WARPED_PLANKS : Blocks.STRIPPED_BIRCH_WOOD);
    }

    /** A gable in stripes of teal and white on the two posts that are out of the climber's way, with a yellow flag. */
    private static void roof(Sculpt s) {
        column(s, -10, 11, 13, 12, Blocks.BIRCH_FENCE);
        column(s, -7, 11, 13, 11, Blocks.BIRCH_FENCE);
        for (int x = -10; x <= -7; x++) {
            boolean teal = (x & 1) == 0;
            set(s, x, 14, 11, stairs(teal ? Blocks.WARPED_STAIRS : Blocks.SMOOTH_QUARTZ_STAIRS, Direction.SOUTH, false));
            set(s, x, 14, 12, stairs(teal ? Blocks.WARPED_STAIRS : Blocks.SMOOTH_QUARTZ_STAIRS, Direction.NORTH, false));
        }
        set(s, -10, 13, 11, Lodge.HANGING);
        set(s, -9, 15, 12, Blocks.BIRCH_FENCE);
        set(s, -8, 15, 12, Blocks.YELLOW_WOOL);
        set(s, -7, 15, 12, Blocks.WHITE_WOOL);
        // Little pennants under the lower platform, over the water.
        for (int x = -9; x <= -8; x++) set(s, x, 4, 11, leaf(x == -9 ? Blocks.BAMBOO_TRAPDOOR : Blocks.WARPED_TRAPDOOR, Direction.NORTH).setValue(BlockStateProperties.HALF, Half.TOP));
    }
}
