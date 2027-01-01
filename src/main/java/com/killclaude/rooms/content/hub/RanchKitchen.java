package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.sculpt.Sculpt;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;

/**
 * The kitchen of the ranch house, in its north-west corner downstairs with the long table: a farmhouse corner, then a brick range with a
 * dresser, then a feast kitchen in copper. The house is built with level 1, {@code ranch/RanchLook} paints the others. It keeps to its
 * spot in {@link RanchSites}. Places here are counted from the house's north-west corner and its floor.
 */
public final class RanchKitchen {
    private RanchKitchen() {}

    private static final int X0 = RanchHouse.X0, Z0 = RanchHouse.Z0, H = RanchHouse.H;
    /** The row of the long table, between its two benches. */
    private static final int TABLE = 6;

    /**
     * Unseen blocks where the stove's model and its pot stand: a click on any of them opens the kitchen's screen, at every level. The first is
     * where one cooks: the block under the pot.
     */
    public static final List<BlockPos> STOVE = List.of(at(3, 1, 1), at(2, 1, 1), at(3, 2, 1), at(2, 2, 1));
    /** The floor under the middle of the stove's model, far enough from the wall for the widest one's back. */
    public static final Vec3 STOVE_FLOOR = new Vec3(X0 + 3, H + 1, Z0 + 1 + 8.6 / 16);
    /** On the long table: where the player's own meal and their pet's treat stand while they wait. Nothing is built there. */
    public static final Vec3 MEAL = new Vec3(X0 + 4.5, H + 2, Z0 + TABLE + 0.5), TREAT = new Vec3(X0 + 5.5, H + 2, Z0 + TABLE + 0.5);

    /** On the porch just west of the front door: the floor under the middle of the harvest basket. */
    public static final Vec3 BASKET = new Vec3(X0 + 5.5, H + 1, RanchHouse.Z1 + 1.5);

