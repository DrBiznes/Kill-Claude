package com.killclaude.rooms.content.cold_storage;

import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Cottage;
import com.killclaude.rooms.style.Frost;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.phys.Vec3;

/** What makes Cold Storage's open land a place where people spend a snow day: soft drifts, ice pushed up on the lake, fires to sit at, things left lying about. */
final class ColdDetails {
    private ColdDetails() {}

    /**
     * Snow doesn't lie in steps of a whole block: between two heights it has half steps. Before anything is built, so that
     * whoever levels a place takes it away again. Roads have their own half steps.
     */
    static void drifts(Sculpt s, Land land) {
        for (int x = -ColdStorage.BOWL; x <= ColdStorage.BOWL; x++) {
            for (int z = -ColdStorage.BOWL; z <= ColdStorage.BOWL; z++) {
                int y = land.top(x, z);
                if (y == Land.NONE || y < ColdStorage.LAKE || land.paved(x, z) || land.onPlot(x, z) || land.toRoad(x, z) < 3.6 || Math.hypot(x, z) < ColdStorage.ARENA_EDGE + 1) continue;
                // Whoever walks up to a place stands on flat ground.
                int cx = x, cz = z;
                if (ColdStorage.PLOTS.stream().anyMatch(p -> Math.abs(p.approach().getX() - cx) <= 1 && Math.abs(p.approach().getZ() - cz) <= 1)) continue;
                // Half a block at a time: finer layers make a slope look like scales.
                if (land.part(x, z) < 0.51 || land.relief(x, z, 1) > 2 || !s.v.isFull(x, y, z) || !s.v.isAir(x, y + 1, z)) continue;
                // On the lake's edge as well, or the ice would end in a wall.
                s.set(x, y, z, Blocks.SNOW_BLOCK);
                s.set(x, y + 1, z, Blocks.SNOW.defaultBlockState().setValue(SnowLayerBlock.LAYERS, 4));
            }
        }
    }

    static void build(Site site, Sculpt s, Land land) {
        int[][] ridges = {{26, 70, 4}, {-44, 64, 3}, {60, 38, 4}, {-66, 8, 3}, {66, 18, 3}, {-20, 46, 3}, {-46, 8, 3}, {-14, -42, 3}, {30, 56, 3}, {-68, 52, 4}, {-34, 26, 4}};
        for (int[] r : ridges) ridge(s, land, r[0], r[1], r[2]);
        fire(s, land, -15, 128);
        fire(s, land, 18, 100);
        fire(s, land, -78, 82);
        fire(s, land, 82, 54);
        fire(s, land, -84, -8);
        snowman(s, land, 12, 122, 0, Blocks.RED_CARPET);
        snowman(s, land, 16, 124, 1, Blocks.LIGHT_BLUE_CARPET);
        snowman(s, land, -48, 88, 0, Blocks.YELLOW_CARPET);
        snowman(s, land, 72, 98, 1, Blocks.GREEN_CARPET);
        sled(s, land, 13, 131, Blocks.RED_WOOL);
        sled(s, land, -12, 118, Blocks.YELLOW_WOOL);
        sled(s, land, -92, 74, Blocks.LIGHT_BLUE_WOOL);
        fishing(s, land, -36, 40);
        fishing(s, land, 48, 58);
        fishing(s, land, 72, 4);
        double[][] walks = {{4, 68, 96, -40, 66, 60}, {0, 62.7, 70, 30, 62, 50}, {-24, 66.7, 100, -80, 66, 70}, {26, 66.7, 100, 90, 68, 66}, {-60, 62.7, 32, -72, 60, 20}, {-92, 66.7, 80, -106, 70, 79}, {-50, 63, -58, -72, 74, -68},
                {52, 63, -72, 39, 82, -88}, {66, 86, 34, 38, 61, -18}, {52, 63, 12, 92, 72, -14}};
        for (int i = 0; i < walks.length; i++) {
            double[] w = walks[i];
            site.camera("walk_" + (i + 1), w[0], w[1], w[2], w[3], w[4], w[5]);
        }
    }

