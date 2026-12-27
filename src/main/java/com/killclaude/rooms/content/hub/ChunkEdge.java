package com.killclaude.rooms.content.hub;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Garden;
import com.killclaude.rooms.style.Wilds;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * What makes the hub's land a piece of a world and not an island: it ends where its chunks end (docs/HUB.md §3). Cuts it,
 * fills the cut faces, lets the sea run over, hangs a sample of each other world round it, and cracks or mends the seams.
 */
final class ChunkEdge {
    private ChunkEdge() {}

    /** Chunks from the middle to the furthest one. */
    private static final int REACH = 10;
    private static final boolean[][] LOADED = loaded();

    private static boolean[][] loaded() {
        boolean[][] out = new boolean[REACH * 2][REACH * 2];
        for (int cx = -REACH; cx < REACH; cx++) {
            for (int cz = -REACH; cz < REACH; cz++) {
                double px = Math.abs(cx * 16 + 8) / 160.0, pz = Math.abs(cz * 16 + 8) / 160.0;
                double d = Math.pow(Math.pow(px, 2.7) + Math.pow(pz, 2.7), 1 / 2.7) + (Noise.at(951, cx * 0.7, 0, cz * 0.7) - 0.5) * 0.36;
                boolean in = d < 0.95;
                for (Plot p : Homestead.PLOTS) in |= Math.abs(cx * 16 + 8 - p.x()) < p.radius() + 12 && Math.abs(cz * 16 + 8 - p.z()) < p.radius() + 12;
                out[cx + REACH][cz + REACH] = in;
            }
        }
        // The mine looks out here.
        for (int cz = -10; cz < -6; cz++) out[2 + REACH][cz + REACH] = true;
        return out;
    }

    static boolean in(int x, int z) {
        int cx = (x >> 4) + REACH, cz = (z >> 4) + REACH;
        return cx >= 0 && cz >= 0 && cx < REACH * 2 && cz < REACH * 2 && LOADED[cx][cz];
    }

    /** Takes away everything outside, trees sliced and all, and closes the ground behind the cut. */
    static void cut(Sculpt s, Land land) {
        List<int[]> cells = new ArrayList<>();
        s.v.forEachSection((key, states) -> {
            int x = net.minecraft.core.SectionPos.x(key) << 4, z = net.minecraft.core.SectionPos.z(key) << 4;
            if (!in(x, z)) java.util.Arrays.fill(states, null);
        });
        int wall = 6;
        for (int x = -161; x <= 160; x++) {
            for (int z = -161; z <= 160; z++) {
                if (!in(x, z)) {
                    if (in(x + 1, z) || in(x - 1, z) || in(x, z + 1) || in(x, z - 1)) cells.add(new int[] {x, z});
                    continue;
                }
                if (in(x + wall, z) && in(x - wall, z) && in(x, z + wall) && in(x, z - wall) && in(x + wall, z + wall) && in(x - wall, z - wall) && in(x + wall, z - wall) && in(x - wall, z + wall)) continue;
                // From the ground down: hollows the mine made stay open.
                for (int y = land.top(x, z) - 1; y >= Homestead.FOOT; y--) if (s.v.get(x, y, z) == null) s.set(x, y, z, Wilds.ROCK);
            }
        }
        // The sea goes over the side.
        for (int[] c : cells) {
            boolean wet = false;
            for (int k = 0; k < 4; k++) {
                int x = c[0] + (k == 0 ? 1 : k == 1 ? -1 : 0), z = c[1] + (k == 2 ? 1 : k == 3 ? -1 : 0);
                wet |= in(x, z) && s.v.at(x, Homestead.SEA, z) == Land.WATER;
            }
            if (wet) for (int y = Homestead.SEA; y >= Homestead.FOOT; y--) s.set(c[0], y, c[1], Land.FALLING);
        }
    }

    // ---- The seams -----------------------------------------------------------------------------

    /** Where two chunks no longer quite meet: along x or z, from here to there. */
    private static final int[][] SEAMS = {{16, 34, 16, 100, 0}, {-32, -34, -32, 34, 0}, {-60, 64, -110, 64, 0}, {64, -32, 112, -32, 0}, {-16, -64, -16, -88, 0}, {80, 16, 80, 70, 0}};