    /** Level 1: a cobbled stove under the window, barrels, a basin, herbs to dry and the bare table. */
    static void build(Sculpt s) {
        table(s, Blocks.SPRUCE_SLAB, Blocks.SPRUCE_STAIRS);
        for (int x : new int[] {3, 6}) set(s, x, 1, TABLE, Blocks.SPRUCE_FENCE);
        set(s, 3, 2, TABLE, Blocks.LANTERN);

        stove(s);
        set(s, 1, 1, 1, facing(Blocks.BARREL, Direction.UP));
        set(s, 1, 2, 1, Blocks.POTTED_DEAD_BUSH);
        set(s, 1, 1, 2, water());
        set(s, 1, 1, 3, facing(Blocks.BARREL, Direction.EAST));
        set(s, 4, 1, 1, facing(Blocks.BARREL, Direction.SOUTH));
        set(s, 4, 2, 1, candles(1));
        // Firewood.
        set(s, 4, 1, 2, Blocks.SPRUCE_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        set(s, 1, 3, 4, facing(Blocks.DARK_OAK_TRAPDOOR, Direction.EAST));
        for (int[] herb : new int[][] {{1, 1}, {1, 3}, {2, 3}, {4, 2}}) set(s, herb[0], 4, herb[1], Blocks.HANGING_ROOTS);
    }

    /** Levels 2 and 3, on the spot as the house has it. */
    public static void paint(Sculpt s, RanchSites.Spot spot, int level) {
        BoundingBox box = spot.box();
        for (int x = box.minX(); x <= box.maxX(); x++) for (int y = box.minY(); y <= box.maxY(); y++) for (int z = box.minZ(); z <= box.maxZ(); z++) {
            if (spot.has(x, y, z)) s.set(x, y, z, Sculpt.AIR);
        }
        if (level == 2) proper(s);
        else feast(s);
    }

    private static void proper(Sculpt s) {
        range(s, Blocks.BRICKS, Blocks.BRICK_STAIRS, Blocks.BRICK_WALL);
        stove(s);
        set(s, 1, 3, 2, Lodge.HANGING);

        // Counters with stone tops, and the basin.
        set(s, 1, 1, 2, water());
        counter(s, 1, 3, Blocks.POLISHED_ANDESITE_STAIRS, Direction.WEST);
        counter(s, 4, 2, Blocks.POLISHED_ANDESITE_STAIRS, Direction.EAST);
        set(s, 1, 2, 3, candles(2));
        set(s, 4, 2, 2, Blocks.POTTED_FERN);
        // Pans on their chains.
        for (int x : new int[] {1, 3}) hung(s, x, 3, pan(Blocks.WAXED_EXPOSED_COPPER_TRAPDOOR));

        // The dresser along the west wall: jars and plates.
        for (int z = 4; z <= 7; z++) {
            if (z == 5 || z == 6) counter(s, 1, z, Blocks.POLISHED_ANDESITE_STAIRS, Direction.WEST);
            else set(s, 1, 1, z, facing(Blocks.BARREL, Direction.EAST));
        }
        set(s, 1, 2, 4, Blocks.DECORATED_POT);
        set(s, 1, 2, 5, Blocks.BIRCH_PRESSURE_PLATE);
        set(s, 1, 2, 6, Blocks.BREWING_STAND);
        set(s, 1, 2, 7, Blocks.POTTED_OXEYE_DAISY);
        for (int z = 4; z <= 6; z++) set(s, 1, 3, z, slab(Blocks.SPRUCE_SLAB, true));
        set(s, 1, 4, 4, Blocks.POTTED_BLUE_ORCHID);
        set(s, 1, 4, 5, candles(3));
        set(s, 1, 4, 6, Blocks.POTTED_DANDELION);

        // And shelves on the side of the stair, which one sees from the door.
        for (int x = 5; x <= 6; x++) {
            set(s, x, 1, 3, facing(Blocks.BARREL, Direction.SOUTH));
            set(s, x, 3, 3, slab(Blocks.SPRUCE_SLAB, true));
        }
        set(s, 5, 2, 3, Blocks.HEAVY_WEIGHTED_PRESSURE_PLATE);
        set(s, 6, 2, 3, Blocks.POTTED_RED_TULIP);
        set(s, 5, 4, 3, candles(2));
        set(s, 6, 4, 3, Blocks.POTTED_ALLIUM);

        // A table of pale birch, and flowers.
        table(s, Blocks.BIRCH_SLAB, Blocks.SPRUCE_STAIRS);
        for (int x : new int[] {3, 6}) set(s, x, 1, TABLE, Blocks.SPRUCE_FENCE);
        set(s, 3, 2, TABLE, Blocks.POTTED_POPPY);
        set(s, 6, 2, TABLE, Blocks.LANTERN);
        set(s, 4, 4, TABLE, Lodge.HANGING);
    }

    private static void feast(Sculpt s) {
        range(s, Blocks.BRICKS, Blocks.WAXED_CUT_COPPER_STAIRS, Blocks.BRICK_WALL);
        for (int x = 1; x <= 4; x++) set(s, x, 4, 1, Blocks.WAXED_COPPER_BLOCK);
        stove(s);
        set(s, 1, 3, 2, Lodge.HANGING);
        // Tiles beside the fires.
        for (int y = 2; y <= 3; y++) set(s, 4, y, 1, Blocks.WAXED_CHISELED_COPPER);

        set(s, 1, 1, 2, water());
        counter(s, 1, 3, Blocks.WAXED_CUT_COPPER_STAIRS, Direction.WEST);
        counter(s, 4, 2, Blocks.WAXED_CUT_COPPER_STAIRS, Direction.EAST);
        set(s, 1, 2, 3, Blocks.CAKE);
        set(s, 4, 2, 2, Blocks.POTTED_RED_MUSHROOM);
        for (int x : new int[] {1, 3}) hung(s, x, 3, pan(Blocks.WAXED_COPPER_TRAPDOOR));

        // The pantry, full to the ceiling.
        set(s, 1, 1, 4, facing(Blocks.BARREL, Direction.EAST));
        set(s, 1, 2, 4, Blocks.PUMPKIN);
        set(s, 1, 1, 5, facing(Blocks.BARREL, Direction.EAST));
        set(s, 1, 2, 5, Blocks.MELON);
        set(s, 1, 1, 6, Blocks.HAY_BLOCK);
        set(s, 1, 2, 6, facing(Blocks.BARREL, Direction.EAST));
        set(s, 1, 1, 7, facing(Blocks.BARREL, Direction.UP));
        set(s, 1, 2, 7, Blocks.POTTED_FLOWERING_AZALEA);
        for (int z = 4; z <= 6; z++) set(s, 1, 3, z, slab(Blocks.DARK_OAK_SLAB, true));
        set(s, 1, 4, 4, Blocks.POTTED_CORNFLOWER);
        set(s, 1, 4, 5, Blocks.PUMPKIN);
        set(s, 1, 4, 6, candles(4));

        // Against the stair, facing the door: fruit and pie on a copper counter before a tiled wall, banners over it.
        for (int x = 5; x <= 6; x++) counter(s, x, 3, Blocks.WAXED_CUT_COPPER_STAIRS, Direction.NORTH);
        set(s, 5, 2, 3, Blocks.CAKE);
        set(s, 6, 2, 3, Blocks.POTTED_RED_MUSHROOM);
        for (int x = 5; x <= 6; x++) set(s, x, 4, 3, facing(Blocks.RED_WALL_BANNER, Direction.SOUTH));

        // The feast table under its chandelier: four lanterns, the outer two on long chains.
        table(s, Blocks.MANGROVE_SLAB, Blocks.DARK_OAK_STAIRS);
        for (int x : new int[] {3, 6}) {
            set(s, x, 1, TABLE, Blocks.DARK_OAK_FENCE);
            set(s, x, 2, TABLE, candles(3));
            hung(s, x, TABLE, Lodge.HANGING);
        }
        for (int x = 4; x <= 5; x++) set(s, x, 4, TABLE, Lodge.HANGING);
    }

    /** A range under the window: a chimney beside it, a thin post on its other side and a hood over both. */
    private static void range(Sculpt s, Block wall, Block hood, Block post) {
        set(s, 1, 1, 1, wall);
        for (int y = 1; y <= 4; y++) set(s, 4, y, 1, wall);
        for (int y = 2; y <= 3; y++) set(s, 1, y, 1, post);
        for (int x = 1; x <= 3; x++) set(s, x, 4, 1, wall);
        for (int x = 1; x <= 4; x++) set(s, x, 4, 2, stairs(hood, Direction.NORTH, true));
    }

    private static void table(Sculpt s, Block top, Block bench) {
        for (int x = 3; x <= 6; x++) {
            set(s, x, 1, TABLE, slab(top, true));
            set(s, x, 1, TABLE - 1, stairs(bench, Direction.NORTH, false));
            set(s, x, 1, TABLE + 1, stairs(bench, Direction.SOUTH, false));
        }
    }

    private static void counter(Sculpt s, int x, int z, Block stair, Direction wall) {
        set(s, x, 1, z, stairs(stair, wall, true));
    }

    private static void stove(Sculpt s) {
        for (BlockPos one : STOVE) s.set(one.getX(), one.getY(), one.getZ(), Blocks.BARRIER);
    }

    /** Where the pot stands on the stove of that level: over its eastern hob. */
    public static Vec3 potAt(int level) {
        return STOVE_FLOOR.add((level == 1 ? 4.5 : 9) / 16, 1.25, 3.0 / 16);
    }

    /** Over one's head, on a chain from the ceiling. */
    private static void hung(Sculpt s, int x, int z, BlockState what) {
        set(s, x, 4, z, Blocks.CHAIN);
        set(s, x, 3, z, what);
    }

    private static BlockState pan(Block of) {
        return of.defaultBlockState().setValue(BlockStateProperties.HALF, Half.TOP);
    }

    private static BlockState water() {
        return Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3);
    }

    private static BlockState candles(int how) {
        return Blocks.CANDLE.defaultBlockState().setValue(CandleBlock.CANDLES, how).setValue(BlockStateProperties.LIT, true);
    }

    private static BlockPos at(int x, int y, int z) {
        return new BlockPos(X0 + x, H + y, Z0 + z);
    }

    private static void set(Sculpt s, int x, int y, int z, BlockState state) {
        s.set(X0 + x, H + y, Z0 + z, state);
    }

    private static void set(Sculpt s, int x, int y, int z, Block block) {
        s.set(X0 + x, H + y, Z0 + z, block);
    }
}
