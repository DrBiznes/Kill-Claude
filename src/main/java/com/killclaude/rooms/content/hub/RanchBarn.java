package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * The big red barn on the east side of the meadow: a gambrel roof, white trim, a hayloft over the back half, stalls with hay beds,
 * a cupola with a weathervane, and the silo beside it. Its front, to the west, is the meadow's eastern wall.
 */
final class RanchBarn {
    private RanchBarn() {}

    private static final int CZ = RanchLand.CZ, G = RanchLand.G, F = G + 1;
    /** The front and the back wall, and the half width: the side walls stand at CZ ± this. */
    static final int X0 = RanchLand.CX + 19, X1 = RanchLand.CX + 35, HALF = 9;
    /** The loft's floor, and how far back it starts. */
    private static final int LOFT = F + 5, LOFT_FROM = X0 + 8;

    private static final Mix RED = Mix.patches(Blocks.MANGROVE_PLANKS, 7, Blocks.STRIPPED_MANGROVE_WOOD, 1);
    private static final Mix STONE = Mix.patches(Blocks.STONE_BRICKS, 5, Blocks.COBBLESTONE, 2, Blocks.ANDESITE, 2);
    private static final BlockState WHITE = Blocks.SMOOTH_QUARTZ.defaultBlockState();
    private static final Block TILE = Blocks.DEEPSLATE_TILE_STAIRS, TILE_SLAB = Blocks.DEEPSLATE_TILE_SLAB;

    /** The roof's lowest and highest block, by the distance from the ridge: steep below, shallow above. */
    private static final int[] LOW = {15, 14, 14, 13, 13, 12, 12, 11, 9, 7, 6};
    private static final int[] HIGH = {15, 14, 14, 13, 13, 12, 12, 11, 10, 8, 6};

    static void build(Sculpt s, boolean before) {
        floor(s);
        walls(s);
        front(s);
        back(s);
        roof(s);
        lining(s);
        cupola(s);
        loft(s);
        stalls(s);
        lights(s);
        yard(s, before);
        silo(s);
    }

    /** How high the inside reaches under the roof, at this z. */
    private static int under(int z) {
        return F + LOW[Math.min(10, Math.abs(z - CZ))] - 1;
    }

    private static void floor(Sculpt s) {
        for (int x = X0; x <= X1; x++) for (int z = CZ - HALF; z <= CZ + HALF; z++) {
            s.box(x, G - 2, z, x, G - 1, z, STONE);
            boolean aisle = Math.abs(z - CZ) <= 2;
            s.set(x, G, z, aisle ? Mix.of(Blocks.SPRUCE_PLANKS) : Mix.patches(Blocks.COARSE_DIRT, 4, Blocks.PACKED_MUD, 3, Blocks.ROOTED_DIRT, 1));
            s.clear(x, F, z, x, under(z), z);
        }
    }

    private static void walls(Sculpt s) {
        for (int side : new int[] {-1, 1}) {
            int z = CZ + side * HALF;
            for (int x = X0; x <= X1; x++) {
                int along = x - X0;
                s.set(x, F, z, STONE);
                s.box(x, F + 1, z, x, F + 5, z, RED);
                s.set(x, F + 6, z, WHITE);
                if (along % 4 == 0) s.box(x, F + 1, z, x, F + 5, z, Blocks.STRIPPED_MANGROVE_LOG.defaultBlockState());
                else if (along % 4 == 2 || along % 4 == 1) {
                    // Two-wide windows with a white sill and lintel.
                    s.box(x, F + 2, z, x, F + 3, z, Blocks.GLASS_PANE);
                    Direction out = side < 0 ? Direction.NORTH : Direction.SOUTH;
                    s.set(x, F + 1, z + side, stairs(Blocks.SMOOTH_QUARTZ_STAIRS, out.getOpposite(), true));
                    s.set(x, F + 4, z, WHITE);
                }
            }
            // Corners in white, from the ground to the eave.
            for (int x : new int[] {X0, X1}) s.box(x, F, z, x, F + 6, z, WHITE);
        }
    }

    /** White boards in a cross, as barn doors are painted: {@code a} across from 0 to 4, {@code b} up from 0 to 4. */
    private static boolean cross(int a, int b) {
        return a == b || a + b == 4;
    }

