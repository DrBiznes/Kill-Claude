package com.killclaude.rooms.style;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;

/**
 * The outdoor look of Cold Storage (docs/layers/cold_storage/README.md §1): "snow day. forever."
 * Snow over packed ice, banded snow/packed-ice/blue-ice glacier cliffs, spruce timber, brick-red
 * accents, and warm lantern light against the aurora night. Every block choice for the land is here.
 *
 * <p>No FallingBlock or PowderSnowBlock is used anywhere in this palette.
 */
public final class Frost {
    private Frost() {}

    public static final Mix SNOW = Mix.of(Blocks.SNOW_BLOCK);
    public static final Mix SOIL = Mix.of(Blocks.PACKED_ICE);
    public static final Mix PATH = Mix.of(Blocks.SNOW_BLOCK);
    public static final Mix PATH_EDGE = Mix.of(Blocks.SNOW_BLOCK);
    public static final Mix DECK = Mix.of(Blocks.SPRUCE_PLANKS);

    /** Horizontal wavy bands of snow, packed ice and blue ice for the stepped glacier walls. */
    public static final Mix GLACIER = (x, y, z, seed, depth) -> {
        double w = y + (Noise.at(901, x / 32.0, 0, z / 32.0) - 0.5) * 6.0
                + (Noise.at(902, x / 7.0, y / 5.0, z / 7.0) - 0.5) * 1.1;
        int band = Math.floorMod((int) Math.floor(w), 9);
        Block b = band < 4 ? Blocks.SNOW_BLOCK : band < 7 ? Blocks.PACKED_ICE : Blocks.BLUE_ICE;
        return b.defaultBlockState();
    };

    /** Ledges keep the glacier's bands so cliffs read as strata rather than speckles. */
    public static final Mix LEDGE = GLACIER;

    /** Warm spruce timber for huts, sheds and docks. */
    public static final Mix TIMBER = Mix.patches(Blocks.SPRUCE_PLANKS, 3, Blocks.STRIPPED_SPRUCE_WOOD, 1);

    /** Brick-red hull plating for the icebreaker and insulated doors. */
    public static final Mix HULL_RED = Mix.patches(Blocks.RED_TERRACOTTA, 3, Blocks.RED_CONCRETE, 2);

    /** Dark iron-black upper hull plating for the icebreaker. */
    public static final Mix HULL_BLACK = Mix.patches(Blocks.BLACK_CONCRETE, 3, Blocks.DEEPSLATE_TILES, 1);

    public static final Land.Skin SKIN = new Land.Skin(
            SNOW, SOIL, GLACIER, LEDGE, SNOW, SOIL, PATH, PATH_EDGE,
            Sculpt.slab(Blocks.SMOOTH_QUARTZ_SLAB, false), DECK);

    /**
     * A snow-laden spruce tree with persistent leaves and snow caps.
     * {@code y} is the first block over the ground.
     */
    public static void spruce(Sculpt s, int x, int y, int z, int height) {
        int h = Math.max(5, height);
        int skirt = Math.max(2, h / 4);
        for (int dy = -1; dy <= h - 2; dy++) {
            s.set(x, y + dy, z, Blocks.SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
        }
        int maxR = Math.max(2, (int) Math.ceil(h * 0.36));
        for (int dy = skirt; dy <= h; dy++) {
            double progress = (dy - skirt) / (double) Math.max(1, h - skirt);
            double tier = ((dy - skirt) % 2 == 0) ? 0.55 : -0.15;
            double r = Math.max(0.8, (1.0 - progress) * maxR + tier);
            int lim = (int) Math.ceil(r) + 1;
            for (int lx = -lim; lx <= lim; lx++) {
                for (int lz = -lim; lz <= lim; lz++) {
                    if (lx == 0 && lz == 0 && dy <= h - 2) continue;
                    double d = Math.hypot(lx, lz);
                    if (d <= r && s.v.isAir(x + lx, y + dy, z + lz)) {
                        s.set(x + lx, y + dy, z + lz, Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
                    }
                }
            }
        }
        if (s.v.isAir(x, y + h + 1, z)) {
            s.set(x, y + h + 1, z, Blocks.SPRUCE_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
        }
        // Dust exposed leaf tops with snow layers so every pine reads as snow-laden.
        int capLim = maxR + 2;
        for (int dy = skirt; dy <= h + 1; dy++) {
            for (int lx = -capLim; lx <= capLim; lx++) {
                for (int lz = -capLim; lz <= capLim; lz++) {
                    if (s.v.at(x + lx, y + dy, z + lz).is(Blocks.SPRUCE_LEAVES) && s.v.isAir(x + lx, y + dy + 1, z + lz)) {
                        s.set(x + lx, y + dy + 1, z + lz, Blocks.SNOW);
                    }
                }
            }
        }
    }

    /**
     * A warm lantern post on spruce fence (light level 15 at source, >= 10 at ground).
     * {@code y} is the first block over the ground.
     */
    public static void lamp(Sculpt s, int x, int y, int z) {
        s.set(x, y, z, Blocks.SPRUCE_FENCE);
        s.set(x, y + 1, z, Blocks.SPRUCE_FENCE);
        s.set(x, y + 2, z, Blocks.LANTERN);
    }
}
