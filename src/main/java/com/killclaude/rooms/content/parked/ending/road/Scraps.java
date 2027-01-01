package com.killclaude.rooms.content.parked.ending.road;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Frost;
import com.killclaude.rooms.style.Onb;
import net.minecraft.world.level.block.Blocks;

/** Pieces of every world Claude ever built, adrift on both sides of the road. Nobody gets to them. */
final class Scraps {
    private Scraps() {}

    /** How far apart along the road, on each side. */
    private static final int STEP = 23;

    static void scatter(Sculpt s) {
        int n = 0;
        for (int z = 20; z > LongWay.SHORE + 60; z -= STEP) {
            for (int side = -1; side <= 1; side += 2) {
                double far = 30 + s.roll(n, 0, side, 1) * 38;
                // The boulevard is wider, and has walls of its own.
                if (z < LongWay.BOULEVARD + 20) far += 14;
                int x = (int) (side * far), at = z + (int) (s.roll(n, 1, side, 2) * 12), floor = floor(z) - 14 + (int) (s.roll(n, 2, side, 3) * 30);
                piece(s, (n * 5 + (side > 0 ? 3 : 0)) % 9, x, floor, at);
                n++;
            }
        }
    }

    private static int floor(int z) {
        return z > LongWay.CRASH ? LongWay.HIGH : LongWay.LOW;
    }

    private static void piece(Sculpt s, int kind, int x, int y, int z) {
        switch (kind) {
            case 0 -> terrace(s, x, y, z);
            case 1 -> castle(s, x, y, z);
            case 2 -> glacier(s, x, y, z);
            case 3 -> cake(s, x, y, z);
            case 4 -> reef(s, x, y, z);
            case 5 -> forge(s, x, y, z);
            case 6 -> racks(s, x, y, z);
            case 7 -> painting(s, x, y, z);
            default -> dirtHouse(s, x, y, z);
        }
    }

    private static void terrace(Sculpt s, int x, int y, int z) {
        Stuff.rock(s, x, z, y, 9);
        Stuff.rock(s, x + 4, z - 3, y + 4, 5);
        Stuff.cottage(s, x - 5, y + 1, z - 2, 7, 6);
        Stuff.birch(s, x + 4, y + 5, z - 3, 5, Blocks.CHERRY_LEAVES);
    }

