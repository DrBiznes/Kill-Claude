package com.killclaude.rooms.content.cache;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.CachePalette;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.phys.Vec3;

/**
 * What Claude is still busy with in The Cache, and what the renovation did to it (docs/STORY.md §3 and §3a,
 * docs/layers/cache/README.md §10). Each stands on the ground as it finds it: to move one, change its numbers here.
 */
final class CacheWorks {
    private CacheWorks() {}

    private static final int REEF_X = -52, REEF_Z = 126, SERPENT_X = 0, SERPENT_Z = -76, LABELS_X = 50, LABELS_Z = 82, PUDDLE_X = -80, PUDDLE_Z = 78, COPIES_X = 84, COPIES_Z = 22, PIER_X = -72, PIER_Z = 28;

    /** Ground these need level: x, z, radius. */
    static final List<int[]> KEPT = List.of(new int[] {REEF_X, REEF_Z - 8, 9}, new int[] {-20, SERPENT_Z, 6}, new int[] {-6, SERPENT_Z, 8}, new int[] {10, SERPENT_Z, 8}, new int[] {25, SERPENT_Z, 7},
            new int[] {LABELS_X, LABELS_Z, 5}, new int[] {PUDDLE_X, PUDDLE_Z, 7}, new int[] {COPIES_X + 8, COPIES_Z, 9}, new int[] {COPIES_X, COPIES_Z, 5}, new int[] {PIER_X - 4, PIER_Z, 7}, new int[] {PIER_X - 14, PIER_Z, 7});

    static void build(Site site, Sculpt s) {
        paintedReef(site, s);
        serpent(site, s);
        labels(site, s);
        puddle(site, s);
        copies(site, s);
        pier(site, s);
        hullPatch(site, s);
    }

    private static int ground(Sculpt s, int x, int z) {
        return s.top(x, z, 70, 30);
    }

    // ---- Claude is still building --------------------------------------------------------------------

