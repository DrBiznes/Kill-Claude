package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.facing;
import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.harbour.HarbourStar;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * What stands on the two breakwaters ({@link HarbourLand}): a paved walk, a parapet to the sea and a dressed wall with
 * moorings and steps to the bay, lamps, and at each tip a beacon. The east one mirrors the west one.
 */
final class HubBreakwaters {
    private HubBreakwaters() {}

    private static final int G = Homestead.LANDING, SEA = Homestead.SEA, BED = HarbourLand.BED;
    /** A beacon stands this far to each side of the middle, on its pad at the tip. */
    static final int BEACON_X = 19, BEACON_Z = 131;
    /** The middle of the bay: the side of an arm towards it is its inside. */
    private static final double BAY_Z = 108;
    /** Up to here an arm is its root, and part of the promenade. */
    private static final int ROOT = 94;

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        walks(s);
        for (int side : new int[] {-1, 1}) {
            lamps(s, side);
            steps(s, side);
            beacon(s, side, before);
        }
        site.camera("beacon_port", 4, 121, 115, BEACON_X, 120, BEACON_Z).camera("arm_walk", -37.5, 117, 96, -30, 115, 124)
                .camera("arm_side", 0, 118, 108, -36, 113, 112);
    }

    private static void walks(Sculpt s) {
        Mix paving = Mix.patches(Blocks.STONE_BRICKS, 4, Blocks.POLISHED_ANDESITE, 2, Blocks.ANDESITE, 2, Blocks.CRACKED_STONE_BRICKS, 1);
        Mix wall = Mix.patches(Blocks.STONE_BRICKS, 8, Blocks.CRACKED_STONE_BRICKS, 1);
        Mix wet = Mix.patches(Blocks.MOSSY_STONE_BRICKS, 3, Blocks.STONE_BRICKS, 2, Blocks.MOSSY_COBBLESTONE, 2);
        Mix armour = Mix.patches(Blocks.MOSSY_COBBLESTONE, 3, Blocks.TUFF, 2, Blocks.COBBLED_DEEPSLATE, 2, Blocks.ANDESITE, 2);
        for (int x = -46; x <= 46; x++) {
            for (int z = 89; z <= 140; z++) {
                double out = HarbourLand.outside(x, z);
                if (out > 5) continue;
                if (out <= 0) {
                    s.clear(x, G + 1, z, x, G + 5, z);
                    boolean edge = false, sea = false;
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        int nx = x + d.getStepX(), nz = z + d.getStepZ();
                        if (HarbourLand.outside(nx, nz) <= 0) continue;
                        edge = true;
                        sea |= Math.hypot(nx, nz - BAY_Z) > Math.hypot(x, z - BAY_Z);
                    }
                    s.set(x, G, z, edge ? Mix.of(Blocks.STONE_BRICKS) : paving);
                    s.set(x, G - 1, z, Lodge.FOOT);
                    if (sea && z > ROOT) s.set(x, G + 1, z, Blocks.STONE_BRICK_WALL);
                    continue;
                }
                if (z <= ROOT) continue;
                if (inside(x, z)) {
                    // A face of dressed stone to the bay, with a string course under the walk, and deep water at its foot.
                    if (out <= 1.2) {
                        for (int y = BED; y < G; y++) s.set(x, y, z, y > SEA ? wall : wet);
                        s.clear(x, G, z, x, G + 4, z);
                        s.set(x, G - 1, z, Math.floorMod(x + z, 5) == 0 ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS);
                    } else if (out <= 4 && z > HarbourLand.QUAY_EDGE + 3) {
                        for (int y = BED + 1; y <= G + 2; y++) if (!s.v.isAir(x, y, z)) s.set(x, y, z, y <= SEA ? Blocks.WATER.defaultBlockState() : Sculpt.AIR);
                    }
                } else {
                    // The sea's side stays rough: weedy boulders along the water.
                    for (int y = SEA - 1; y <= SEA + 1; y++) if (s.v.isFull(x, y, z)) s.set(x, y, z, armour);
                    if (out > 1.5 && out < 3.5 && s.roll(x, SEA, z, 2411) < 0.12) s.box(x, SEA - 1, z, x, SEA + 1, z, armour);
                }
            }
        }
        // Posts to tie up at, along the bay's side.
        for (int x = -46; x <= 46; x++) {
            for (int z = ROOT + 2; z <= BEACON_Z - 5; z += 6) {
                if (HarbourLand.outside(x, z) > 0 || !inside(x, z) || HarbourLand.outside(x - Integer.signum(x), z) <= 0) continue;
                s.set(x, G + 1, z, Town.TRIM);
            }
        }
    }

    /** Whether a column lies on the bay's side of the arm's middle. */
    private static boolean inside(int x, int z) {
        double px = -Math.abs(x), best = 1e9, nx = 0, nz = 0;
        double[][] arm = HarbourLand.ARM;
        for (int i = 0; i + 1 < arm.length; i++) {
            double[] a = arm[i], b = arm[i + 1];
            double dx = b[0] - a[0], dz = b[1] - a[1], t = Math.max(0, Math.min(1, ((px - a[0]) * dx + (z - a[1]) * dz) / (dx * dx + dz * dz)));
            double d = Math.hypot(px - a[0] - dx * t, z - a[1] - dz * t);
            if (d < best) {
                best = d;
                nx = a[0] + dx * t;
                nz = a[1] + dz * t;
            }
        }
        return Math.hypot(px, z - BAY_Z) < Math.hypot(nx, nz - BAY_Z);
    }

    /** A lamp every eight blocks or so, standing in the parapet. */
    private static void lamps(Sculpt s, int side) {
        int[][] at = {{39, 98}, {39, 107}, {36, 116}, {32, 123}};
        for (int[] l : at) {
            // From the arm's middle out to the last column of the walk on the sea's side.
            double[] out = {l[0], l[1] - BAY_Z};
            double far = Math.hypot(out[0], out[1]);
            double x = l[0], z = l[1];
            while (HarbourLand.outside((int) Math.round(side * (x + out[0] / far)), (int) Math.round(z + out[1] / far)) <= 0) {
                x += out[0] / far;
                z += out[1] / far;
            }
            int px = (int) Math.round(side * x), pz = (int) Math.round(z);
            if (HarbourLand.outside(px, pz) > 0) continue;
            // The town's lamp, its lantern out over the walk.
            Town.lamp(s, px, G + 1, pz, l[1] > 124 ? Direction.NORTH : side < 0 ? Direction.EAST : Direction.WEST);
        }
    }

    /** A short flight down the bay's wall to a landing at the water, for whoever comes by boat or fell in. */
    private static void steps(Sculpt s, int side) {
        for (int z0 : new int[] {103, 119}) {
            for (int k = 0; k < 4; k++) {
                int z = z0 + k, x = 0;
                // The first column from the middle of the bay that is the arm's wall.
                while (x < 46 && HarbourLand.outside(side * x, z) > 1.2) x++;
                x = side * (x - 1);
                int top = Math.max(SEA, G - 1 - k);
                for (int y = BED; y < top; y++) s.set(x, y, z, Lodge.FOOT);
                s.set(x, top, z, k < 2 ? stairs(Blocks.STONE_BRICK_STAIRS, Direction.NORTH, false) : slab(Blocks.STONE_BRICK_SLAB, false));
                s.clear(x, top + 1, z, x, G + 2, z);
            }
        }
    }

    /**
     * A small, slim lighthouse: a stone foot, a white shaft with an orange band, a gallery, a glazed lamp and a dark cap with a
     * Harbour Star on it. Low enough to stand whole in the party's picture. Before the win one has a gray patch and a crooked window.
     */
    private static void beacon(Sculpt s, int side, boolean before) {
        int cx = side * BEACON_X, cz = BEACON_Z;
        boolean wrong = before && side < 0;
        ring(s, cx, cz, 2, G + 1, G + 1, Lodge.BRICK);
        s.box(cx - 1, G + 2, cz - 1, cx + 1, G + 5, cz + 1, Blocks.CALCITE);
        s.box(cx - 1, G + 3, cz - 1, cx + 1, G + 3, cz + 1, Blocks.ORANGE_TERRACOTTA);
        // A door to the land, and a window over the band.
        BlockState door = facing(Blocks.DARK_OAK_DOOR, Direction.SOUTH);
        s.set(cx, G + 1, cz - 2, door);
        s.set(cx, G + 2, cz - 2, door.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
        s.set(cx + (wrong ? 1 : 0), G + 4, cz - 1, Blocks.GLASS_PANE);
        if (wrong) s.box(cx - 1, G + 2, cz - 1, cx - 1, G + 2, cz, Blocks.LIGHT_GRAY_CONCRETE);
        // The gallery, one block out on brackets.
        for (int i = -1; i <= 1; i++) {
            s.set(cx + i, G + 6, cz - 2, stairs(Blocks.STONE_BRICK_STAIRS, Direction.SOUTH, true));
            s.set(cx + i, G + 6, cz + 2, stairs(Blocks.STONE_BRICK_STAIRS, Direction.NORTH, true));
            s.set(cx - 2, G + 6, cz + i, stairs(Blocks.STONE_BRICK_STAIRS, Direction.EAST, true));
            s.set(cx + 2, G + 6, cz + i, stairs(Blocks.STONE_BRICK_STAIRS, Direction.WEST, true));
        }
        s.box(cx - 1, G + 6, cz - 1, cx + 1, G + 6, cz + 1, Blocks.STONE_BRICKS);
        // The lamp, and its cap.
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            s.set(cx + dx, G + 7, cz + dz, dx == 0 && dz == 0 ? Blocks.SEA_LANTERN.defaultBlockState() : dx != 0 && dz != 0 ? Blocks.DARK_OAK_FENCE.defaultBlockState() : Blocks.GLASS.defaultBlockState());
        }
        s.box(cx - 1, G + 8, cz - 1, cx + 1, G + 8, cz + 1, Blocks.DEEPSLATE_TILE_SLAB);
        s.set(cx, G + 8, cz, Blocks.DEEPSLATE_TILES);
        // Over it all the Harbour Star, which is seen from anywhere on the water.
        HarbourStar.build(new BlockPos(cx, G + 9, cz), true, wrong, (at, state) -> s.set(at.getX(), at.getY(), at.getZ(), state));
    }

    /** A square of the given half width with its four corners off, filled, from y0 to y1. */
    private static void ring(Sculpt s, int cx, int cz, int r, int y0, int y1, Mix mix) {
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (Math.abs(dx) == r && Math.abs(dz) == r) continue;
            for (int y = y0; y <= y1; y++) s.set(cx + dx, y, cz + dz, mix);
        }
    }
}