    private static void castle(Sculpt s, int x, int y, int z) {
        Mix sand = Mix.patches(Blocks.SMOOTH_SANDSTONE, 3, Blocks.CUT_SANDSTONE, 2);
        Stuff.rock(s, x, z, y, 8, Mix.of(Blocks.SMOOTH_SANDSTONE), Mix.patches(Blocks.SANDSTONE, 3, Blocks.TERRACOTTA, 1));
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 4, y + 1, y + 13), sand);
        for (int i = 0; i < 12; i++) {
            double a = i * Math.PI / 6;
            if (i % 2 == 0) s.box((int) Math.floor(x + 0.5 + Math.cos(a) * 4.4), y + 12, (int) Math.floor(z + 0.5 + Math.sin(a) * 4.4), (int) Math.floor(x + 0.5 + Math.cos(a) * 4.4), y + 15, (int) Math.floor(z + 0.5 + Math.sin(a) * 4.4), sand);
        }
        s.box(x, y + 13, z, x, y + 20, z, Blocks.STRIPPED_ACACIA_LOG);
        s.box(x + 1, y + 18, z, x + 4, y + 20, z, Blocks.YELLOW_WOOL);
    }

    private static void glacier(Sculpt s, int x, int y, int z) {
        Stuff.rock(s, x, z, y, 9, Frost.SNOW, Frost.GLACIER);
        s.fill(Sdf.cone(x + 2, z, 4.5, 0.6, y + 1, y + 17), Frost.GLACIER);
        s.fill(Sdf.cone(x - 4, z + 3, 2.5, 0.5, y + 1, y + 8), Frost.GLACIER);
    }

    static void cake(Sculpt s, double x, int y, double z) {
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 8, y - 5, y), Mix.of(Blocks.BROWN_TERRACOTTA));
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 8.4, y - 2, y - 2), Mix.of(Blocks.WHITE_CONCRETE));
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 8.4, y, y + 1), Mix.of(Blocks.PINK_CONCRETE));
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 5, y + 2, y + 6), Mix.of(Blocks.BROWN_TERRACOTTA));
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 5.4, y + 6, y + 7), Mix.of(Blocks.PINK_CONCRETE));
        s.fill(Sdf.sphere(x + 0.5, y + 9.5, z + 0.5, 2.2), Mix.of(Blocks.RED_CONCRETE));
    }

    private static void reef(Sculpt s, int x, int y, int z) {
        Stuff.rock(s, x, z, y, 8, Mix.patches(Blocks.PRISMARINE, 3, Blocks.DARK_PRISMARINE, 1), Mix.patches(Blocks.PRISMARINE, 2, Blocks.PRISMARINE_BRICKS, 1));
        for (int i = 0; i < 5; i++) {
            int cx = x - 5 + (int) (s.roll(i, x, z, 21) * 10), cz = z - 5 + (int) (s.roll(i, x, z, 22) * 10), high = 3 + (int) (s.roll(i, x, z, 23) * 6);
            Mix coral = Mix.of(i % 3 == 0 ? Blocks.DEAD_TUBE_CORAL_BLOCK : i % 3 == 1 ? Blocks.PINK_CONCRETE : Blocks.YELLOW_TERRACOTTA);
            s.box(cx, y + 1, cz, cx, y + high, cz, coral);
            s.box(cx - 1, y + high - 1, cz, cx + 2, y + high - 1, cz, coral);
        }
    }

    private static void forge(Sculpt s, int x, int y, int z) {
        Stuff.rock(s, x, z, y, 8, Mix.of(Blocks.SMOOTH_BASALT), Mix.patches(Blocks.SMOOTH_BASALT, 2, Blocks.BLACKSTONE, 2, Blocks.MAGMA_BLOCK, 1));
        s.fill(Sdf.cone(x + 0.5, z + 0.5, 6.5, 3, y + 1, y + 10), Mix.patches(Blocks.SMOOTH_BASALT, 3, Blocks.DEEPSLATE_BRICKS, 2));
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 2, y + 8, y + 10), Mix.of(Blocks.SHROOMLIGHT));
        s.box(x + 5, y + 1, z + 3, x + 6, y + 15, z + 4, Blocks.WAXED_CUT_COPPER);
    }

    private static void racks(Sculpt s, int x, int y, int z) {
        Stuff.rock(s, x, z, y, 9, Mix.of(Blocks.PODZOL), Mix.of(Blocks.ROOTED_DIRT));
        for (int row = -4; row <= 4; row += 4) {
            for (int i = -5; i <= 5; i++) {
                if (Math.hypot(i, row) > 6.5) continue;
                boolean rack = Math.floorMod(i, 3) != 0;
                s.box(x + i, y + 1, z + row, x + i, y + (rack ? 4 : 2), z + row, rack ? Blocks.IRON_BLOCK : Blocks.HAY_BLOCK);
                if (rack) s.set(x + i, y + 3, z + row, Blocks.VERDANT_FROGLIGHT);
            }
        }
    }

    private static void painting(Sculpt s, int x, int y, int z) {
        Stuff.rock(s, x, z, y, 6, Mix.of(Blocks.SMOOTH_STONE), Mix.of(Blocks.STONE));
        frame(s, x, y + 1, z, 5, 11, Blocks.CUT_SANDSTONE);
        // A picture of a hill with the sun over it.
        for (int i = -4; i <= 4; i++) for (int v = 1; v < 11; v++) {
            boolean hill = v < 4 + Math.cos(i * 0.6) * 2, sun = Math.hypot(i - 2, v - 8) < 1.6;
            s.set(x + i, y + 1 + v, z, hill ? Blocks.LIME_TERRACOTTA : sun ? Blocks.YELLOW_CONCRETE : Blocks.LIGHT_BLUE_TERRACOTTA);
        }
    }

    /** A picture frame that stands on the ground, {@code half} blocks to each side of its middle. Empty inside. */
    static void frame(Sculpt s, int x, int feet, int z, int half, int high, net.minecraft.world.level.block.Block wood) {
        s.box(x - half, feet, z, x + half, feet, z, wood);
        s.box(x - half, feet + high, z, x + half, feet + high, z, wood);
        s.box(x - half, feet, z, x - half, feet + high, z, wood);
        s.box(x + half, feet, z, x + half, feet + high, z, wood);
        for (int cx : new int[] {x - half, x + half}) for (int cy : new int[] {feet, feet + high}) s.set(cx, cy, z, Blocks.CHISELED_SANDSTONE);
    }

    /** His very first one, with the door on the roof (docs/STORY.md §1a). */
    private static void dirtHouse(Sculpt s, int x, int y, int z) {
        Stuff.rock(s, x, z, y, 7, Mix.of(Blocks.GRASS_BLOCK), Onb.SOIL);
        s.box(x - 3, y + 1, z - 3, x + 3, y + 5, z + 3, Blocks.DIRT);
        s.box(x - 1, y + 6, z, x - 1, y + 7, z, Blocks.OAK_PLANKS);
        s.box(x + 1, y + 6, z, x + 1, y + 7, z, Blocks.OAK_PLANKS);
        s.box(x - 1, y + 8, z, x + 1, y + 8, z, Blocks.OAK_PLANKS);
    }
}
