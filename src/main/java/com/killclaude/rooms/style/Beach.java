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
 * The outdoor look of layer 2, "the biggest sandcastle ever" (docs/layers/sandbox/README.md): pale sand, banded
 * terracotta where it was dug away, acacia for everything made of wood. Every block choice for the land is in this file.
 */
public final class Beach {
    private Beach() {}

    /** Sandstone under a skin of sand: nothing here can fall when a block next to it changes. */
    public static final Mix SAND = Mix.of(Blocks.SAND);
    public static final Mix SOIL = Mix.of(Blocks.SANDSTONE);
    public static final Mix PATH = Mix.patches(Blocks.SMOOTH_SANDSTONE, 5, Blocks.CUT_SANDSTONE, 2, Blocks.SMOOTH_SANDSTONE, 3);
    public static final Mix PATH_EDGE = Mix.of(Blocks.CUT_SANDSTONE);

    /** Wide level beds, clean, from pale at the rim to dark at the bottom. */
    public static final Mix ROCK = (x, y, z, seed, depth) -> {
        double w = y + lift(x, z) + (Noise.at(802, x / 7.0, y / 5.0, z / 7.0) - 0.5) * 1.2;
        Block b = w > 55 ? Blocks.SMOOTH_SANDSTONE : w > 51 ? Blocks.WHITE_TERRACOTTA : w > 46 ? Blocks.YELLOW_TERRACOTTA : w > 44 ? Blocks.WHITE_TERRACOTTA : w > 37 ? Blocks.ORANGE_TERRACOTTA
                : w > 35 ? Blocks.YELLOW_TERRACOTTA : w > 28 ? Blocks.TERRACOTTA : w > 26 ? Blocks.ORANGE_TERRACOTTA : Blocks.BROWN_TERRACOTTA;
        return b.defaultBlockState();
    };

    /** How much higher than usual the rock's beds are read here: they lie in long waves. */
    public static double lift(int x, int z) {
        return (Noise.at(801, x / 34.0, 0, z / 34.0) - 0.5) * 7;
    }

    /** Ledges below the rim keep the colour of their bed, so a wall reads as bands and not as speckles. */
    public static final Mix LEDGE = ROCK;

    /** What the castle is made of: damp sand, pressed into a mould, with the seams of each bucketful. */
    public static final Mix CASTLE = (x, y, z, seed, depth) -> {
        double n = Noise.at(811, x / 9.0, y / 5.0, z / 9.0);
        return (Math.floorMod(y, 12) == 0 ? Blocks.CUT_SANDSTONE : n > 0.62 ? Blocks.SANDSTONE : Blocks.SMOOTH_SANDSTONE).defaultBlockState();
    };

    /** Its battlements and the band under them: darker, or it is lost against the dunes. */
    public static final Mix CROWN = Mix.patches(Blocks.SMOOTH_RED_SANDSTONE, 3, Blocks.CUT_RED_SANDSTONE, 1);

    /** Planks of giant boards: long grain, whatever way they lie. */
    public static final Mix BOARD = (x, y, z, seed, depth) -> {
        double grain = Noise.at(821, (x + z) / 40.0, y / 1.7, 0);
        return (Math.floorMod(y, 16) == 0 ? Blocks.STRIPPED_DARK_OAK_WOOD : grain > 0.66 ? Blocks.STRIPPED_ACACIA_WOOD : Blocks.ACACIA_PLANKS).defaultBlockState();
    };

    public static final Land.Skin SKIN = new Land.Skin(SAND, SOIL, ROCK, LEDGE, SAND, SAND, PATH, PATH_EDGE, Sculpt.slab(Blocks.SMOOTH_SANDSTONE_SLAB, false), Mix.of(Blocks.ACACIA_PLANKS));

    /** An acacia: a bent trunk and one or two flat crowns. {@code y} is the first block over the ground. */
    public static void acacia(Sculpt s, int x, int y, int z, int height) {
        double way = s.roll(x, y, z, 31) * Math.PI * 2;
        for (int arm = 0; arm < 2; arm++) {
            int top = height - arm * 3;
            double dx = Math.cos(way + arm * 2.6), dz = Math.sin(way + arm * 2.6);
            int ex = x, ez = z;
            for (int h = -1; h <= top; h++) {
                double out = Math.max(0, h - height * 0.4) * 0.9;
                ex = (int) Math.round(x + dx * out);
                ez = (int) Math.round(z + dz * out);
                s.set(ex, y + h, ez, Blocks.ACACIA_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y));
            }
            double r = 4.6 - arm * 1.2;
            for (int lx = -5; lx <= 5; lx++) for (int lz = -5; lz <= 5; lz++) for (int h = 0; h < 2; h++) {
                if (Math.hypot(lx, lz) < r - h * 1.8 && s.v.isAir(ex + lx, y + top + h, ez + lz)) {
                    s.set(ex + lx, y + top + h, ez + lz, Blocks.ACACIA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
                }
            }
        }
    }
}
