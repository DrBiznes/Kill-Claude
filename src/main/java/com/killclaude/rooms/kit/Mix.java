package com.killclaude.rooms.kit;

import java.util.function.Function;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A weighted block mix with a noise style. Picks are a pure function of position, seed and depth,
 * so a bake is reproducible.
 */
@FunctionalInterface
public interface Mix {
    BlockState at(int x, int y, int z, long seed, float depth);

    static Mix of(Block block) {
        return of(block.defaultBlockState());
    }

    static Mix of(BlockState state) {
        return (x, y, z, seed, depth) -> state;
    }

    /** Each block is rolled on its own: salt and pepper. Arguments are block, weight, block, weight... */
    static Mix uniform(Object... blocksAndWeights) {
        Weighted weighted = new Weighted(blocksAndWeights);
        return (x, y, z, seed, depth) -> weighted.pick(unit(hash(seed, x, y, z)));
    }

    /** Blocks come in soft patches a few blocks across. Arguments are block, weight, block, weight... */
    static Mix patches(Object... blocksAndWeights) {
        Weighted weighted = new Weighted(blocksAndWeights);
        return (x, y, z, seed, depth) -> weighted.pick(Mth.clamp(noise(seed, x, y, z) + (unit(hash(seed ^ 0x51ED, x, y, z)) - 0.5) * 0.12, 0, 0.999999));
    }

    /** A mix that changes with the room's depth (0.0 at the hall, 1.0 at the capstone). */
    static Mix byDepth(Function<Float, Mix> byDepth) {
        return (x, y, z, seed, depth) -> byDepth.apply(depth).at(x, y, z, seed, depth);
    }

    static long hash(long seed, int x, int y, int z) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (y * 0xC2B2AE3D27D4EB4FL) ^ (z * 0x165667B19E3779F9L);
        h ^= h >>> 32;
        h *= 0xD6E8FEB86659FD93L;
        h ^= h >>> 32;
        h *= 0xD6E8FEB86659FD93L;
        h ^= h >>> 32;
        return h;
    }

    /** A hash as a number in [0, 1). */
    static double unit(long hash) {
        return (hash >>> 11) * 0x1.0p-53;
    }

    /** Smooth value noise in [0, 1), about 4 blocks per cell, stretched to use the whole range. */
    static double noise(long seed, int x, int y, int z) {
        double fx = x / 4.0, fy = y / 4.0, fz = z / 4.0;
        int x0 = Mth.floor(fx), y0 = Mth.floor(fy), z0 = Mth.floor(fz);
        double tx = smooth(fx - x0), ty = smooth(fy - y0), tz = smooth(fz - z0);
        double c00 = Mth.lerp(tx, lattice(seed, x0, y0, z0), lattice(seed, x0 + 1, y0, z0));
        double c10 = Mth.lerp(tx, lattice(seed, x0, y0 + 1, z0), lattice(seed, x0 + 1, y0 + 1, z0));
        double c01 = Mth.lerp(tx, lattice(seed, x0, y0, z0 + 1), lattice(seed, x0 + 1, y0, z0 + 1));
        double c11 = Mth.lerp(tx, lattice(seed, x0, y0 + 1, z0 + 1), lattice(seed, x0 + 1, y0 + 1, z0 + 1));
        double value = Mth.lerp(tz, Mth.lerp(ty, c00, c10), Mth.lerp(ty, c01, c11));
        // Interpolated noise bunches around 0.5; spread it so the weights come out roughly right.
        return Mth.clamp((value - 0.5) * 1.8 + 0.5, 0, 0.999999);
    }

    private static double lattice(long seed, int x, int y, int z) {
        return unit(hash(seed ^ 0x7A11CE, x, y, z));
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }

    /** Block and weight pairs, picked by a number in [0, 1). */
    final class Weighted {
        private final BlockState[] states;
        private final double[] upTo;

        Weighted(Object... blocksAndWeights) {
            if (blocksAndWeights.length == 0 || blocksAndWeights.length % 2 != 0) {
                throw new IllegalArgumentException("Mix needs block, weight pairs");
            }
            int n = blocksAndWeights.length / 2;
            states = new BlockState[n];
            upTo = new double[n];
            double total = 0;
            for (int i = 0; i < n; i++) total += ((Number) blocksAndWeights[i * 2 + 1]).doubleValue();
            double sum = 0;
            for (int i = 0; i < n; i++) {
                Object block = blocksAndWeights[i * 2];
                states[i] = block instanceof BlockState state ? state : ((Block) block).defaultBlockState();
                sum += ((Number) blocksAndWeights[i * 2 + 1]).doubleValue() / total;
                upTo[i] = sum;
            }
        }

        BlockState pick(double unit) {
            for (int i = 0; i < states.length - 1; i++) {
                if (unit < upTo[i]) return states[i];
            }
            return states[states.length - 1];
        }
    }
}
