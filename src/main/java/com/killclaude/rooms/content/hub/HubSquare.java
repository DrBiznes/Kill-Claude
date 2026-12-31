package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The town square (docs/HUB.md §2f): paving between the workshop in the west, the great hall in the north and the museum in the
 * south, with a fountain in the middle, benches, beds with small trees and the town's lamps. In the wrong version one lamp is out
 * and one of the fountain's four streams is dry.
 */
public final class HubSquare {
    private HubSquare() {}

    private static final Plot PLOT = Homestead.plot("square");
    private static final int G = PLOT.y(), F = G + 1, CX = PLOT.x(), CZ = PLOT.z();
    /** Half of the paving, along x and z, and how round its corners are. */
    private static final double LONG = 14.5, DEEP = 8.5, ROUND = 5;

    /** Below 0 on the paving, and how far off it beyond that. */
    private static double out(int x, int z) {
        double dx = Math.max(Math.abs(x - CX) - LONG + ROUND, 0), dz = Math.max(Math.abs(z - CZ) - DEEP + ROUND, 0);
        return Math.hypot(dx, dz) - ROUND;
    }

    static void build(Site site, boolean before) {
        Sculpt s = site.sculpt;
        for (int x = CX - 17; x <= CX + 17; x++) for (int z = CZ - 11; z <= CZ + 11; z++) {
            double out = out(x, z) + (Noise.at(s.seed + 5201, x / 3.0, 0, z / 3.0) - 0.5) * 1.6;
            if (out > 0 || !s.v.isFull(x, G, z)) continue;
            s.clear(x, F, z, x, F + 5, z);
            double ring = Math.hypot(x - CX, z - CZ);
            boolean band = ring > 6.5 && ring < 7.5 || out > -1.2;
            s.set(x, G, z, band ? Lodge.FOOT : Town.PAVING);
        }
        fountain(s, before);
        // Beds in the corners, a bench beside each, and a lamp at the paving's edge.
        for (int sx : new int[] {-1, 1}) for (int sz : new int[] {-1, 1}) {
            int x = CX + sx * 9, z = CZ + sz * 5;
            for (int dx = -1; dx <= 1; dx++) {
                s.set(x + dx, G, z, Blocks.GRASS_BLOCK);
                if (dx == 0) tree(s, x, z);
                else Lodge.flower(s, x + dx, F, z);
                s.set(x + dx, F, z + sz, stairs(Blocks.STONE_BRICK_STAIRS, sz > 0 ? Direction.NORTH : Direction.SOUTH, false));
            }
            Lodge.bench(s, x, F, z - sz * 2, sz > 0 ? Direction.NORTH : Direction.SOUTH);
            Town.lamp(s, CX + sx * 12, F, CZ + sz * 5, sx > 0 ? Direction.WEST : Direction.EAST);
        }
        if (before) s.set(CX + 11, F + 2, CZ + 5, Blocks.CHAIN);
        site.arrival("square", CX - 10.5, F, CZ + 0.5, -90);
        site.camera("square", CX - 15, F + 6, CZ + 10, CX, F + 1, CZ).camera("fountain", CX - 8.5, F + 2.6, CZ + 4.5, CX + 0.5, F + 2.5, CZ + 0.5);
    }

    private static void tree(Sculpt s, int x, int z) {
        BlockState leaves = Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
        // The trunk is two high, so that you see the fountain from under the leaves.
        s.box(x, F, z, x, F + 1, z, Blocks.DARK_OAK_FENCE);
        s.box(x, F + 2, z, x, F + 3, z, leaves);
        for (Direction d : Direction.Plane.HORIZONTAL) s.set(x + d.getStepX(), F + 2, z + d.getStepZ(), leaves);
    }

    /** Whether this far from the middle is within an eight-sided ring of this radius. */
    private static boolean eight(int dx, int dz, int r) {
        return Math.max(Math.abs(dx), Math.abs(dz)) <= r && Math.abs(dx) + Math.abs(dz) <= r + r / 2 + (r & 1);
    }

    /**
     * An eight-sided basin with a rim low enough to sit on, a column in it and a bowl that spills to the four sides. The water
     * is laid as the game itself would leave it, so it does not move when a block beside it changes.
     */
    private static void fountain(Sculpt s, boolean before) {
        for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) {
            if (!eight(dx, dz, 5)) continue;
            int x = CX + dx, z = CZ + dz;
            s.set(x, G, z, Blocks.STONE_BRICKS);
            if (eight(dx, dz, 4)) s.set(x, F, z, Blocks.WATER);
            else s.set(x, F, z, dx == 0 || dz == 0 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : Blocks.POLISHED_ANDESITE.defaultBlockState());
            // A lantern on each of the four slanting sides.
            if (Math.abs(dx) == 4 && Math.abs(dz) == 4) {
                s.set(x, F + 1, z, Blocks.STONE_BRICK_WALL);
                s.set(x, F + 2, z, Blocks.LANTERN);
            }
        }
        // The column, with a wider foot.
        s.box(CX - 1, F, CZ - 1, CX + 1, F, CZ + 1, Blocks.CHISELED_STONE_BRICKS);
        for (Direction d : Direction.Plane.HORIZONTAL) s.set(CX + d.getStepX(), F + 1, CZ + d.getStepZ(), stairs(Blocks.STONE_BRICK_STAIRS, d.getOpposite(), false));
        s.box(CX, F + 1, CZ, CX, F + 2, CZ, Blocks.STONE_BRICKS);
        // The bowl: its floor flares out from the column, its lip is open in the middle of each side.
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
            int ax = Math.abs(dx), az = Math.abs(dz), x = CX + dx, z = CZ + dz;
            Direction in = ax >= az ? dx > 0 ? Direction.WEST : Direction.EAST : dz > 0 ? Direction.NORTH : Direction.SOUTH;
            if (ax <= 1 && az <= 1) {
                s.set(x, F + 3, z, ax + az == 0 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : stairs(Blocks.STONE_BRICK_STAIRS, in, true));
                if (ax + az > 0) s.set(x, F + 4, z, Blocks.WATER);
            } else if (ax + az == 3) {
                s.set(x, F + 4, z, stairs(Blocks.STONE_BRICK_STAIRS, in, true));
            }
        }
        BlockState lip = Blocks.WATER.defaultBlockState().setValue(BlockStateProperties.LEVEL, 1);
        BlockState falling = Blocks.WATER.defaultBlockState().setValue(BlockStateProperties.LEVEL, 8);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            int x = CX + d.getStepX() * 2, z = CZ + d.getStepZ() * 2;
            // In the wrong version the north stream is stopped up.
            if (before && d == Direction.NORTH) {
                s.set(x, F + 4, z, stairs(Blocks.STONE_BRICK_STAIRS, Direction.SOUTH, true));
                continue;
            }
            s.set(x, F + 4, z, lip);
            s.box(x, F + 1, z, x, F + 3, z, falling);
        }
        s.set(CX, F + 4, CZ, Blocks.CHISELED_STONE_BRICKS);
        s.set(CX, F + 5, CZ, Blocks.STONE_BRICK_WALL);
        s.set(CX, F + 6, CZ, Blocks.LANTERN);
    }
}
