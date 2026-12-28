package com.killclaude.rooms.content.cache;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.CachePalette;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** What grows and lies on the sand and is bigger than a player: table corals, brain corals, pipes, clams, boulders. Built last, on ground nobody else uses. */
final class CacheReef {
    private CacheReef() {}

    /** Body and rim. One colour to a place (README §1). Solid blocks, because real coral dies in the dry. */
    private static final Block[][] COLORS = {
            {Blocks.PINK_TERRACOTTA, Blocks.PINK_CONCRETE}, {Blocks.YELLOW_TERRACOTTA, Blocks.HONEYCOMB_BLOCK}, {Blocks.RED_TERRACOTTA, Blocks.ORANGE_TERRACOTTA}, {Blocks.MAGENTA_TERRACOTTA, Blocks.PURPLE_TERRACOTTA}};

    static void build(Sculpt s, Land land) {
        // Gardens at the foot of the wall: a big table in each, and what lives in its shade.
        for (int i = 0; i < 40; i++) {
            double a = Math.PI * 2 * i / 40 + (s.roll(i, 0, 0, 101) - 0.5) * 0.1, r = 114 + s.roll(i, 0, 0, 102) * 18;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            Block[] color = COLORS[Math.floorMod(i / 3, COLORS.length)];
            switch (i % 3) {
                case 0 -> { if (free(s, land, x, z, 5)) table(s, x, foot(land, x, z, 2), z, 3.6 + s.roll(i, 0, 0, 103) * 2, 4 + (int) (s.roll(i, 0, 0, 104) * 4), color); }
                case 1 -> { if (free(s, land, x, z, 4)) brain(s, x, foot(land, x, z, 3), z, 2.4 + s.roll(i, 0, 0, 105) * 1.8, color); }
                default -> { if (free(s, land, x, z, 3)) pipes(s, x, z, land, color); }
            }
        }
        // Boulders of the same rock as the walls, alone or in twos, where the sand is widest.
        for (int i = 0; i < 46; i++) {
            double a = s.roll(i, 1, 0, 111) * Math.PI * 2, r = 70 + s.roll(i, 2, 0, 112) * 46, big = 1.8 + s.roll(i, 3, 0, 113) * 2.4;
            int x = (int) Math.round(Math.cos(a) * r), z = (int) Math.round(Math.sin(a) * r);
            if (!free(s, land, x, z, (int) Math.ceil(big) + 2)) continue;
            int y = foot(land, x, z, 2);
            s.fill(Sdf.ellipsoid(x + 0.5, y + 0.2, z + 0.5, big * 1.25, big * 0.95, big).rough(131 + i, 3, 0.9), CachePalette.ROCK);
        }
        for (int[] at : new int[][] {{70, 84}, {-60, 104}, {-50, 24 + 50}, {82, -62}, {-34, -74}}) if (free(s, land, at[0], at[1], 4)) clam(s, at[0], land.top(at[0], at[1]), at[1]);
    }

    /** Whether nothing stands in this circle, and nobody needs it: no plot, no path, no chest spot. */
    private static boolean free(Sculpt s, Land land, int x, int z, int r) {
        if (Cache.nearAnyPlot(x, z, r + 2) || Cache.calm(x, z) < 1 || Math.hypot(x, z) > Cache.CAVERN_RADIUS - 5 || z > 90 && Math.abs(x) < 14 + r) return false;
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (Math.hypot(dx, dz) > r + 0.5) continue;
            int y = land.top(x + dx, z + dz);
            if (y == Land.NONE || land.paved(x + dx, z + dz) || land.kept(x + dx, z + dz) > 0.1) return false;
            for (int up = 1; up <= 9; up++) if (s.v.isFull(x + dx, y + up, z + dz) || !s.v.isAir(x + dx, y + up, z + dz)) return false;
        }
        return true;
    }

    /** The lowest ground round here, so that nothing floats. */
    private static int foot(Land land, int x, int z, int r) {
        int low = Integer.MAX_VALUE;
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) low = Math.min(low, land.top(x + dx, z + dz));
        return low;
    }

    private static void table(Sculpt s, int x, int y, int z, double wide, int tall, Block[] color) {
        s.fill(Sdf.lathe(x + 0.5, z + 0.5, 3, y, y + tall, h -> 0.9 + 1.4 * Math.pow(Math.abs((h - y) / tall - 0.45), 2) * 4), Mix.of(color[0]));
        double tilt = (s.roll(x, y, z, 121) - 0.5) * 0.24;
        s.fillAir(Sdf.of(new double[] {x - 8, y + tall - 2, z - 8, x + 9, y + tall + 4, z + 9}, (px, py, pz) -> {
            double dx = px - x - 0.5, dz = pz - z - 0.5, r = Math.hypot(dx, dz) + Math.sin(Math.atan2(dz, dx) * 5) * 0.5;
            return Math.max(r - wide, Math.abs(py - (y + tall + 0.6 + dx * tilt)) - 0.62);
        }), (px, py, pz, seed, depth) -> (Math.hypot(px - x, pz - z) > wide - 1.3 ? color[1] : color[0]).defaultBlockState());
    }

    private static void brain(Sculpt s, int x, int y, int z, double r, Block[] color) {
        s.fill(Sdf.ellipsoid(x + 0.5, y + 0.5, z + 0.5, r * 1.15, r, r), (px, py, pz, seed, depth) -> (Math.floorMod(px + (int) Math.round(Math.sin(pz * 1.1 + py) * 1.2), 3) == 0 ? color[1] : color[0]).defaultBlockState());
    }

    private static void pipes(Sculpt s, int x, int z, Land land, Block[] color) {
        for (int i = 0; i < 6; i++) {
            int px = x + (int) Math.round(Math.cos(i * 2.4) * (0.8 + i * 0.35)), pz = z + (int) Math.round(Math.sin(i * 2.4) * (0.8 + i * 0.35)), y = land.top(px, pz), tall = 6 - i / 2 + (int) (s.roll(px, i, pz, 122) * 3);
            s.box(px, y, pz, px, y + tall, pz, color[0]);
            s.set(px, y + tall, pz, color[1]);
        }
    }

    /** Half open, with a pearl that shines. */
    private static void clam(Sculpt s, int x, int y, int z) {
        Mix shell = (px, py, pz, seed, depth) -> (Math.floorMod((int) Math.round(Math.atan2(pz - z + 2.5, px - x) * 7), 2) == 0 ? Blocks.CALCITE : Blocks.SMOOTH_SANDSTONE).defaultBlockState();
        s.fill(Sdf.ellipsoid(x + 0.5, y + 1.2, z + 0.5, 3.4, 1.3, 2.7), shell);
        s.carve(Sdf.ellipsoid(x + 0.5, y + 2.4, z + 0.5, 2.5, 1, 1.9));
        s.fillAir(Sdf.tube(0.8, new Vec3(x - 2.6, y + 2, z + 2.4), new Vec3(x - 1.8, y + 4.4, z + 3), new Vec3(x + 0.5, y + 5.2, z + 3), new Vec3(x + 2.8, y + 4.4, z + 3), new Vec3(x + 3.6, y + 2, z + 2.4)), shell);
        s.fillAir(Sdf.box(x - 1, y + 2, z + 2.5, x + 2, y + 5, z + 3.5), shell);
        s.set(x, y + 2, z, Blocks.PEARLESCENT_FROGLIGHT);
    }
}