    /**
     * Before Claude is saved: thin cracks along a few chunk borders, a gray patch where one crosses a path, one chunk that sits
     * too high, and one oak planted five times. After it the cracks are full of flowers, and copper holds the paths together.
     */
    static void cracks(Sculpt s, Land land, boolean before) {
        for (int[] seam : SEAMS) {
            int n = Math.max(Math.abs(seam[2] - seam[0]), Math.abs(seam[3] - seam[1])), dx = Integer.signum(seam[2] - seam[0]), dz = Integer.signum(seam[3] - seam[1]);
            for (int i = 0; i <= n; i++) {
                int x = seam[0] + dx * i, z = seam[1] + dz * i, y = land.top(x, z);
                // It comes and goes, and steps to the side now and then.
                double here = Noise.at(961, x / 5.0, 0, z / 5.0);
                if (here < 0.34 || y == Land.NONE || land.water(x, z) != Land.NONE || land.onPlot(x, z)) continue;
                if (here > 0.72) {
                    x -= Math.abs(dz);
                    z -= Math.abs(dx);
                    if (land.top(x, z) != y) continue;
                }
                BlockState over = s.v.at(x, y + 1, z);
                if (land.paved(x, z)) {
                    if (s.v.isAir(x, y + 1, z)) s.set(x, y, z, before ? Blocks.GRAY_CONCRETE : Blocks.WAXED_CUT_COPPER);
                } else if (Wilds.soil(s.v.at(x, y, z)) && !Wilds.log(over)) {
                    if (before) {
                        s.set(x, y, z, Sculpt.AIR);
                        if (!over.isAir() && !(over.getBlock() instanceof LeavesBlock)) s.set(x, y + 1, z, Sculpt.AIR);
                        s.set(x, y - 1, z, here > 0.6 ? Blocks.TUFF : Blocks.COARSE_DIRT);
                    } else {
                        s.set(x, y, z, Blocks.MOSS_BLOCK);
                        s.set(x, y + 1, z, Blocks.PINK_PETALS.defaultBlockState().setValue(BlockStateProperties.FLOWER_AMOUNT, 2 + (int) (s.roll(x, y, z, 962) * 3)));
                    }
                }
            }
        }
        if (!before) return;
        // One chunk in the woods was put back three blocks too high.
        int cx = -9 * 16, cz = -2 * 16;
        for (int x = cx; x < cx + 16; x++) for (int z = cz; z < cz + 16; z++) for (int y = 230; y > Homestead.FOOT + 3; y--) s.v.set(x, y, z, s.v.get(x, y - 3, z));
        // The same oak, five times.
        for (int i = 0; i < 5; i++) {
            int x = 128, z = -20 + i * 6, y = land.top(x, z);
            if (land.relief(x, z, 1) > 3) continue;
            s.box(x, y + 1, z, x, y + 5, z, Blocks.OAK_LOG);
            s.fillAir(Sdf.box(x - 1, y + 4, z - 1, x + 1, y + 6, z + 1), Mix.of(Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true)));
        }
    }

    // ---- Samples ---------------------------------------------------------------------------------

    /** What one sample is made of, and how high its ground lies above its foot at (x, z), both from -1 to 1. */
    private record Sample(int cx, int cz, int foot, Mix top, Mix under, int bands, java.util.function.DoubleBinaryOperator high) {}

    private static Mix bands(int high, Block... blocks) {
        return (x, y, z, seed, depth) -> blocks[Math.floorMod(Math.floorDiv(y, high), blocks.length)].defaultBlockState();
    }

    /**
     * The other worlds hang round this one, four chunks of each: what he was asked for, as far as it is loaded
     * (docs/STORY.md §4). The ninth place, in the north-west, is empty: nobody asked for that one.
     */
    static void samples(Sculpt s, boolean before) {
        List<Sample> all = List.of(
                // Onboarding.
                new Sample(-9, 11, 96, Garden.GROUND, Garden.ROCK, 0, (x, z) -> 16 + (z < 0 ? 5 : 0) + (z < -0.5 ? 6 : 0)),
                // The Sandbox.
                new Sample(-3, 13, 88, Mix.of(Blocks.SAND), bands(3, Blocks.SANDSTONE, Blocks.TERRACOTTA, Blocks.SMOOTH_SANDSTONE, Blocks.ORANGE_TERRACOTTA), 0, (x, z) -> 15 + 5 * Math.sin(x * 2.6 + z) + 3 * z),
                // The Workshop.
                new Sample(4, 13, 92, Mix.patches(Blocks.BASALT, 3, Blocks.BLACKSTONE, 2, Blocks.MAGMA_BLOCK, 1), Mix.patches(Blocks.BLACKSTONE, 2, Blocks.SMOOTH_BASALT, 3), 0, (x, z) -> {
                    double d = Math.hypot(x, z);
                    return d < 0.3 ? 23 : 12 + Math.max(0, 1.1 - d) * 22;
                }),
                // The Cookie Jar.
                new Sample(10, 9, 100, Mix.of(Blocks.WHITE_CONCRETE), bands(4, Blocks.BROWN_TERRACOTTA, Blocks.PINK_CONCRETE, Blocks.BROWN_TERRACOTTA, Blocks.WHITE_CONCRETE), 0, (x, z) -> 12 + (Math.hypot(x, z) < 0.8 ? 6 : 0) + (Math.hypot(x, z) < 0.42 ? 6 : 0)),
                // Cold Storage.
                new Sample(12, 1, 108, Mix.of(Blocks.SNOW_BLOCK), Mix.patches(Blocks.PACKED_ICE, 3, Blocks.BLUE_ICE, 1), 0, (x, z) -> 12 + 22 * Math.pow(Math.max(0, Noise.at(971, x * 3, 0, z * 3) - 0.45), 0.8)),
                // The Cache.
                new Sample(12, -6, 102, Mix.patches(Blocks.SAND, 2, Blocks.PRISMARINE, 1), Mix.patches(Blocks.PRISMARINE, 3, Blocks.DARK_PRISMARINE, 1), 0, (x, z) -> Math.max(Math.abs(x), Math.abs(z)) > 0.86 ? 18 : 8 + 4 * Noise.at(972, x * 3, 0, z * 3)),
                // The Server Farm.
                new Sample(-13, 3, 98, Mix.of(Blocks.HAY_BLOCK), Mix.patches(Blocks.IRON_BLOCK, 1, Blocks.LIGHT_GRAY_CONCRETE, 2, Blocks.STONE, 1), 0, (x, z) -> 14 + (Math.floorMod((long) Math.floor(x * 8), 4) == 0 ? 4 : 0)),
                // The Gallery.
                new Sample(-13, -4, 110, Mix.patches(Blocks.GRASS_BLOCK, 3, Blocks.SMOOTH_STONE, 1), Mix.patches(Blocks.SMOOTH_STONE, 3, Blocks.AMETHYST_BLOCK, 1), 0, (x, z) -> 14));
        for (int i = 0; i < all.size(); i++) sample(s, all.get(i), i, before && i == 7);
        // A few things that make each one plain from here.
        Sample a = all.get(0);
        Garden.cherry(s, a.cx * 16 + 14, a.foot + 28, a.cz * 16 + 5, 9, 6);
        Garden.birch(s, a.cx * 16 + 24, a.foot + 17, a.cz * 16 + 24, 10);
        Sample b = all.get(1);
        for (int[] c : new int[][] {{6, 8, 3}, {22, 20, 4}, {26, 5, 2}}) {
            int x = b.cx * 16 + c[0], z = b.cz * 16 + c[1], y = s.top(x, z, 140, 80);
            s.box(x, y + 1, z, x, y + c[2], z, Blocks.CACTUS);
            s.set(x, y, z, Blocks.SAND);
        }
        Sample lava = all.get(2);
        for (int x = 11; x <= 20; x++) for (int z = 11; z <= 20; z++) if (Math.hypot(x - 15.5, z - 15.5) < 4.6) s.set(lava.cx * 16 + x, lava.foot + 24, lava.cz * 16 + z, Blocks.LAVA);
        Sample cake = all.get(3);
        s.box(cake.cx * 16 + 15, cake.foot + 25, cake.cz * 16 + 15, cake.cx * 16 + 16, cake.foot + 31, cake.cz * 16 + 16, Blocks.WHITE_CONCRETE);
        s.fill(Sdf.sphere(cake.cx * 16 + 16, cake.foot + 33, cake.cz * 16 + 16, 2.6), Mix.of(Blocks.SHROOMLIGHT));
        Sample sea = all.get(5);
        for (int x = 0; x < 32; x++) for (int z = 0; z < 32; z++) for (int y = sea.foot; y <= sea.foot + 17; y++) if (s.v.get(sea.cx * 16 + x, y, sea.cz * 16 + z) == null) s.set(sea.cx * 16 + x, y, sea.cz * 16 + z, Blocks.WATER);
        Sample art = all.get(7);
        if (!before) {
            // An empty frame, big enough to walk through.
            int x = art.cx * 16 + 16, z = art.cz * 16 + 16, y = art.foot + 15;
            s.box(x, y, z - 9, x + 1, y + 16, z + 9, Blocks.STRIPPED_OAK_WOOD);
            s.clear(x, y + 1, z - 7, x + 1, y + 14, z + 7);
        }
    }

    /** @param over upside down, which nobody has noticed */
    private static void sample(Sculpt s, Sample p, int salt, boolean over) {
        for (int dx = 0; dx < 32; dx++) {
            for (int dz = 0; dz < 32; dz++) {
                int x = p.cx * 16 + dx, z = p.cz * 16 + dz, high = (int) Math.round(p.high.applyAsDouble((dx - 15.5) / 16, (dz - 15.5) / 16));
                // The underside hangs down in broken steps, a quarter chunk at a time.
                int hang = (int) (Noise.at(980 + salt, dx / 4, 0, dz / 4) * 14 * (1.25 - Math.max(Math.abs(dx - 15.5), Math.abs(dz - 15.5)) / 16));
                for (int h = -hang; h <= high; h++) s.set(x, over ? p.foot + 14 - h : p.foot + h, z, h == high ? p.top : p.under);
            }
        }
    }
}
