package com.killclaude.rooms.content.frontier;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * What The Frontier is made of: red sand, terracotta in level bands, spruce. The fins and arches are the dark reds, the Rim is
 * pale with white on top, so the two never run together. Nothing here is sandstone: that is The Sandbox's.
 */
public final class Mesa {
    private Mesa() {}

    /** Where the Rim's pale rock takes over from the red of the open ground, going north. */
    private static final double PALE_FROM = -84;

    /** How much higher than usual the beds are read here: they lie in long waves. */
    private static double lift(int x, int z) {
        return (Noise.at(0xF1, x / 46.0, 0, z / 46.0) - 0.5) * 6;
    }

    private static Block dark(double h) {
        return h < 0 ? Blocks.TERRACOTTA : h < 7 ? Blocks.RED_TERRACOTTA : h < 9 ? Blocks.BROWN_TERRACOTTA : h < 19 ? Blocks.RED_TERRACOTTA : h < 22 ? Blocks.ORANGE_TERRACOTTA
                : h < 33 ? Blocks.TERRACOTTA : h < 35 ? Blocks.BROWN_TERRACOTTA : h < 46 ? Blocks.RED_TERRACOTTA : h < 49 ? Blocks.TERRACOTTA : Blocks.ORANGE_TERRACOTTA;
    }

    private static Block pale(double h) {
        return h < 9 ? Blocks.TERRACOTTA : h < 12 ? Blocks.RED_TERRACOTTA : h < 29 ? Blocks.ORANGE_TERRACOTTA : h < 32 ? Blocks.TERRACOTTA : h < 49 ? Blocks.PINK_TERRACOTTA
                : h < 52 ? Blocks.ORANGE_TERRACOTTA : h < 68 ? Blocks.WHITE_TERRACOTTA : h < 70 ? Blocks.PINK_TERRACOTTA : h < 87 ? Blocks.WHITE_TERRACOTTA : Blocks.CALCITE;
    }

    /** Level beds, clean, the same all the way along a wall. */
    static final Mix ROCK = (x, y, z, seed, depth) -> {
        double h = y - Frontier.FLOOR + lift(x, z) + (Noise.at(0xF2, x / 9.0, y / 5.0, z / 9.0) - 0.5) * 1.4;
        boolean rim = z + (Noise.at(0xF3, x / 30.0, 0, z / 30.0) - 0.5) * 10 < PALE_FROM;
        if (!rim) return dark(h).defaultBlockState();
        // Dark streaks down the pale faces, where water runs off the top.
        boolean streak = h > 40 && h < 86 && Noise.at(0xF4, x / 2.3, y / 60.0, z / 2.3) > 0.8;
        return (streak ? Blocks.TERRACOTTA : pale(h)).defaultBlockState();
    };

    /** Red sand with bare, packed patches. Up on the Rim it is the white rock itself. */
    static final Mix GROUND = (x, y, z, seed, depth) -> {
        if (y > Frontier.FLOOR + 40) return (Noise.at(0xF5, x / 11.0, 0, z / 11.0) > 0.6 ? Blocks.WHITE_TERRACOTTA : Blocks.CALCITE).defaultBlockState();
        double far = Math.max(Math.abs(x), Math.abs(z));
        // The edge: hotter and paler until it is glare.
        if (far > Frontier.EDGE - 4 + Noise.at(0xF6, x / 13.0, 0, z / 13.0) * 8) return (far > Frontier.EDGE + 12 ? Blocks.WHITE_CONCRETE : Blocks.WHITE_TERRACOTTA).defaultBlockState();
        double n = Noise.at(0xF7, x / 19.0, 0, z / 19.0);
        return (n > 0.7 ? Blocks.TERRACOTTA : n < 0.24 ? Blocks.COARSE_DIRT : Blocks.RED_SAND).defaultBlockState();
    };

    static final Mix SOIL = Mix.of(Blocks.TERRACOTTA);
    /** Packed red earth: what a street, a yard and a fight's floor are made of. */
    public static final Mix EARTH = Mix.patches(Blocks.PACKED_MUD, 5, Blocks.TERRACOTTA, 2, Blocks.COARSE_DIRT, 2);
    static final Mix EARTH_EDGE = Mix.patches(Blocks.TERRACOTTA, 3, Blocks.PACKED_MUD, 1);
    static final Mix BALLAST = Mix.uniform(Blocks.GRAVEL, 3, Blocks.COBBLESTONE, 2, Blocks.ANDESITE, 1);
    public static final Mix PLANKS = Mix.patches(Blocks.SPRUCE_PLANKS, 5, Blocks.STRIPPED_SPRUCE_WOOD, 1);

    static final Land.Skin SKIN = new Land.Skin(GROUND, SOIL, ROCK, ROCK, GROUND, Mix.of(Blocks.TERRACOTTA), EARTH, EARTH_EDGE, Sculpt.slab(Blocks.MUD_BRICK_SLAB, false), PLANKS);
}
