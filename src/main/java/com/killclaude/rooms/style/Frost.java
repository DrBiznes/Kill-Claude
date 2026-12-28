package com.killclaude.rooms.style;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;

/**
 * The outdoor look of Cold Storage (docs/layers/cold_storage/README.md §1): "snow day. forever."
 * Snow over packed ice, calm pale packed-ice glacier cliffs with sparse blue-ice cracks, spruce timber,
 * brick-red accents, and warm lantern light against the aurora night. Every block choice for the land is here.
 *
 * <p>No FallingBlock or PowderSnowBlock is used anywhere in this palette.
 */
public final class Frost {
    private Frost() {}

    public static final Mix SNOW = Mix.of(Blocks.SNOW_BLOCK);
    public static final Mix SOIL = Mix.of(Blocks.PACKED_ICE);
    /** Trodden snow, a little gray, so a path is seen on the white shore. On the lake the ice shows it up already. */
    public static final Mix PATH = (x, y, z, seed, depth) -> (y > 60 && Noise.at(904, x / 2.5, y, z / 2.5) < 0.9 ? Blocks.CALCITE : Blocks.SNOW_BLOCK).defaultBlockState();
    public static final Mix PATH_EDGE = Mix.of(Blocks.SNOW_BLOCK);
    public static final Mix DECK = Mix.of(Blocks.SPRUCE_PLANKS);

    /**
     * Calm pale packed-ice glacier walls with rare deep blue-ice cracks and hollows (< 10% of the face,
     * vertically stretched so there are never horizontal stripes).
     */
    public static final Mix GLACIER = (x, y, z, seed, depth) -> {
        double warp = (Noise.at(903, x / 16.0, y / 22.0, z / 16.0) - 0.5) * 3.5;
        double ridge = Math.abs(Noise.at(901, (x + warp) / 10.0, y / 26.0, (z - warp) / 10.0) - 0.5);
        double hollow = Noise.at(902, x / 18.0, y / 18.0, z / 18.0);
        boolean crack = (ridge < 0.042 && hollow < 0.43) || hollow < 0.16;
        return (crack ? Blocks.BLUE_ICE : Blocks.PACKED_ICE).defaultBlockState();
    };

    /** Cliff ledges stay calm pale packed ice so walls stay quiet and the four snow shelves read clearly. */
    public static final Mix LEDGE = Mix.of(Blocks.PACKED_ICE);

    /** Warm spruce timber for huts, sheds and docks. */
    public static final Mix TIMBER = Mix.patches(Blocks.SPRUCE_PLANKS, 3, Blocks.STRIPPED_SPRUCE_WOOD, 1);

    /** Brick-red hull plating for the icebreaker and insulated doors. */
    public static final Mix HULL_RED = Mix.patches(Blocks.RED_TERRACOTTA, 3, Blocks.RED_CONCRETE, 2);

    /** Dark iron-black upper hull plating for the icebreaker. */
    public static final Mix HULL_BLACK = Mix.patches(Blocks.BLACK_CONCRETE, 3, Blocks.DEEPSLATE_TILES, 1);

    public static final Land.Skin SKIN = new Land.Skin(
            SNOW, SOIL, GLACIER, LEDGE, SNOW, SOIL, PATH, PATH_EDGE,
            Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS, 5), DECK);

    /** The gray granite of the coast, dusted with snow, and streets of trodden cobbles. */
    public static final Mix GRANITE = (x, y, z, seed, depth) -> {
        double n = Noise.at(905, x / 7.0, y / 4.0, z / 7.0) + (Noise.at(906, x / 2.0, y / 2.0, z / 2.0) - 0.5) * 0.25;
        return (n < 0.3 ? Blocks.TUFF : n < 0.55 ? Blocks.STONE : n < 0.74 ? Blocks.ANDESITE : Blocks.SNOW_BLOCK).defaultBlockState();
    };
    public static final Mix COBBLES = (x, y, z, seed, depth) -> {
        double n = Noise.at(907, x / 3.0, y, z / 3.0);
        return (y <= 60 || n > 0.62 ? Blocks.SNOW_BLOCK : n > 0.42 ? Blocks.ANDESITE : Blocks.COBBLESTONE).defaultBlockState();
    };

    public static final Land.Skin HARBOR = new Land.Skin(
            SNOW, Mix.of(Blocks.STONE), GRANITE, Mix.of(Blocks.SNOW_BLOCK), SNOW, SOIL, COBBLES, PATH_EDGE,
            Blocks.SNOW.defaultBlockState().setValue(net.minecraft.world.level.block.SnowLayerBlock.LAYERS, 5), DECK);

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