    private static void front(Sculpt s) {
        // The gable end, up to the roof, with its door open wide.
        for (int z = CZ - HALF; z <= CZ + HALF; z++) {
            int d = Math.abs(z - CZ);
            for (int y = F; y <= under(z); y++) s.set(X0, y, z, y == F ? STONE.at(X0, y, z, s.seed, 0) : RED.at(X0, y, z, s.seed, 0));
            s.set(X0, F + 6, z, WHITE);
            if (d <= 2) s.clear(X0, F, z, X0, F + 4, z);
        }
        for (int side : new int[] {-1, 1}) {
            s.box(X0, F, CZ + side * 3, X0, F + 5, CZ + side * 3, WHITE);
            // The door leaf, swung back against the wall: red with a white cross.
            for (int k = 0; k <= 4; k++) for (int n = 0; n <= 4; n++) {
                int z = CZ + side * (4 + n);
                s.set(X0 - 1, F + k, z, cross(n, k) ? WHITE : RED.at(X0 - 1, F + k, z, s.seed, 0));
            }
            s.box(X0 - 1, F + 5, CZ + side * 3, X0 - 1, F + 5, CZ + side * 8, slab(Blocks.SPRUCE_SLAB, false));
        }
        s.box(X0, F + 5, CZ - 2, X0, F + 5, CZ + 2, WHITE);
        for (int side : new int[] {-1, 1}) s.set(X0, F + 4, CZ + side * 2, stairs(Blocks.SMOOTH_QUARTZ_STAIRS, side < 0 ? Direction.NORTH : Direction.SOUTH, true));
        // The hayloft's door, open, with hay ready to be swung down.
        s.clear(X0, F + 7, CZ - 1, X0, F + 9, CZ + 1);
        for (int side : new int[] {-1, 1}) s.box(X0, F + 7, CZ + side * 2, X0, F + 10, CZ + side * 2, WHITE);
        s.box(X0, F + 10, CZ - 1, X0, F + 10, CZ + 1, WHITE);
        s.box(X0, F + 6, CZ - 2, X0, F + 6, CZ + 2, WHITE);
        // Round window in the peak, and the beam the hay goes up on.
        s.box(X0, F + 12, CZ - 1, X0, F + 12, CZ + 1, Blocks.GLASS_PANE);
        for (int side : new int[] {-1, 1}) s.set(X0, F + 12, CZ + side * 2, WHITE);
        s.box(X0, F + 13, CZ - 1, X0, F + 13, CZ + 1, WHITE);
        s.box(X0 - 2, F + 11, CZ, X0, F + 11, CZ, Lodge.POST.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        s.set(X0 - 2, F + 10, CZ, Blocks.CHAIN);
        s.set(X0 - 2, F + 9, CZ, Blocks.CHAIN);
        s.set(X0 - 2, F + 8, CZ, Lodge.HANGING);
    }

    private static void back(Sculpt s) {
        for (int z = CZ - HALF; z <= CZ + HALF; z++) {
            for (int y = F; y <= under(z); y++) s.set(X1, y, z, y == F ? STONE.at(X1, y, z, s.seed, 0) : RED.at(X1, y, z, s.seed, 0));
            s.set(X1, F + 6, z, WHITE);
        }
        // A door to the paddock behind, with a cross on each side of it.
        s.clear(X1, F, CZ - 1, X1, F + 2, CZ + 1);
        for (int side : new int[] {-1, 1}) {
            s.box(X1, F, CZ + side * 2, X1, F + 3, CZ + side * 2, WHITE);
            for (int n = 0; n <= 4; n++) for (int k = 0; k <= 4; k++) if (cross(n, k)) s.set(X1 + 1, F + k, CZ + side * (3 + n), WHITE);
        }
        s.box(X1, F + 3, CZ - 1, X1, F + 3, CZ + 1, WHITE);
        s.box(X1, F + 9, CZ - 1, X1, F + 11, CZ + 1, Blocks.GLASS_PANE);
        for (int side : new int[] {-1, 1}) s.box(X1, F + 9, CZ + side * 2, X1, F + 11, CZ + side * 2, WHITE);
        s.box(X1, F + 12, CZ - 1, X1, F + 12, CZ + 1, WHITE);
    }

    /** Tiles over the whole length, one out past each gable, where a white board follows the shape. */
    private static void roof(Sculpt s) {
        for (int x = X0 - 1; x <= X1 + 1; x++) {
            boolean board = x == X0 - 1 || x == X1 + 1;
            Block stair = board ? Blocks.SMOOTH_QUARTZ_STAIRS : TILE, half = board ? Blocks.SMOOTH_QUARTZ_SLAB : TILE_SLAB;
            Block full = board ? Blocks.SMOOTH_QUARTZ : Blocks.DEEPSLATE_TILES;
            for (int d = 0; d <= 10; d++) {
                for (int side : d == 0 ? new int[] {0} : new int[] {-1, 1}) {
                    int z = CZ + side * d, y = F + HIGH[d];
                    Direction up = side < 0 ? Direction.SOUTH : Direction.NORTH;
                    if (d == 0) s.set(x, y, z, slab(half, false));
                    else if (d >= 8) {
                        s.set(x, y, z, stairs(stair, up, false));
                        if (d < 10) s.set(x, F + LOW[d], z, full);
                    } else if (d == 7) s.set(x, y, z, stairs(stair, up, false));
                    else s.set(x, y, z, slab(half, d % 2 == 1));
                }
            }
        }
    }

    /** Boards under the tiles, with a rafter now and then, so that from inside it is a wooden loft. */
    private static void lining(Sculpt s) {
        for (int x = X0 + 1; x < X1; x++) for (int d = 0; d <= 8; d++) for (int side : d == 0 ? new int[] {0} : new int[] {-1, 1}) {
            s.set(x, F + LOW[d] - 1, CZ + side * d, (x - X0) % 4 == 0 ? Blocks.STRIPPED_DARK_OAK_WOOD : Blocks.SPRUCE_PLANKS);
        }
    }

    /** A little house on the ridge with louvres, a copper cap and a weathervane. */
    private static void cupola(Sculpt s) {
        int x = X0 + 8, y = F + 15;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            s.box(x + dx, y - 1, CZ + dz, x + dx, y, CZ + dz, WHITE);
            boolean corner = dx != 0 && dz != 0;
            for (int k = 1; k <= 2; k++) {
                if (corner) s.set(x + dx, y + k, CZ + dz, WHITE);
                else if (dx != 0 || dz != 0) {
                    Direction out = dx != 0 ? dx < 0 ? Direction.WEST : Direction.EAST : dz < 0 ? Direction.NORTH : Direction.SOUTH;
                    s.set(x + dx, y + k, CZ + dz, facing(Blocks.DARK_OAK_TRAPDOOR, out).setValue(BlockStateProperties.OPEN, true));
                }
            }
        }
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            int ring = Math.max(Math.abs(dx), Math.abs(dz));
            if (ring == 2) s.set(x + dx, y + 3, CZ + dz, slab(Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB, false));
        }
        s.box(x - 1, y + 3, CZ - 1, x + 1, y + 3, CZ + 1, Blocks.WAXED_OXIDIZED_CUT_COPPER);
        s.set(x, y + 4, CZ, Blocks.WAXED_OXIDIZED_CUT_COPPER);
        for (Direction d : Direction.Plane.HORIZONTAL) s.set(x + d.getStepX(), y + 4, CZ + d.getStepZ(), stairs(Blocks.WAXED_OXIDIZED_CUT_COPPER_STAIRS, d.getOpposite(), false));
        s.set(x, y + 5, CZ, Blocks.SPRUCE_FENCE);
        s.set(x, y + 6, CZ, Blocks.LIGHTNING_ROD);
    }

    /** Hay upstairs, a rail at the front of it and a ladder by the north wall. */
    private static void loft(Sculpt s) {
        for (int x = LOFT_FROM; x < X1; x++) for (int z = CZ - HALF + 1; z < CZ + HALF; z++) s.set(x, LOFT, z, Blocks.SPRUCE_PLANKS);
        for (int z = CZ - HALF + 1; z < CZ + HALF; z++) {
            // The beam that carries it, and the rail over it.
            s.set(LOFT_FROM, LOFT, z, Blocks.STRIPPED_SPRUCE_WOOD);
            if (z != CZ - HALF + 2) s.set(LOFT_FROM, LOFT + 1, z, Blocks.SPRUCE_FENCE);
        }
        for (int z : new int[] {CZ - 3, CZ + 3}) s.box(LOFT_FROM, F, z, LOFT_FROM, LOFT, z, Lodge.POST);
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST);
        s.box(LOFT_FROM, F, CZ - HALF + 2, LOFT_FROM, LOFT - 1, CZ - HALF + 2, Lodge.POST);
        s.box(LOFT_FROM - 1, F, CZ - HALF + 2, LOFT_FROM - 1, LOFT, CZ - HALF + 2, ladder);
        s.set(LOFT_FROM, LOFT, CZ - HALF + 2, Blocks.STRIPPED_SPRUCE_WOOD);
        // Bales, stacked higher at the back.
        for (int x = LOFT_FROM + 2; x < X1; x++) for (int z = CZ - HALF + 2; z < CZ + HALF - 1; z++) {
            int high = x >= X1 - 2 ? 3 : x >= X1 - 4 ? 2 : 1;
            if (Math.abs(z - CZ) < 3 && x < X1 - 3 || s.roll(x, LOFT, z, 1430) > 0.62) continue;
            for (int k = 1; k <= high && LOFT + k < under(z) - 1; k++) {
                if (k > 1 && s.roll(x, LOFT + k, z, 1431) > 0.6) break;
                s.set(x, LOFT + k, z, Blocks.HAY_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, s.roll(x, LOFT + k, z, 1432) > 0.5 ? Direction.Axis.X : Direction.Axis.Z));
            }
        }
        // A sack barrel and a lantern to read by.
        s.set(LOFT_FROM + 1, LOFT + 1, CZ + 6, Blocks.BARREL);
        s.set(LOFT_FROM + 1, LOFT + 2, CZ + 6, Blocks.LANTERN);
    }

    /** Three stalls a side under the loft, their fronts open to the aisle. */
    private static void stalls(Sculpt s) {
        for (Vec3 bed : HubRanch.BEDS) {
            BlockPos at = BlockPos.containing(bed);
            s.set(at.getX(), G, at.getZ(), Blocks.HAY_BLOCK);
            s.set(at.getX(), F, at.getZ(), Math.floorMod(at.getX() / 2 + at.getZ(), 3) == 0 ? Blocks.ORANGE_CARPET : Blocks.WHITE_CARPET);
        }
        for (int side : new int[] {-1, 1}) {
            for (int x : new int[] {X1 - 4, X1 - 8}) {
                s.box(x, F, CZ + side * 3, x, F, CZ + side * (HALF - 1), Blocks.SPRUCE_FENCE);
                s.box(x, F, CZ + side * 3, x, LOFT - 1, CZ + side * 3, Lodge.POST);
                s.set(x, LOFT - 1, CZ + side * 2, stairs(Blocks.SPRUCE_STAIRS, side < 0 ? Direction.NORTH : Direction.SOUTH, true));
            }
            // A manger of hay at the back wall of each, and a lantern on the post.
            for (int row = 0; row < 3; row++) s.set(X1 - 1 - row * 4, F, CZ + side * (HALF - 1), Blocks.HAY_BLOCK);
        }
        // At the front, where no one sleeps: feed bins and saddles on rails.
        for (int side : new int[] {-1, 1}) {
            int z = CZ + side * (HALF - 1);
            s.box(X0 + 1, F, z, X0 + 2, F + 1, z, Blocks.HAY_BLOCK);
            s.set(X0 + 1, F + 2, z, Blocks.HAY_BLOCK);
            s.set(X0 + 3, F, z, Blocks.COMPOSTER);
            s.set(X0 + 4, F, z, facing(Blocks.BARREL, Direction.UP));
            for (int x = X0 + 5; x <= X0 + 6; x++) s.set(x, F, z - side, Blocks.SPRUCE_FENCE);
            s.set(X0 + 5, F + 1, z - side, Blocks.BROWN_CARPET);
        }
    }

    private static void lights(Sculpt s) {
        // Under the ridge, over the front half.
        for (int x : new int[] {X0 + 3, X0 + 6}) Lodge.hang(s, x, F + 13, CZ, 5);
        // Under the loft, down the aisle.
        for (int x = LOFT_FROM + 2; x < X1; x += 4) for (int side : new int[] {-2, 2}) s.set(x, LOFT - 1, CZ + side, Lodge.HANGING);
        for (int x : new int[] {X1 - 4, X1 - 8}) s.set(x, LOFT + 4, CZ, Lodge.HANGING);
        for (int x : new int[] {X1 - 4, X1 - 8}) s.box(x, LOFT + 5, CZ, x, F + 13, CZ, Blocks.CHAIN);
        // Outside, by the door.
        for (int side : new int[] {-1, 1}) s.set(X0 - 1, F + 6, CZ + side * 3, Blocks.LANTERN);
    }

    /** A trough by the door, one cup of it short, and a stack of hay outside. */
    private static void yard(Sculpt s, boolean before) {
        for (int i = 0; i < 3; i++) s.set(X0 - 1, F, CZ - 9 - i, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, before && i == 1 ? 1 : 3));
        // A pyramid of bales south of the barn, stacked by somebody who read about pyramids.
        for (int k = 0; k < 3; k++) s.box(X0 + 3 + k, F + k, CZ + HALF + 2, X0 + 7 - k, F + k, CZ + HALF + 3 - (k > 0 ? 1 : 0), Blocks.HAY_BLOCK);
        s.box(X0 + 10, F, CZ + HALF + 2, X0 + 11, F, CZ + HALF + 3, Blocks.HAY_BLOCK);
    }

    /** A tall round silo off the north wall, banded, with a copper dome. */
    private static void silo(Sculpt s) {
        double cx = X0 + 9.5, cz = CZ - HALF - 5.5, r = 3.6;
        int high = 19;
        Mix wall = Mix.patches(Blocks.CALCITE, 5, Blocks.DIORITE, 1, Blocks.SMOOTH_STONE, 1);
        for (int x = (int) (cx - r - 1); x <= cx + r + 1; x++) for (int z = (int) (cz - r - 1); z <= cz + r + 1; z++) {
            double d = Math.hypot(x + 0.5 - cx, z + 0.5 - cz);
            if (d > r) continue;
            s.box(x, G - 2, z, x, G, z, STONE);
            for (int y = F; y < F + high; y++) {
                if (d <= r - 1.1) s.set(x, y, z, Sculpt.AIR);
                else if (y == F) s.set(x, y, z, STONE);
                else if ((y - F) % 5 == 4) s.set(x, y, z, Blocks.POLISHED_ANDESITE);
                else s.set(x, y, z, wall);
            }
            s.set(x, F + high, z, Blocks.POLISHED_ANDESITE);
        }
        for (int k = 0; k <= 4; k++) {
            double rr = Math.sqrt(Math.max(0, (r + 0.3) * (r + 0.3) - k * k * 0.85));
            for (int x = (int) (cx - rr - 1); x <= cx + rr + 1; x++) for (int z = (int) (cz - rr - 1); z <= cz + rr + 1; z++) {
                if (Math.hypot(x + 0.5 - cx, z + 0.5 - cz) <= rr) s.set(x, F + high + 1 + k, z, Blocks.WAXED_OXIDIZED_CUT_COPPER);
            }
        }
        s.set((int) cx, F + high + 6, (int) cz, Blocks.LIGHTNING_ROD);
        // A ladder up the west side, and a chute into the barn.
        int lx = (int) Math.floor(cx - r), lz = (int) Math.floor(cz);
        for (int y = F; y < F + high; y++) {
            if (!s.v.isFull(lx, y, lz)) s.set(lx, y, lz, wall);
            s.set(lx - 1, y, lz, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
        }
        for (int z = (int) (cz + r); z < CZ - HALF; z++) {
            s.set((int) cx, F + 5, z, Blocks.STRIPPED_SPRUCE_WOOD);
            s.set((int) cx, F + 6, z, slab(Blocks.DARK_OAK_SLAB, false));
        }
    }
}