    /** Whether the ground is one height here and nobody needs it, r to each side. The height, or {@link Land#NONE}. */
    private static int free(Sculpt s, Land land, int x, int z, int r) {
        int y = land.top(x, z);
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (land.top(x + dx, z + dz) != y || land.toRoad(x + dx, z + dz) < 3.4 || land.onPlot(x + dx, z + dz) || !s.v.isFull(x + dx, y, z + dz)) return Land.NONE;
            Block above = s.v.at(x + dx, y + 1, z + dz).getBlock();
            if (above != Blocks.AIR && above != Blocks.SNOW) return Land.NONE;
        }
        return y;
    }

    /** The nearest free place, with the drifts swept off. */
    private static int[] spot(Sculpt s, Land land, int x, int z, int r) {
        for (int away = 0; away < 10; away++) for (int dx = -away; dx <= away; dx++) for (int dz = -away; dz <= away; dz++) {
            if (Math.max(Math.abs(dx), Math.abs(dz)) != away) continue;
            int y = free(s, land, x + dx, z + dz, r);
            if (y == Land.NONE || ColdSecrets.near(x + dx, z + dz) || ColdSled.near(x + dx, z + dz) || Curling.near(x + dx, z + dz) || ColdFinds.near(x + dx, z + dz, r + 2)) continue;
            s.clear(x + dx - r, y + 1, z + dz - r, x + dx + r, y + 1, z + dz + r);
            return new int[] {x + dx, y, z + dz};
        }
        return null;
    }

    /** Where two plates of ice met: slabs pushed up on end, leaning all one way. To hide behind and to slide round. */
    private static void ridge(Sculpt s, Land land, int x, int z, int r) {
        int[] at = spot(s, land, x, z, r);
        if (at == null) return;
        double turn = s.roll(x, 0, z, 81) * Math.PI;
        for (int i = -1; i <= 1; i++) {
            double cx = at[0] + 0.5 + Math.cos(turn) * i * (r - 1), cz = at[2] + 0.5 + Math.sin(turn) * i * (r - 1), tall = 2.5 + s.roll(x + i, 1, z, 82) * 2.5;
            Vec3 foot = new Vec3(cx, at[1] - 0.5, cz), tip = foot.add(-Math.sin(turn) * tall * 0.45, tall, Math.cos(turn) * tall * 0.45);
            s.fillAir(Sdf.capsule(foot, tip, 1.15), Frost.GLACIER);
        }
    }

    /** A fire with logs to sit on. */
    private static void fire(Sculpt s, Land land, int x, int z) {
        int[] p = spot(s, land, x, z, 3);
        if (p == null) return;
        int f = p[1] + 1;
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) s.set(p[0] + dx, p[1], p[2] + dz, dx == 0 && dz == 0 ? Blocks.COBBLESTONE : Blocks.STONE);
        s.set(p[0], f, p[2], Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, false));
        for (int k = -1; k <= 1; k++) {
            s.set(p[0] + k, f, p[2] - 3, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            s.set(p[0] - 3, f, p[2] + k, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        }
        Cottage.bench(s, p[0], f, p[2] + 3, Direction.NORTH);
    }

    /** One that somebody finished, unlike the big one. Wool under the head: a pumpkin on two blocks of snow comes alive. */
    private static void snowman(Sculpt s, Land land, int x, int z, int small, Block scarf) {
        int[] p = spot(s, land, x, z, 1);
        if (p == null) return;
        int f = p[1] + 1;
        if (small == 0) s.box(p[0] - 1, f, p[2] - 1, p[0] + 1, f + 1, p[2] + 1, Blocks.SNOW_BLOCK);
        else s.set(p[0], f, p[2], Blocks.WHITE_WOOL);
        int neck = small == 0 ? f + 2 : f + 1;
        if (small == 0) for (int side = -1; side <= 1; side += 2) {
            s.set(p[0] + side, neck, p[2], scarf);
            s.set(p[0], neck, p[2] + side, scarf);
        }
        s.set(p[0], neck, p[2], Blocks.WHITE_WOOL);
        s.set(p[0], neck + 1, p[2], Sculpt.facing(Blocks.CARVED_PUMPKIN, Direction.NORTH));
        if (small == 1) s.set(p[0], neck + 2, p[2], scarf);
    }

    private static void sled(Sculpt s, Land land, int x, int z, Block seat) {
        int[] p = spot(s, land, x, z, 2);
        if (p == null) return;
        int f = p[1] + 1;
        for (int dz = -1; dz <= 1; dz++) s.set(p[0], f, p[2] + dz, Sculpt.slab(Blocks.SPRUCE_SLAB, false));
        s.set(p[0], f, p[2] + 2, Sculpt.stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH, false));
        s.set(p[0] + 1, f, p[2], Sculpt.slab(Blocks.SPRUCE_SLAB, false));
        s.set(p[0] + 1, f, p[2] - 1, seat);
    }

    /** A hole in the ice, a stool and a lantern. */
    private static void fishing(Sculpt s, Land land, int x, int z) {
        int[] p = spot(s, land, x, z, 2);
        if (p == null) return;
        int f = p[1] + 1;
        for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) if (Math.abs(dx) + Math.abs(dz) < 4) s.set(p[0] + dx, p[1], p[2] + dz, Blocks.SNOW_BLOCK);
        s.set(p[0], p[1], p[2], Blocks.WATER);
        s.set(p[0], p[1] - 1, p[2], Blocks.BLACK_CONCRETE);
        s.set(p[0], f, p[2] + 2, Sculpt.facing(Blocks.BARREL, Direction.UP));
        s.set(p[0] + 1, f, p[2] + 2, Blocks.LANTERN);
        s.set(p[0] - 1, f, p[2] + 1, Sculpt.slab(Blocks.SPRUCE_SLAB, false));
    }
}
