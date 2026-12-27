package com.killclaude.rooms.content.onboarding;

import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Cottage;
import com.killclaude.rooms.style.Garden;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The last pass over The Terraces (docs/layers/onboarding/TERRAIN.md §6): what joins the separate builders' work.
 * Paths that reach every door, signposts where they fork, beds round the lake, green on the cliffs.
 */
final class Details {
    private Details() {}

    static void build(Site site, Sculpt s, Land land) {
        paths(s);
        beds(s);
        signposts(s, land);
        benches(s, land);
        shopYard(s);
        practice(s);
        cameras(site);
    }

    // ---- Before the buildings ------------------------------------------------------------------

    /** Azalea hanging over the rims, in long stretches with bare rock between them. Before anything is built, so buildings cut it back. */
    static void cliffs(Sculpt s, Land land) {
        for (int x = -land.half + 1; x < land.half; x++) {
            for (int z = -land.half + 1; z < land.half; z++) {
                int y = land.top(x, z);
                if (y == Land.NONE || y > Terraces.SPRING || land.water(x, z) != Land.NONE || land.kept(x, z) > 0.4) continue;
                double thick = Noise.at(971, x / 11.0, y / 9.0, z / 11.0);
                if (thick < 0.56) continue;
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    // The rock leans out, so look for the first open column in front of the rim.
                    int out = 1;
                    while (out < 6 && s.v.isFull(x + d.getStepX() * out, y - 1, z + d.getStepZ() * out)) out++;
                    int px = x + d.getStepX() * out, pz = z + d.getStepZ() * out;
                    if (land.top(px, pz) > y - 6 || land.toRoad(px, pz) < 4.5 || land.nearWater(px, pz, 3) || Math.hypot(px - 36, pz + 88) < 16 || land.onPlot(px, pz)) continue;
                    int length = 1 + (int) ((thick - 0.5) * 14 * s.roll(px, y, pz, 972));
                    for (int h = 0; h < length; h++) {
                        if (!s.v.isAir(px, y - h, pz)) break;
                        s.set(px, y - h, pz, Cottage.leaves(s.roll(px, y - h, pz, 973) < 0.22 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES));
                    }
                }
            }
        }
    }

    // ---- Paths ---------------------------------------------------------------------------------

    private static void paths(Sculpt s) {
        // The main road goes on under the arch.
        path(s, 3.2, new double[][] {{1.5, 98}, {0.5, 88}, {0.5, 78}}, Terraces.LAWN);
        // From the roads to what stands beside them.
        path(s, 1.8, new double[][] {{12, 80}, {17, 84}, {22, 87}}, Terraces.LAWN);
        path(s, 1.8, new double[][] {{41, 12}, {50, 12.5}}, Terraces.SHORE);
        path(s, 1.6, new double[][] {{29, 29}, {35, 34}}, Terraces.SHORE);
        path(s, 1.6, new double[][] {{-30, -28}, {-36, -31}}, Terraces.SHORE);
        path(s, 1.6, new double[][] {{34, -22}, {38, -23.5}}, Terraces.SHORE);
        path(s, 1.6, new double[][] {{-40, -9}, {-45, -13}, {-50, -13.5}}, Terraces.SHORE);
        path(s, 1.6, new double[][] {{32, -26}, {42, -31}, {52, -35.5}}, Terraces.SHORE);
        // Round the play castle, between the swings and the sandpit.
        Plot play = Terraces.plot("containment");
        double[][] round = new double[33][];
        for (int i = 0; i < round.length; i++) round[i] = new double[] {play.x() - 1.5 + Math.cos(i * Math.PI / 16) * 16.6, play.z() + 0.5 + Math.sin(i * Math.PI / 16) * 16.6};
        path(s, 1.1, round, play.y());
    }

    private static boolean natural(BlockState b) {
        return b.is(Blocks.MOSS_BLOCK) || b.is(Blocks.GRASS_BLOCK) || b.is(Blocks.COARSE_DIRT) || b.is(Blocks.ROOTED_DIRT);
    }

    private static boolean plant(BlockState b) {
        return b.canBeReplaced() && b.getFluidState().isEmpty();
    }

    private static boolean flower(BlockState b) {
        return plant(b) || b.getBlock() instanceof net.minecraft.world.level.block.BushBlock || b.getBlock() instanceof net.minecraft.world.level.block.CarpetBlock;
    }

    /** A path along (x, z) points on ground near height {@code y}, with the roads' kerb. It only takes lawn, never somebody's paving. */
    private static void path(Sculpt s, double half, double[][] points, int y) {
        for (int p = 0; p + 1 < points.length; p++) {
            double[] a = points[p], b = points[p + 1];
            for (int x = (int) (Math.min(a[0], b[0]) - half - 1); x <= Math.max(a[0], b[0]) + half + 1; x++) {
                for (int z = (int) (Math.min(a[1], b[1]) - half - 1); z <= Math.max(a[1], b[1]) + half + 1; z++) {
                    double best = 1e9;
                    for (int q = 0; q + 1 < points.length; q++) best = Math.min(best, away(points[q], points[q + 1], x + 0.5, z + 0.5));
                    if (best > half) continue;
                    int g = y + 3;
                    while (g > y - 3 && !s.v.isFull(x, g, z)) g--;
                    // A narrow one is all path: with two kerbs nothing would be left between them.
                    boolean kerb = half > 2 && best > half - 0.9;
                    BlockState ground = s.v.at(x, g, z);
                    if (!(natural(ground) || !kerb && (ground.is(Blocks.SMOOTH_SANDSTONE) || ground.is(Blocks.CUT_SANDSTONE)) && half > 3) || !flower(s.v.at(x, g + 1, z))) continue;
                    s.set(x, g, z, kerb ? Garden.PATH_EDGE : Garden.PATH);
                    for (int up = 1; up <= 2; up++) if (flower(s.v.at(x, g + up, z))) s.set(x, g + up, z, Sculpt.AIR);
                }
            }
        }
    }

    private static double away(double[] a, double[] b, double x, double z) {
        double dx = b[0] - a[0], dz = b[1] - a[1], t = Math.max(0, Math.min(1, ((x - a[0]) * dx + (z - a[1]) * dz) / (dx * dx + dz * dz)));
        return Math.hypot(x - a[0] - dx * t, z - a[1] - dz * t);
    }

    // ---- Beds ----------------------------------------------------------------------------------

    /** Low beds of one colour between the lake's stone edge and the ring road, north and south, where the view goes through. */
    private static void beds(Sculpt s) {
        Block[] kinds = {Blocks.PINK_TULIP, Blocks.WHITE_TULIP, Blocks.CORNFLOWER, Blocks.OXEYE_DAISY};
        int g = Terraces.SHORE;
        for (int x = -40; x <= 40; x++) {
            for (int z = -40; z <= 40; z++) {
                double d = Math.hypot(x + 0.5, z + 0.5), a = Math.toDegrees(Math.atan2(Math.abs(x + 0.5), Math.abs(z + 0.5)));
                if (d < 35.6 || d > 38.4 || a < 8 || a > 42 || !natural(s.v.at(x, g, z)) && !s.v.at(x, g, z).is(Blocks.CALCITE) && !s.v.at(x, g, z).is(Blocks.SMOOTH_SANDSTONE) || !flower(s.v.at(x, g + 1, z))) continue;
                boolean rim = d > 37.6 || a < 9.5 || a > 40.5;
                if (flower(s.v.at(x, g + 2, z))) s.set(x, g + 2, z, Sculpt.AIR);
                s.set(x, g, z, rim ? Blocks.SMOOTH_SANDSTONE : Blocks.MOSS_BLOCK);
                s.set(x, g + 1, z, rim ? Sculpt.AIR : kinds[(x < 0 ? 0 : 1) + (z < 0 ? 2 : 0)].defaultBlockState());
            }
        }
    }

    // ---- Where to go ---------------------------------------------------------------------------

    /** Three signs on a board under a small roof: left, straight on, right. It faces whoever comes up to the fork. */
    private static void signposts(Sculpt s, Land land) {
        signpost(s, land, "lawn", 8, 73, Direction.SOUTH);
        signpost(s, land, "lake", -10, 47, Direction.SOUTH);
        signpost(s, land, "west", -47, 9, Direction.EAST);
        signpost(s, land, "east", 47, -4, Direction.WEST);
    }

    private static void signpost(Sculpt s, Land land, String id, int x, int z, Direction faces) {
        boolean alongX = faces.getAxis() == Direction.Axis.Z;
        int[] at = spot(s, land, x, z, alongX ? 2 : 1, alongX ? 1 : 2, 4);
        if (at == null) throw new IllegalStateException("No room for the signpost " + id);
        Direction right = faces.getCounterClockWise();
        int f = at[1] + 1;
        for (int w = -2; w <= 2; w++) {
            int px = at[0] + right.getStepX() * w, pz = at[2] + right.getStepZ() * w;
            boolean post = Math.abs(w) == 2;
            for (int h = 0; h < 3; h++) if (post || h > 0) s.set(px, f + h, pz, post ? h == 0 ? Blocks.CUT_SANDSTONE.defaultBlockState() : Cottage.TRIM : Blocks.BIRCH_PLANKS.defaultBlockState());
            s.set(px, f + 3, pz, Sculpt.slab(Blocks.BRICK_SLAB, false));
            if (post) continue;
            s.wallSign(px + faces.getStepX(), f + 2, pz + faces.getStepZ(), faces, "killclaude.sign.way_" + id + (w < 0 ? "_left" : w == 0 ? "_on" : "_right"), 4);
        }
        s.set(at[0], f + 4, at[2], Blocks.LANTERN);
        s.set(at[0], f + 3, at[2], Blocks.TERRACOTTA);
    }

    /** The nearest level piece of lawn, {@code rx} by {@code rz} to each side, that no road, plot, water or tree needs. */
    private static int[] spot(Sculpt s, Land land, int x, int z, int rx, int rz, int high) {
        for (int r = 0; r < 9; r++) {
            for (int dx = -r; dx <= r; dx++) {
                next:
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int cx = x + dx, cz = z + dz, y = land.top(cx, cz);
                    for (int px = cx - rx; px <= cx + rx; px++) {
                        for (int pz = cz - rz; pz <= cz + rz; pz++) {
                            if (land.top(px, pz) != y || land.paved(px, pz) || land.onPlot(px, pz) || land.water(px, pz) != Land.NONE || !natural(s.v.at(px, y, pz))) continue next;
                            for (int h = 1; h <= high; h++) if (!flower(s.v.at(px, y + h, pz))) continue next;
                        }
                    }
                    for (int px = cx - rx; px <= cx + rx; px++) for (int pz = cz - rz; pz <= cz + rz; pz++) for (int h = 1; h <= 2; h++) s.set(px, y + h, pz, Sculpt.AIR);
                    return new int[] {cx, y, cz};
                }
            }
        }
        return null;
    }

    private static void benches(Sculpt s, Land land) {
        Object[][] at = {{24, 45, Direction.NORTH}, {-20, 47, Direction.NORTH}, {-49, 20, Direction.EAST}, {-10, 108, Direction.SOUTH}, {46, 110, Direction.SOUTH}, {-14, 70, Direction.SOUTH}, {-76, 28, Direction.EAST},
                {-54, -78, Direction.SOUTH}, {60, -72, Direction.SOUTH}, {112, 12, Direction.SOUTH}, {-14, -100, Direction.SOUTH}};
        for (Object[] b : at) {
            int[] p = spot(s, land, (int) b[0], (int) b[1], 2, 2, 2);
            if (p == null) continue;
            Direction faces = (Direction) b[2], side = faces.getClockWise();
            Cottage.bench(s, p[0], p[1] + 1, p[2], faces);
            s.set(p[0] - side.getStepX() * 2, p[1] + 1, p[2] - side.getStepZ() * 2, Blocks.LANTERN);
        }
    }

    // ---- Yards ---------------------------------------------------------------------------------

    /** Behind and beside the shop: a hedge, a delivery nobody has unpacked. */
    private static void shopYard(Sculpt s) {
        Plot p = Terraces.plot("shop");
        int f = p.y() + 1, east = p.x() + 7, north = p.z() - 7;
        for (int x = p.x() - 2; x <= p.x() + 6; x++) put(s, x, f, north, Cottage.leaves(x % 3 == 0 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES));
        for (int z = p.z() - 4; z <= p.z() + 3; z++) {
            boolean two = Math.floorMod(z, 3) != 0;
            put(s, east, f, z, two ? Sculpt.facing(Blocks.BARREL, Direction.UP) : Blocks.HAY_BLOCK.defaultBlockState());
            if (two && Math.floorMod(z, 3) == 1) put(s, east, f + 1, z, Sculpt.facing(Blocks.BARREL, Direction.EAST));
        }
        put(s, east, f, p.z() + 4, Blocks.COMPOSTER.defaultBlockState());
    }

    private static void put(Sculpt s, int x, int y, int z, BlockState state) {
        if (flower(s.v.at(x, y, z)) && s.v.isFull(x, y - 1, z)) s.set(x, y, z, state);
        else if (s.v.isAir(x, y, z) && s.v.at(x, y - 1, z).is(Blocks.BARREL)) s.set(x, y, z, state);
    }

    /** Straw dummies along the far side of the practice ring, and a stand of flags so you find it. */
    private static void practice(Sculpt s) {
        Plot p = Terraces.plot("combat_shrine");
        for (int i = -1; i <= 1; i++) {
            int x = p.x() + 12, z = p.z() + i * 4, y = s.top(x, z, p.y() + 3, p.y() - 3);
            if (y == Integer.MIN_VALUE) continue;
            while (y > p.y() - 3 && !s.v.isFull(x, y, z)) y--;
            s.set(x, y + 1, z, Blocks.BIRCH_FENCE);
            s.set(x, y + 2, z, Blocks.HAY_BLOCK);
            s.set(x, y + 3, z, i == 0 ? Blocks.TARGET : Blocks.HAY_BLOCK);
            for (int side = -1; side <= 1; side += 2) s.set(x, y + 2, z + side, Blocks.BIRCH_FENCE);
        }
    }

    // ---- Pictures ------------------------------------------------------------------------------

    /** Eye height, on the roads: what a player sees and not what a builder does. */
    private static void cameras(Site site) {
        double[][] walks = {{8, 40.7, 116, 1, 50, 90}, {0, 48.7, 80, -40, 49, 70}, {0, 48.7, 82, 40, 49, 70}, {0, 58.7, 46, 30, 58, 30}, {0, 58.7, 46, -30, 58, 30}, {-41, 58.7, 6, -80, 72, -6},
                {41, 58.7, 0, 77, 72, -30}, {-46, 48.7, 62, -78, 50, 62}, {32, 48.7, 72, 60, 50, 68}, {-76, 69.7, -6, -106, 72, -6}, {74, 69.7, -30, 100, 72, -26}, {-74, 92.7, -74, -78, 96, -98},
                {70, 84.7, -72, 78, 88, -98}, {-10, 98.7, -112, 30, 100, -100}, {6, 58.7, -39, -14, 66, -60}, {30, 58.7, -28, 56, 60, 10}, {-26, 58.7, -30, -44, 60, -34}, {-58, 47, 100, -80, 52, 66},
                {2, 48.7, 82, 10, 49, 70}, {2, 59, 56, 6, 60, 30}, {-40, 60, -8, -58, 64, -30}, {80, 72, -2, 92, 72, -14}, {-92, 71, 8, -110, 70, 4}};
        for (int i = 0; i < walks.length; i++) {
            double[] w = walks[i];
            site.camera("walk_" + (i + 1), w[0], w[1], w[2], w[3], w[4], w[5]);
        }
    }
}
