package com.killclaude.rooms.style;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The Cache palette (docs/layers/cache/README.md §1): pale sand over sandstone, prismarine and stone
 * in wide horizontal beds, dark oak wood, gold chest accents, waxed copper machine accents,
 * single-colour coral clusters, and tall dry-safe kelp columns.
 */
public final class CachePalette {
    private CachePalette() {}

    /** Sandstone under a skin of sand: nothing here can fall when a block next to it changes. */
    public static final Mix SAND = Mix.of(Blocks.SAND);
    public static final Mix SOIL = Mix.of(Blocks.SANDSTONE);
    public static final Mix PATH = Mix.patches(Blocks.SMOOTH_SANDSTONE, 5, Blocks.CUT_SANDSTONE, 2, Blocks.SMOOTH_SANDSTONE, 3);
    public static final Mix PATH_EDGE = Mix.of(Blocks.CUT_SANDSTONE);

    /** Wide horizontal sea-rock strata: prismarine, stone, tuff, and occasional weathered copper seams. */
    public static final Mix ROCK = (x, y, z, seed, depth) -> {
        double w = y
                + (Noise.at(901, x / 36.0, 0, z / 36.0) - 0.5) * 8.0
                + (Noise.at(902, x / 8.0, y / 6.0, z / 8.0) - 0.5) * 1.4;
        if (w < 28) return Blocks.DARK_PRISMARINE.defaultBlockState();
        if (w < 34) return Blocks.TUFF.defaultBlockState();
        double band = w - Math.floor(w / 34.0) * 34.0;
        Block b;
        if (band < 7) {
            b = Blocks.PRISMARINE;
        } else if (band < 11) {
            b = Blocks.PRISMARINE_BRICKS;
        } else if (band < 12.2 && Noise.at(903, x / 22.0, y / 12.0, z / 22.0) > 0.56) {
            b = Noise.at(904, x / 14.0, y / 8.0, z / 14.0) > 0.5 ? Blocks.WAXED_OXIDIZED_COPPER : Blocks.WAXED_WEATHERED_COPPER;
        } else if (band < 18) {
            b = Blocks.STONE;
        } else if (band < 23) {
            b = Blocks.TUFF;
        } else if (band < 29) {
            b = Blocks.DARK_PRISMARINE;
        } else {
            b = Blocks.PRISMARINE;
        }
        return b.defaultBlockState();
    };

    /** Ledges keep the colour of their bed, so cavern walls read as wide bands and not speckles. */
    public static final Mix LEDGE = ROCK;

    /** Cavern dome ceiling: broad dark prismarine, prismarine, and stone beds with subtle natural patches. */
    public static final Mix CEILING = (x, y, z, seed, depth) -> {
        double w = y
                + (Noise.at(911, x / 32.0, 0, z / 32.0) - 0.5) * 7.0
                + (Noise.at(912, x / 9.0, y / 6.0, z / 9.0) - 0.5) * 1.5;
        double band = w - Math.floor(w / 24.0) * 24.0;
        double patch = Noise.at(913, x / 14.0, y / 8.0, z / 14.0);
        Block b;
        if (band < 11) {
            b = patch > 0.72 ? Blocks.PRISMARINE : Blocks.DARK_PRISMARINE;
        } else if (band < 17) {
            b = patch < 0.28 ? Blocks.DARK_PRISMARINE : Blocks.PRISMARINE;
        } else {
            b = patch > 0.65 ? Blocks.TUFF : Blocks.STONE;
        }
        return b.defaultBlockState();
    };

    public static final Mix PLANK = Mix.of(Blocks.DARK_OAK_PLANKS);

    /** Heavy timbers of the giant chest: long dark oak grain with periodic plank seams. */
    public static final Mix CHEST_WOOD = (x, y, z, seed, depth) -> {
        double grain = Noise.at(921, (x + z) / 36.0, y / 1.8, 0);
        return (Math.floorMod(y, 8) == 0 || grain > 0.64 ? Blocks.STRIPPED_DARK_OAK_WOOD : Blocks.DARK_OAK_PLANKS).defaultBlockState();
    };

