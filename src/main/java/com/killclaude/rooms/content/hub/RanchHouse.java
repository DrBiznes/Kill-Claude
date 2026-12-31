package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The ranch house on its knoll north-east of the barn: a log ground floor, a white upper floor under a green copper roof with two
 * dormers, a porch round the south and west sides, a stone chimney, and steps down to the meadow. Both floors are furnished.
 */
final class RanchHouse {
    private RanchHouse() {}

    private static final int CX = RanchLand.CX, CZ = RanchLand.CZ, G = RanchLand.G;
    private static final int X0 = CX + 17, X1 = CX + 33, Z0 = CZ - 40, Z1 = CZ - 30;
    /** The floor you walk on, the floor upstairs, and where the roof starts. */
    private static final int H = RanchLand.KNOLL, UP = H + 5, EAVE = H + 9;
    /** The ridge runs along x over this z. */
    private static final int RIDGE = CZ - 35;
    /** The front door's left edge, and the porch's outer edges. */
    private static final int DOOR = X0 + 7, FRONT = Z1 + 4, WEST = X0 - 3;

    private static final Mix STONE = Mix.patches(Blocks.STONE_BRICKS, 4, Blocks.COBBLESTONE, 3, Blocks.ANDESITE, 2, Blocks.MOSSY_COBBLESTONE, 1);
    private static final Block ROOF = Blocks.WAXED_OXIDIZED_CUT_COPPER, TILE = Blocks.WAXED_OXIDIZED_CUT_COPPER_STAIRS, TILE_SLAB = Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB;
    private static final BlockState FRAME = Blocks.DARK_OAK_LOG.defaultBlockState(), WHITE = Blocks.CALCITE.defaultBlockState();

    static void build(Sculpt s) {
        base(s);
        walls(s);
        roof(s);
        dormer(s, X0 + 3);
        dormer(s, X0 + 11);
        porch(s);
        chimney(s);
        inside(s);
        upstairs(s);
        steps(s);
    }

    private static void base(Sculpt s) {
        for (int x = X0; x <= X1; x++) for (int z = Z0; z <= Z1; z++) {
            s.box(x, G - 1, z, x, H - 1, z, STONE);
            s.set(x, H, z, Blocks.SPRUCE_PLANKS);
            s.clear(x, H + 1, z, x, roofY(z) - 1, z);
        }
    }

    private static int roofY(int z) {
        return EAVE + 6 - Math.abs(z - RIDGE);
    }

