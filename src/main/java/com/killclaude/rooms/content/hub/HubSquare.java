package com.killclaude.rooms.content.hub;

import static com.killclaude.rooms.sculpt.Sculpt.slab;
import static com.killclaude.rooms.sculpt.Sculpt.stairs;

import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * The town square (docs/HUB.md §2f): paving between the workshop in the west, the great hall in the north and the museum in the
 * south, with a well in the middle, benches, beds of flowers and the town's lamps. In the wrong version one lamp is out.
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
            boolean band = ring > 4.5 && ring < 5.5 || out > -1.2;
            s.set(x, G, z, band ? Lodge.FOOT : Town.PAVING);
        }
        well(s);
        // Beds in the corners, a bench beside each, and a lamp at the paving's edge.
        for (int sx : new int[] {-1, 1}) for (int sz : new int[] {-1, 1}) {
            int x = CX + sx * 9, z = CZ + sz * 5;
            for (int dx = -1; dx <= 1; dx++) {
                s.set(x + dx, G, z, Blocks.GRASS_BLOCK);
                if (dx == 0) s.set(x, F, z, Blocks.FLOWERING_AZALEA);
                else Lodge.flower(s, x + dx, F, z);
                s.set(x + dx, F, z + sz, stairs(Blocks.STONE_BRICK_STAIRS, sz > 0 ? Direction.NORTH : Direction.SOUTH, false));
            }
            Lodge.bench(s, x, F, z - sz * 2, sz > 0 ? Direction.NORTH : Direction.SOUTH);
            Town.lamp(s, CX + sx * 12, F, CZ + sz * 5, sx > 0 ? Direction.WEST : Direction.EAST);
        }
        if (before) s.set(CX + 11, F + 2, CZ + 5, Blocks.CHAIN);
        site.arrival("square", CX - 10.5, F, CZ + 0.5, -90);
        site.camera("square", CX - 15, F + 6, CZ + 10, CX, F + 1, CZ);
    }

    /** The first thing any town has. */
    private static void well(Sculpt s) {
        for (int x = CX - 2; x <= CX + 2; x++) for (int z = CZ - 2; z <= CZ + 2; z++) {
            int far = Math.max(Math.abs(x - CX), Math.abs(z - CZ));
            boolean corner = Math.abs(x - CX) == 2 && Math.abs(z - CZ) == 2;
            if (far < 2) {
                s.box(x, G - 3, z, x, G, z, Blocks.WATER);
                s.set(x, G - 4, z, Blocks.STONE_BRICKS);
            } else {
                s.box(x, G - 4, z, x, G, z, Blocks.STONE_BRICKS);
                s.set(x, F, z, corner ? Lodge.BRICK : com.killclaude.rooms.kit.Mix.of(Blocks.STONE_BRICK_WALL));
                if (corner) s.box(x, F + 1, z, x, F + 3, z, Blocks.DARK_OAK_FENCE);
            }
        }
        for (int x = CX - 3; x <= CX + 3; x++) for (int z = CZ - 3; z <= CZ + 3; z++) {
            int k = 3 - Math.max(Math.abs(x - CX), Math.abs(z - CZ));
            s.set(x, F + 4 + k / 2, z, slab(Blocks.DARK_OAK_SLAB, k % 2 == 1));
        }
        s.box(CX, F + 2, CZ, CX, F + 4, CZ, Blocks.CHAIN);
        s.set(CX, F + 1, CZ, Lodge.HANGING);
        s.set(CX, F + 6, CZ, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, false));
    }
}