    /** Giant chest trim and lock: gold with raw gold and warm yellow terracotta relief. Never on fight floors. */
    public static final Mix CHEST_GOLD = (x, y, z, seed, depth) -> {
        double n = Noise.at(931, x / 6.0, y / 4.0, z / 6.0);
        Block b = n > 0.72 ? Blocks.RAW_GOLD_BLOCK : n < 0.22 ? Blocks.YELLOW_TERRACOTTA : Blocks.GOLD_BLOCK;
        return b.defaultBlockState();
    };

    /** Copper machines, pump tower, hatches and diving bell: horizontal waxed copper bands with gentle weathering. */
    public static final Mix COPPER = (x, y, z, seed, depth) -> {
        double w = y + (Noise.at(941, x / 18.0, 0, z / 18.0) - 0.5) * 3.0;
        int band = Math.floorMod((int) Math.floor(w), 12);
        double patina = Noise.at(942, x / 10.0, y / 6.0, z / 10.0);
        Block b;
        if (band == 0 || band == 6) {
            b = Blocks.WAXED_CUT_COPPER;
        } else if (band >= 9) {
            b = patina > 0.58 ? Blocks.WAXED_WEATHERED_COPPER : Blocks.WAXED_EXPOSED_COPPER;
        } else if (band >= 7) {
            b = patina > 0.65 ? Blocks.WAXED_EXPOSED_COPPER : Blocks.WAXED_CUT_COPPER;
        } else {
            b = patina > 0.72 ? Blocks.WAXED_EXPOSED_COPPER : Blocks.WAXED_COPPER_BLOCK;
        }
        return b.defaultBlockState();
    };

    /** Massive structural chains hanging from the cavern ceiling. */
    public static final Mix CHAIN = Mix.patches(Blocks.DEEPSLATE_BRICKS, 5, Blocks.POLISHED_DEEPSLATE, 2, Blocks.CRACKED_DEEPSLATE_BRICKS, 1);

    public static final Land.Skin SKIN = new Land.Skin(
            SAND, SOIL, ROCK, LEDGE, SAND, SAND, PATH, PATH_EDGE,
            Sculpt.slab(Blocks.SMOOTH_SANDSTONE_SLAB, false), PLANK);

    /**
     * Single-colour coral palettes using dry-safe solid blocks (vanilla coral blocks die via scheduled
     * block ticks whenever not adjacent to water, even in a dry cavern). Each entry is {body, tip}.
     */
    private static final Block[][] CORAL_PALETTES = {
            {Blocks.PINK_TERRACOTTA, Blocks.PINK_CONCRETE},         // 0: brain / rose-pink
            {Blocks.PURPLE_TERRACOTTA, Blocks.MAGENTA_TERRACOTTA},  // 1: bubble / purple
            {Blocks.BLUE_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE},     // 2: tube / blue
            {Blocks.YELLOW_TERRACOTTA, Blocks.ORANGE_TERRACOTTA},   // 3: horn / ochre-yellow
            {Blocks.RED_TERRACOTTA, Blocks.NETHER_WART_BLOCK},      // 4: fire / red
    };