    private static void walls(Sculpt s) {
        for (int x = X0; x <= X1; x++) for (int z = Z0; z <= Z1; z++) {
            boolean ex = x == X0 || x == X1, ez = z == Z0 || z == Z1;
            if (!ex && !ez) continue;
            boolean corner = ex && ez;
            int along = ez ? x - X0 : z - Z0;
            boolean post = corner || (ez ? along == 4 || along == 6 || along == 10 || along == 12 : along == 5);
            Direction.Axis axis = ez ? Direction.Axis.X : Direction.Axis.Z;
            for (int y = H + 1; y < UP; y++) {
                if (post) s.set(x, y, z, FRAME);
                else s.set(x, y, z, ((y - H) % 2 == 0 ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.SPRUCE_LOG).defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
            }
            s.set(x, UP, z, corner ? FRAME : Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
            for (int y = UP + 1; y < EAVE; y++) s.set(x, y, z, post ? FRAME : WHITE);
            s.set(x, EAVE, z, corner ? FRAME : Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
            // The gable ends.
            for (int y = EAVE + 1; y < roofY(z); y++) s.set(x, y, z, z == RIDGE ? FRAME : WHITE);
        }
        // Windows, on both floors.
        for (int z : new int[] {Z0, Z1}) {
            for (int at : new int[] {1, 13}) window(s, X0 + at, H + 2, z, 3, z == Z0 ? Direction.NORTH : Direction.SOUTH);
            for (int at : new int[] {1, 7, 13}) window(s, X0 + at, UP + 2, z, 3, z == Z0 ? Direction.NORTH : Direction.SOUTH);
        }
        for (int x : new int[] {X0, X1}) {
            Direction out = x == X0 ? Direction.WEST : Direction.EAST;
            for (int at : new int[] {2, 7}) {
                if (x == X1 && at == 2) continue;
                side(s, x, H + 2, Z0 + at, out);
                side(s, x, UP + 2, Z0 + at, out);
            }
            // A window in the peak.
            s.box(x, EAVE + 2, RIDGE - 1, x, EAVE + 3, RIDGE + 1, Blocks.GLASS_PANE);
            s.set(x, EAVE + 4, RIDGE, Blocks.GLASS_PANE);
        }
        // The front door, wide open.
        s.clear(DOOR, H + 1, Z1, DOOR + 2, H + 3, Z1);
        s.box(DOOR, UP - 1, Z1, DOOR + 2, UP - 1, Z1, FRAME.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
    }

    /** A window along x, with shutters and, upstairs, a box of flowers. */
    private static void window(Sculpt s, int x, int y, int z, int wide, Direction out) {
        s.box(x, y, z, x + wide - 1, y + 1, z, Blocks.GLASS_PANE);
        int oz = z + out.getStepZ();
        for (int dx : new int[] {-1, wide}) for (int dy = 0; dy <= 1; dy++) s.set(x + dx, y + dy, oz, facing(Blocks.DARK_OAK_TRAPDOOR, out).setValue(BlockStateProperties.OPEN, true));
        if (y < UP) return;
        for (int dx = 0; dx < wide; dx++) {
            s.set(x + dx, y - 1, oz, stairs(Blocks.SPRUCE_STAIRS, out.getOpposite(), true));
            s.set(x + dx, y, oz, dx == 1 ? Blocks.POTTED_RED_TULIP : Blocks.POTTED_OXEYE_DAISY);
        }
    }

    private static void side(Sculpt s, int x, int y, int z, Direction out) {
        s.box(x, y, z, x, y + 1, z + 1, Blocks.GLASS_PANE);
        int ox = x + out.getStepX();
        for (int dz : new int[] {-1, 2}) for (int dy = 0; dy <= 1; dy++) s.set(ox, y + dy, z + dz, facing(Blocks.DARK_OAK_TRAPDOOR, out).setValue(BlockStateProperties.OPEN, true));
    }

    private static void roof(Sculpt s) {
        for (int x = X0 - 1; x <= X1 + 1; x++) for (int z = Z0 - 1; z <= Z1 + 1; z++) {
            int y = roofY(z);
            if (z == RIDGE) {
                s.set(x, y, z, ROOF);
                s.set(x, y + 1, z, slab(TILE_SLAB, false));
            } else s.set(x, y, z, stairs(TILE, z < RIDGE ? Direction.SOUTH : Direction.NORTH, false));
            if (x > X0 && x < X1 && z > Z0 && z < Z1) s.set(x, y - 1, z, Blocks.SPRUCE_PLANKS);
        }
    }

    private static void dormer(Sculpt s, int x) {
        int z = Z1;
        for (int dz = 0; dz >= -3; dz--) {
            for (int dx = 0; dx <= 2; dx++) {
                int py = EAVE + 1;
                s.clear(x + dx, py, z + dz, x + dx, EAVE + 3, z + dz);
            }
            for (int dx : new int[] {-1, 3}) for (int y = roofY(z + dz) + 1; y <= EAVE + 2; y++) s.set(x + dx, y, z + dz, WHITE);
        }
        // Its face.
        s.box(x, EAVE + 1, z, x + 2, EAVE + 3, z, WHITE);
        s.box(x, EAVE + 2, z, x + 2, EAVE + 2, z, Blocks.GLASS_PANE);
        for (int dz = 1; dz >= -4; dz--) {
            for (int dx = -1; dx <= 3; dx++) {
                int rise = dx == -1 || dx == 3 ? 0 : dx == 1 ? 2 : 1, y = EAVE + 3 + rise;
                if (y <= roofY(z + dz) && dz < 0) continue;
                if (dx == 1) s.set(x + dx, y, z + dz, slab(TILE_SLAB, false));
                else s.set(x + dx, y, z + dz, stairs(TILE, dx < 1 ? Direction.EAST : Direction.WEST, false));
                if (dz == 0 && dx >= 0 && dx <= 2) for (int under = EAVE + 4; under < y; under++) s.set(x + dx, under, z, WHITE);
            }
        }
    }

    private static void porch(Sculpt s) {
        for (int x = WEST; x <= X1; x++) for (int z = Z0; z <= FRONT; z++) {
            if (x >= X0 && z <= Z1) continue;
            for (int y = G; y < H; y++) if (x == WEST || z == FRONT || x == X1) s.set(x, y, z, y == H - 1 ? Mix.of(Blocks.STRIPPED_SPRUCE_WOOD) : STONE);
            else s.set(x, y, z, Mix.of(Blocks.DIRT));
            s.set(x, H, z, Blocks.SPRUCE_PLANKS);
            s.clear(x, H + 1, z, x, H + 5, z);
            // The roof over it, falling away from the wall.
            int out = Math.max(z - Z1, X0 - x);
            if (out <= 0) continue;
            BlockState tile = out == 1 ? slab(TILE_SLAB, true) : out == 2 ? slab(TILE_SLAB, false) : out == 3 ? slab(TILE_SLAB, true) : slab(TILE_SLAB, false);
            s.set(x, out <= 2 ? H + 5 : H + 4, z, tile);
        }
        // Posts and rails along the outer edge.
        for (int x : new int[] {WEST, WEST + 4, DOOR - 2, DOOR + 4, X1 - 3, X1}) post(s, x, FRONT);
        for (int z : new int[] {Z0, Z0 + 5, Z1 - 1}) post(s, WEST, z);
        for (int x = WEST; x <= X1; x++) if (x < DOOR - 1 || x > DOOR + 3) rail(s, x, FRONT);
        for (int z = Z0; z < FRONT; z++) rail(s, WEST, z);
        for (int x = WEST; x < X0; x++) rail(s, x, Z0);
        // Somewhere to sit and watch them play.
        for (int x : new int[] {X0 + 2, X0 + 3}) s.set(x, H + 1, Z1 + 1, stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH, false));
        s.set(X0 + 1, H + 1, Z1 + 1, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        s.set(X0 + 1, H + 2, Z1 + 1, Blocks.LANTERN);
        s.set(X1 - 2, H + 1, Z1 + 1, Blocks.FLOWER_POT);
        s.set(X1 - 1, H + 1, Z1 + 1, facing(Blocks.BARREL, Direction.SOUTH));
        for (int z : new int[] {Z0 + 2, Z0 + 3}) s.set(WEST + 1, H + 1, z, stairs(Blocks.SPRUCE_STAIRS, Direction.EAST, false));
        for (int x : new int[] {DOOR - 2, DOOR + 4}) s.set(x, H + 3, Z1 + 3, Lodge.HANGING);
        for (int x : new int[] {X0 + 1, X1 - 1}) s.set(x, H + 3, Z1 + 2, Lodge.HANGING);
    }

    private static void post(Sculpt s, int x, int z) {
        s.box(x, H + 1, z, x, H + 3, z, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState());
    }

    private static void rail(Sculpt s, int x, int z) {
        if (s.v.isAir(x, H + 1, z)) s.set(x, H + 1, z, Blocks.SPRUCE_FENCE);
    }

    /** Down off the porch to the meadow. */
    private static void steps(Sculpt s) {
        for (int k = 0; k < 5; k++) {
            int z = FRONT + 1 + k, y = H - k;
            for (int x = DOOR - 1; x <= DOOR + 3; x++) {
                s.clear(x, y + 1, z, x, y + 5, z);
                s.box(x, G - 1, z, x, y - 1, z, STONE);
                s.set(x, y, z, stairs(Blocks.STONE_BRICK_STAIRS, Direction.NORTH, false));
            }
            for (int x : new int[] {DOOR - 2, DOOR + 4}) {
                s.box(x, G - 1, z, x, y, z, STONE);
                s.set(x, y + 1, z, k % 2 == 0 ? Blocks.COBBLESTONE_WALL : Blocks.STONE_BRICK_WALL);
                if (k == 0 || k == 4) s.set(x, y + 2, z, Blocks.LANTERN);
            }
        }
    }

    private static void chimney(Sculpt s) {
        int x = X1 + 1, z = RIDGE - 1;
        s.box(x, G - 2, z - 1, x + 1, EAVE - 2, z + 3, STONE);
        s.box(x, EAVE - 1, z, x + 1, EAVE + 9, z + 2, STONE);
        for (int dx = 0; dx <= 1; dx++) for (int dz = 0; dz <= 2; dz++) s.set(x + dx, EAVE + 10, z + dz, slab(Blocks.STONE_BRICK_SLAB, false));
        s.set(x, EAVE + 10, z + 1, Blocks.CAMPFIRE);
    }

    private static void inside(Sculpt s) {
        // The hearth, in the east wall.
        s.box(X1, H + 1, RIDGE - 2, X1, UP - 1, RIDGE + 2, STONE);
        s.box(X1, H + 1, RIDGE, X1, H + 2, RIDGE + 1, Sculpt.AIR);
        s.set(X1, H + 1, RIDGE, Blocks.CAMPFIRE.defaultBlockState());
        s.set(X1, H + 1, RIDGE + 1, Blocks.CAMPFIRE.defaultBlockState());
        for (int z = RIDGE - 1; z <= RIDGE + 2; z++) s.set(X1 - 1, H + 3, z, slab(Blocks.SPRUCE_SLAB, true));
        s.set(X1 - 1, H + 4, RIDGE - 1, Blocks.FLOWER_POT);
        s.set(X1 - 1, H + 4, RIDGE + 2, Blocks.LANTERN);
        // A rug before it, a sofa and two armchairs.
        for (int x = X1 - 7; x <= X1 - 2; x++) for (int z = RIDGE - 2; z <= RIDGE + 3; z++) {
            boolean edge = x == X1 - 7 || x == X1 - 2 || z == RIDGE - 2 || z == RIDGE + 3;
            s.set(x, H + 1, z, edge ? Blocks.RED_CARPET : Math.floorMod(x + z, 2) == 0 ? Blocks.ORANGE_CARPET : Blocks.WHITE_CARPET);
        }
        for (int z = RIDGE - 1; z <= RIDGE + 2; z++) s.set(X1 - 5, H + 1, z, stairs(Blocks.DARK_OAK_STAIRS, Direction.WEST, false));
        s.set(X1 - 3, H + 1, RIDGE - 2, stairs(Blocks.DARK_OAK_STAIRS, Direction.NORTH, false));
        s.set(X1 - 3, H + 1, RIDGE + 3, stairs(Blocks.DARK_OAK_STAIRS, Direction.SOUTH, false));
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
        // Books along the north wall.
        for (int x = X1 - 5; x <= X1 - 1; x++) {
            s.set(x, H + 1, Z0 + 1, Blocks.BOOKSHELF);
            if (x % 2 == 0) s.set(x, H + 2, Z0 + 1, Blocks.BOOKSHELF);
            else s.set(x, H + 2, Z0 + 1, Blocks.FLOWER_POT);
        }
        for (int[] l : new int[][] {{X0 + 4, RIDGE + 1}, {X1 - 4, RIDGE}, {X0 + 2, Z0 + 2}, {DOOR + 1, Z1 - 2}, {X1 - 7, Z0 + 2}, {X1 - 2, Z1 - 2}, {X0 + 2, Z1 - 2}, {X1 - 8, RIDGE}}) s.set(l[0], UP - 1, l[1], Lodge.HANGING);
        // Lanterns on the sills, for the corners.
        for (int[] l : new int[][] {{X1 - 1, Z1 - 1}, {X0 + 1, Z1 - 1}}) {
            s.set(l[0], H + 1, l[1], facing(Blocks.BARREL, Direction.UP));
            s.set(l[0], H + 2, l[1], Blocks.LANTERN);
        }
    }

    private static void upstairs(Sculpt s) {
        for (int x = X0 + 1; x < X1; x++) for (int z = Z0 + 1; z < Z1; z++) s.set(x, UP, z, Blocks.SPRUCE_PLANKS);
        // The stair, along the north wall, climbing west.
        for (int i = 0; i < 5; i++) {
            int x = X0 + 9 - i, y = H + 1 + i;
            for (int z = Z0 + 1; z <= Z0 + 2; z++) {
                s.clear(x, y + 1, z, x, UP + 2, z);
                if (y < UP) s.set(x, UP, z, Sculpt.AIR);
                s.box(x, H + 1, z, x, y - 1, z, Blocks.SPRUCE_PLANKS);
                s.set(x, y, z, stairs(Blocks.SPRUCE_STAIRS, Direction.WEST, false));
            }
        }
        for (int x = X0 + 6; x <= X0 + 10; x++) s.set(x, UP + 1, Z0 + 3, Blocks.SPRUCE_FENCE);
        for (int z = Z0 + 1; z <= Z0 + 3; z++) s.set(X0 + 10, UP + 1, z, Blocks.SPRUCE_FENCE);
        // Two beds at the east end, a desk at the west, books between.
        for (int z : new int[] {Z0 + 2, Z1 - 2}) {
            s.set(X1 - 1, UP + 1, z, Blocks.WHITE_WOOL);
            for (int x = X1 - 3; x <= X1 - 2; x++) s.set(x, UP + 1, z, z < RIDGE ? Blocks.RED_WOOL : Blocks.BLUE_WOOL);
            s.set(X1 - 1, UP + 1, z + 1, facing(Blocks.BARREL, Direction.WEST));
            s.set(X1 - 1, UP + 2, z + 1, Blocks.LANTERN);
        }
        for (int x = X1 - 8; x <= X1 - 2; x++) for (int z = RIDGE - 1; z <= RIDGE + 1; z++) s.set(x, UP + 1, z, z == RIDGE ? Blocks.ORANGE_CARPET : Blocks.RED_CARPET);
        s.set(X0 + 1, UP + 1, RIDGE, stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH, true));
        s.set(X0 + 1, UP + 1, RIDGE + 1, stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH, true));
        s.set(X0 + 2, UP + 1, RIDGE, stairs(Blocks.SPRUCE_STAIRS, Direction.EAST, false));
        s.set(X0 + 1, UP + 2, RIDGE, Blocks.LANTERN);
        for (int x = X0 + 1; x <= X0 + 3; x++) s.set(x, UP + 1, Z1 - 1, Blocks.BOOKSHELF);
        s.set(X0 + 2, UP + 2, Z1 - 1, Blocks.FLOWER_POT);
        for (int x : new int[] {X0 + 4, X1 - 4}) Lodge.hang(s, x, roofY(RIDGE) - 2, RIDGE, 2);
    }
}
