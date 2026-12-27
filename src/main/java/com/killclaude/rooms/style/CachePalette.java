package com.killclaude.rooms.style;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.world.level.block.Blocks;

/**
 * The Cache palette (docs/layers/cache/README.md §1): pale sand over sandstone, prismarine and stone
 * in wide horizontal beds, dark oak wood, gold chest accents, copper machine accents, coral clusters, kelp.
 */
public final class CachePalette {
    private CachePalette() {}

    public static final Mix SAND = Mix.of(Blocks.SAND);
    public static final Mix SOIL = Mix.of(Blocks.SANDSTONE);
    public static final Mix PATH = Mix.patches(Blocks.SMOOTH_SANDSTONE, 5, Blocks.CUT_SANDSTONE, 2);
    public static final Mix PATH_EDGE = Mix.of(Blocks.CUT_SANDSTONE);
    public static final Mix ROCK = Mix.of(Blocks.PRISMARINE);
    public static final Mix LEDGE = Mix.of(Blocks.STONE);
    public static final Mix CEILING = Mix.of(Blocks.DARK_PRISMARINE);
    public static final Mix PLANK = Mix.of(Blocks.DARK_OAK_PLANKS);
    public static final Mix CHEST_WOOD = Mix.of(Blocks.DARK_OAK_PLANKS);
    public static final Mix CHEST_GOLD = Mix.of(Blocks.GOLD_BLOCK);
    public static final Mix COPPER = Mix.of(Blocks.COPPER_BLOCK);
    public static final Mix CHAIN = Mix.of(Blocks.DEEPSLATE_BRICKS);

    public static final Land.Skin SKIN = new Land.Skin(
            SAND, SOIL, ROCK, LEDGE, SAND, SAND, PATH, PATH_EDGE,
            Sculpt.slab(Blocks.SMOOTH_SANDSTONE_SLAB, false), PLANK);

    public static void coralCluster(Sculpt s, int x, int y, int z, int variant) {}
    public static void kelpColumn(Sculpt s, int x, int y, int z, int height) {}
}