    /**
     * Builds an organic cluster of one coral colour. {@code y} is the first block over the ground.
     * Uses dry-safe solid blocks so clusters never bleach to dead coral out of water.
     */
    public static void coralCluster(Sculpt s, int x, int y, int z, int variant) {
        Block[] pair = CORAL_PALETTES[Math.floorMod(variant, CORAL_PALETTES.length)];
        Block body = pair[0];
        Block tip = pair[1];

        // Low rounded base mound, anchored 1 block down if placed on a slope.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (Math.abs(dx) + Math.abs(dz) > 1 && s.roll(x + dx, y, z + dz, 51) > 0.45) continue;
                int px = x + dx, pz = z + dz;
                if (!s.v.isFull(px, y, pz)) s.set(px, y, pz, body);
                if (s.v.isAir(px, y - 1, pz)) s.set(px, y - 1, pz, body);
            }
        }

        // 3 to 5 branching coral lobes fanning upward and outward.
        int arms = 3 + (int) (s.roll(x, y, z, 52) * 3);
        double baseAngle = s.roll(x, y, z, 53) * Math.PI * 2;
        for (int i = 0; i < arms; i++) {
            double angle = baseAngle + i * (Math.PI * 2 / arms) + (s.roll(x, i, z, 54) - 0.5) * 0.55;
            double dx = Math.cos(angle), dz = Math.sin(angle);
            int tall = 2 + (int) (s.roll(x, i, z, 55) * 3);
            double spread = 0.45 + s.roll(x, i, z, 56) * 0.55;
            for (int h = 1; h <= tall; h++) {
                int bx = (int) Math.round(x + dx * h * spread);
                int bz = (int) Math.round(z + dz * h * spread);
                int by = y + h;
                if (!s.v.isFull(bx, by, bz)) {
                    s.set(bx, by, bz, h == tall ? tip : body);
                }
                // Small shelf/fan lobe near the top of taller branches.
                if (h == tall && tall >= 3) {
                    int fx = (int) Math.round(bx + dx);
                    int fz = (int) Math.round(bz + dz);
                    if (!s.v.isFull(fx, by, fz)) s.set(fx, by, fz, tip);
                }
            }
        }
    }

    /**
     * Builds a tall swaying kelp-like stalk from dry-safe blocks that never break without water.
     * {@code y} is the first block over the ground.
     */
    public static void kelpColumn(Sculpt s, int x, int y, int z, int height) {
        if (height <= 0) return;
        double phaseX = s.roll(x, y, z, 61) * Math.PI * 2;
        double phaseZ = s.roll(x, y, z, 62) * Math.PI * 2;
        if (s.v.isAir(x, y - 1, z)) s.set(x, y - 1, z, Blocks.DRIED_KELP_BLOCK);

        int prevX = x, prevZ = z;
        for (int h = 0; h < height; h++) {
            int py = y + h;
            double sway = Math.min(1.0, h / 4.0);
            int sx = x + (int) Math.round(Math.sin(phaseX + h * 0.42) * sway);
            int sz = z + (int) Math.round(Math.cos(phaseZ + h * 0.37) * sway);
            if (h > 0 && s.v.isFull(sx, py, sz)) break;

            boolean isTip = height >= 4 && h >= height - 2;
            Block stalk;
            if (isTip) {
                stalk = Blocks.PRISMARINE_WALL;
            } else if (h < 2 || Math.floorMod(h, 3) == 0) {
                stalk = Blocks.DRIED_KELP_BLOCK;
            } else if (Math.floorMod(h, 3) == 1) {
                stalk = Blocks.MOSS_BLOCK;
            } else {
                stalk = Blocks.GREEN_CONCRETE;
            }
            if (!s.v.isFull(sx, py, sz)) s.set(sx, py, sz, stalk);

            // Keep diagonal sway connected so the stalk never looks detached.
            if (h > 0 && (sx != prevX || sz != prevZ) && !s.v.isFull(prevX, py, prevZ)) {
                s.set(prevX, py, prevZ, isTip ? Blocks.PRISMARINE_WALL : Blocks.MOSS_BLOCK);
            }

            // Alternating leaf fronds along the mid-section of taller kelp.
            if (h >= 2 && h < height - 2 && Math.floorMod(h, 3) == 0) {
                int side = ((h / 3) & 1) == 0 ? 1 : -1;
                int fx = sx + (((h / 3) & 2) == 0 ? side : 0);
                int fz = sz + (((h / 3) & 2) == 0 ? 0 : side);
                if (!s.v.isFull(fx, py, fz)) {
                    s.set(fx, py, fz, Blocks.PRISMARINE_WALL);
                }
            }

            prevX = sx;
            prevZ = sz;
        }
    }
}