    /** A reef, white as chalk. He paints it, and has got as far as his ladder reaches. */
    private static void paintedReef(Site site, Sculpt s) {
        int g = ground(s, REEF_X, REEF_Z - 9), line = g + 6;
        Sdf reef = Sdf.ellipsoid(REEF_X, g, REEF_Z, 9, 7, 6).union(Sdf.ellipsoid(REEF_X + 6, g + 2, REEF_Z + 2, 5, 11, 5)).union(Sdf.ellipsoid(REEF_X - 7, g + 1, REEF_Z + 2, 4.5, 8, 5)).rough(77, 5, 1.6);
        s.fill(reef, (x, y, z, seed, depth) -> {
            if (y > line + (x + z & 1)) return Blocks.CALCITE.defaultBlockState();
            // One colour to each swelling.
            Block paint = x > REEF_X + 2 ? Blocks.PINK_TERRACOTTA : x < REEF_X - 4 ? Blocks.YELLOW_TERRACOTTA : Blocks.ORANGE_TERRACOTTA;
            return paint.defaultBlockState();
        });
        for (int i = 0; i < 3; i++) {
            int x = REEF_X - 6 + i * 6, y = s.top(x, REEF_Z + 1, g + 20, g);
            s.box(x, y + 1, REEF_Z + 1, x, y + 3, REEF_Z + 1, Blocks.CALCITE);
            s.set(x - 1, y + 3, REEF_Z + 1, Blocks.CALCITE);
        }
        // The ladder on its own two posts, and his pots.
        int lz = REEF_Z - 8, lx = REEF_X + 2;
        s.box(lx, g + 1, lz, lx, g + 6, lz, Blocks.STRIPPED_SPRUCE_LOG);
        for (int y = g + 1; y <= g + 6; y++) s.set(lx, y, lz - 1, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.NORTH));
        s.box(lx - 1, g + 6, lz, lx + 1, g + 6, lz + 1, Sculpt.slab(Blocks.SPRUCE_SLAB, true));
        Block[] pots = {Blocks.PINK_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.ORANGE_TERRACOTTA};
        for (int i = 0; i < 3; i++) {
            int px = lx - 6 + i * 2, pz = lz - 1;
            s.set(px, ground(s, px, pz) + 1, pz, pots[i]);
        }
        s.set(lx + 3, ground(s, lx + 3, lz - 1) + 1, lz - 1, Blocks.LANTERN);
        s.chat(lx - 4, ground(s, lx - 4, lz - 4) + 1, lz - 4, "killclaude.sign.cache.reef");
        site.camera("reef", REEF_X + 14, g + 7, REEF_Z - 24, REEF_X, g + 5, REEF_Z);
    }

    /** Half a sea serpent, coming up out of the sand three times. The other half is still in parts. */
    private static void serpent(Site site, Sculpt s) {
        int g = Cache.SAND;
        Mix skin = (x, y, z, seed, depth) -> {
            double along = Math.atan2(y - g, x - SERPENT_X) * 9;
            boolean belly = Math.hypot((x - SERPENT_X + 200) % 16 - 8, y - g) < 5.2;
            return (belly ? Blocks.SANDSTONE : Math.floorMod((int) Math.floor(along + x), 3) == 0 ? Blocks.MOSS_BLOCK : Blocks.GREEN_TERRACOTTA).defaultBlockState();
        };
        double z = SERPENT_Z + 0.5;
        // The tail, then two arches to walk under.
        s.fill(Sdf.tube(1.1, new Vec3(-22, g - 1, z), new Vec3(-22.5, g + 3, z), new Vec3(-24.5, g + 5, z)), skin);
        s.fill(Sdf.box(-27, g + 5, z - 2, -24, g + 7, z + 2), Mix.of(Blocks.MOSS_BLOCK));
        arch(s, -10, 5.5, 1.7, skin);
        arch(s, 5, 7.5, 2.3, skin);
        for (int side = 0; side < 2; side++) {
            int cx = side == 0 ? -10 : 5, top = s.top(cx, SERPENT_Z, g + 14, g);
            for (int dx = -1; dx <= 1; dx++) s.box(cx + dx, top + 1, SERPENT_Z, cx + dx, top + 2 - Math.abs(dx), SERPENT_Z, Blocks.MOSS_BLOCK);
        }
        // The neck ends in clean ribs, the skull lies beside it, and nobody wrote down where it goes.
        for (int i = 0; i < 4; i++) {
            int x = 17 + i * 3, tall = 5 - i / 2;
            s.set(x, g + 1, SERPENT_Z, Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
            for (int w = -1; w <= 1; w += 2) {
                s.box(x, g + 1, SERPENT_Z + w * 2, x, g + tall, SERPENT_Z + w * 2, Blocks.BONE_BLOCK);
                s.set(x, g + tall, SERPENT_Z + w, Blocks.BONE_BLOCK);
            }
        }
        int hx = 24, hz = SERPENT_Z + 8;
        s.fill(Sdf.ellipsoid(hx, g + 2, hz, 4.2, 2.6, 2.8), Mix.of(Blocks.BONE_BLOCK));
        s.carve(Sdf.box(hx - 5, g + 1, hz - 1.5, hx - 2, g + 2, hz + 1.5));
        for (int w = -1; w <= 1; w += 2) s.set(hx - 2, g + 3, hz + (w < 0 ? -3 : 2), Blocks.BLACK_TERRACOTTA);
        s.set(hx - 6, g + 1, hz + 1, Blocks.CRAFTING_TABLE);
        s.set(hx - 6, g + 2, hz + 1, Blocks.LANTERN);
        s.chat(hx - 6, g + 1, hz + 4, "killclaude.sign.cache.serpent");
        site.camera("serpent", 6, g + 9, SERPENT_Z - 24, 4, g + 4, SERPENT_Z).camera("skull", 14, g + 5, SERPENT_Z + 20, 24, g + 2, hz);
    }

    private static void arch(Sculpt s, double x, double big, double small, Mix mix) {
        s.fill(Sdf.of(new double[] {x - big - small, Cache.SAND - 2, SERPENT_Z - 4, x + big + small, Cache.SAND + big + small + 1, SERPENT_Z + 5},
                (px, py, pz) -> Math.hypot(Math.hypot(px - x - 0.5, py - Cache.SAND) - big, pz - SERPENT_Z - 0.5) - small), mix);
    }

    /** What he hides, he labels. These are still to be written. */
    private static void labels(Site site, Sculpt s) {
        int g = ground(s, LABELS_X, LABELS_Z), x = LABELS_X, z = LABELS_Z;
        for (int dx = 0; dx <= 3; dx++) for (int dz = 0; dz <= 2; dz++) {
            boolean rim = dx % 3 == 0 || dz % 2 == 0;
            s.set(x + dx, g + 1, z + dz, Blocks.SPRUCE_PLANKS);
            s.set(x + dx, g + 2, z + dz, rim ? Blocks.SPRUCE_PLANKS : Blocks.WHITE_WOOL);
            if (!rim) s.set(x + dx, g + 3, z + dz, Blocks.WHITE_CARPET);
        }
        for (int[] p : new int[][] {{-1, 0}, {-2, 2}, {1, 4}, {5, 1}, {4, 3}}) s.set(x + p[0], ground(s, x + p[0], z + p[1]) + 1, z + p[1], Blocks.WHITE_CARPET);
        s.set(x - 2, g + 1, z - 1, Blocks.CARTOGRAPHY_TABLE);
        s.chat(x, g + 1, z - 3, "killclaude.sign.cache.labels");
    }

    /** The next blue hole, one block deep so far. */
    private static void puddle(Site site, Sculpt s) {
        int g = ground(s, PUDDLE_X, PUDDLE_Z);
        for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 6; dz++) {
            double r = Math.hypot(dx, dz);
            int x = PUDDLE_X + dx, z = PUDDLE_Z + dz;
            if (r > 5.6) continue;
            s.clear(x, g + 1, z, x, g + 3, z);
            s.set(x, g - 1, z, r < 4.3 ? Blocks.DARK_PRISMARINE : Blocks.SANDSTONE);
            s.set(x, g, z, r < 4.3 ? Blocks.WATER.defaultBlockState() : Blocks.SMOOTH_SANDSTONE.defaultBlockState());
        }
        // What came out of it, and a spade.
        s.fill(Sdf.cone(PUDDLE_X + 7.5, PUDDLE_Z - 3.5, 2.8, 0.6, g + 1, g + 3), Mix.of(Blocks.SANDSTONE));
        s.box(PUDDLE_X + 7, g + 4, PUDDLE_Z - 4, PUDDLE_X + 7, g + 6, PUDDLE_Z - 4, Blocks.DARK_OAK_FENCE);
        s.chat(PUDDLE_X + 3, g + 1, PUDDLE_Z - 7, "killclaude.sign.cache.puddle");
        site.camera("puddle", PUDDLE_X + 14, g + 8, PUDDLE_Z - 14, PUDDLE_X, g, PUDDLE_Z);
    }

    // ---- The renovation ------------------------------------------------------------------------------

    /** One gray chest, five times. */
    private static void copies(Site site, Sculpt s) {
        int g = ground(s, COPIES_X + 6, COPIES_Z);
        for (int i = 0; i < 5; i++) {
            int x = COPIES_X + i * 4;
            s.box(x - 1, g, COPIES_Z - 1, x + 1, g, COPIES_Z + 1, Blocks.LIGHT_GRAY_CONCRETE);
            s.clear(x - 1, g + 1, COPIES_Z - 2, x + 1, g + 5, COPIES_Z + 1);
            s.box(x - 1, g + 1, COPIES_Z, x + 1, g + 1, COPIES_Z + 1, Blocks.LIGHT_GRAY_CONCRETE);
            // Standing open, so that nobody takes them for the real ones: there is nothing in them.
            s.box(x - 1, g + 2, COPIES_Z + 1, x + 1, g + 3, COPIES_Z + 1, Blocks.GRAY_CONCRETE);
            s.set(x, g + 1, COPIES_Z, Blocks.GRAY_CONCRETE);
        }
        s.set(COPIES_X - 3, ground(s, COPIES_X - 3, COPIES_Z) + 1, COPIES_Z, Blocks.SEA_LANTERN);
        s.workOrder(COPIES_X + 2, ground(s, COPIES_X + 2, COPIES_Z - 3) + 1, COPIES_Z - 3, "killclaude.sign.cache.order_copies");
        site.camera("copies", COPIES_X + 4, g + 7, COPIES_Z - 14, COPIES_X + 8, g + 1, COPIES_Z);
    }

    /** A concrete pier. There is no water on either side of it. */
    private static void pier(Site site, Sculpt s) {
        int g = ground(s, PIER_X, PIER_Z);
        for (int i = 0; i <= 18; i++) {
            int x = PIER_X - i;
            for (int w = -1; w <= 1; w++) {
                s.clear(x, g + 1, PIER_Z + w, x, g + 5, PIER_Z + w);
                s.set(x, i == 0 ? g + 1 : g + 2, PIER_Z + w, Blocks.LIGHT_GRAY_CONCRETE);
                if (i % 6 == 3 || i == 18) for (int y = g + 1; y >= g - 4 && s.v.isAir(x, y, PIER_Z + w); y--) s.set(x, y, PIER_Z + w, Blocks.GRAY_CONCRETE);
            }
            if (i % 6 == 3) {
                s.set(x, g + 3, PIER_Z + 1, Blocks.LIGHT_GRAY_CONCRETE);
                s.set(x, g + 4, PIER_Z + 1, Blocks.SEA_LANTERN);
            }
        }
        s.sign(PIER_X - 17, g + 3, PIER_Z, Direction.EAST, "killclaude.sign.cache.diveing", 3);
        site.camera("pier", PIER_X + 10, g + 9, PIER_Z + 14, PIER_X - 8, g + 2, PIER_Z);
    }

    /** The hole in the wreck's side is closed. In gray, and a little too large. */
    private static void hullPatch(Site site, Sculpt s) {
        s.paint(Sdf.box(-92, 60, -33, -82, 68, -10), Mix.of(Blocks.LIGHT_GRAY_CONCRETE));
        s.workOrder(-87, ground(s, -87, -13) + 1, -13, "killclaude.sign.cache.order_hull");
        site.camera("hull_patch", -80, 50, 12, -87, 63, -20);
    }
}
