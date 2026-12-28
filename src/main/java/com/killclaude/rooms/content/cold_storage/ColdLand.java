package com.killclaude.rooms.content.cold_storage;

import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Land.Lobe;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Frost;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.block.Blocks;

/**
 * The ground of Cold Storage (docs/layers/cold_storage/README.md §1–§2): a frozen lake at {@link ColdStorage#LAKE},
 * a gentle snow shore, a stepped glacier bowl rising to 118–130 around the rim, walkable snow paths to every plot,
 * warm path lanterns, and snow-laden spruce trees off-road.
 */
final class ColdLand {
    private ColdLand() {}

    private static final double[] STEPS = {
            ColdStorage.SHORE, ColdStorage.STEP1, ColdStorage.STEP2, ColdStorage.STEP3, ColdStorage.STEP4};

    // ---- Road polylines ({x, z, groundY}), shared between shape() and lamp placement ------------

    /** Main spine: straight north along x = 0 from entry (0, 66, 130) to arena (0, 60, 26). */
    private static final double[][] ROAD_SPINE = {
            {0, 124, 66}, {0, 120, 66}, {0, 108, 64}, {0, 92, 62}, {0, 74, 60}, {0, 26, 60}};

    /** South-east shore: spine to combat_shrine (40, 64, 112). */
    private static final double[][] ROAD_COMBAT = {
            {0, 108, 64}, {22, 108, 64}, {28, 112, 64}, {31, 112, 64}};

    /** South-east shore: spine to door_east (104, 64, 66), skirting north of combat_shrine. */
    private static final double[][] ROAD_DOOR_EAST = {
            {22, 108, 64}, {36, 94, 64}, {64, 82, 64}, {88, 68, 64}, {93, 66, 64}, {96, 66, 64}};

    /** South-west shore: spine to cocoa_hut (-32, 64, 108). */
    private static final double[][] ROAD_COCOA = {
            {0, 108, 64}, {-22, 108, 64}, {-26, 108, 64}, {-28, 108, 64}};

    /** South-west shore: cocoa_hut junction to door_west (-104, 64, 56). */
    private static final double[][] ROAD_DOOR_WEST = {
            {-22, 108, 64}, {-36, 94, 64}, {-64, 78, 64}, {-88, 58, 64}, {-93, 56, 64}, {-96, 56, 64}};

    /** West lake: spine -> reroll_shrine (-26, 60, 60) -> fishing shop (-56, 60, 40) -> door_west. */
    private static final double[][] ROAD_WEST_LAKE = {
            {0, 60, 60}, {-21, 60, 60}, {-34, 52, 60}, {-47, 40, 60}, {-72, 48, 62}, {-93, 56, 64}};

    /** From the west lake road to the planks where the sled lies. */
    private static final double[][] ROAD_SLED = {{-72, 48, 62}, {-80, 32, 63}, {-91, 18, 64}, {-96, 14.5, 64}};

    /** Short spur into reroll_shrine and shop plots so their edges sit flush. */
    private static final double[][] ROAD_REROLL_SPUR = {{-21, 60, 60}, {-23, 60, 60}};
    private static final double[][] ROAD_SHOP_SPUR = {{-47, 40, 60}, {-50, 40, 60}};

    /** East lake: spine -> mountain_shrine (42, 60, 38) -> wide_spot (92, 62, -14). */
    private static final double[][] ROAD_EAST_LAKE = {
            {0, 48, 60}, {22, 44, 60}, {36, 38, 60}, {50, 22, 60}, {56, 4, 61}, {61, -14, 62}, {64, -14, 62}};

    private static final double[][] ROAD_MOUNTAIN_SPUR = {{36, 38, 60}, {38, 38, 60}};

    /** East shore loop connecting door_east down to the east lake road. */
    private static final double[][] ROAD_EAST_LOOP = {
            {93, 66, 64}, {72, 44, 62}, {50, 22, 60}};

    /** West lake northwards: shop -> tall_spot (-100, 66, -34). */
    private static final double[][] ROAD_TALL_SPOT = {
            {-47, 40, 60}, {-54, 18, 60}, {-58, -4, 62}, {-66, -22, 64}, {-75, -34, 66}, {-78, -34, 66}};

    /** East of icebreaker and climbing onto STEP1 (76) to door_north (12, 76, -126). */
    private static final double[][] ROAD_DOOR_NORTH_EAST = {
            {56, 4, 61}, {54, -14, 61}, {53, -36, 60}, {53, -60, 60}, {52, -82, 60},
            {46, -92, 63}, {36, -102, 67}, {24, -108, 71}, {12, -112, 75}, {12, -115, 76}, {12, -118, 76}};

    /** West of icebreaker connecting tall_spot side around the bow to door_north. */
    private static final double[][] ROAD_DOOR_NORTH_WEST = {
            {-58, -4, 62}, {-54, -34, 60}, {-54, -60, 60}, {-48, -84, 60},
            {-28, -94, 64}, {-8, -104, 70}, {12, -112, 75}};

    /** North-east glacier switchback climbing from lake (60) to STEP2 (90) at door_high (98, 90, -90). */
    private static final double[][] ROAD_DOOR_HIGH = {
            {53, -54, 60}, {71, -54, 65}, {90, -54, 71}, {110, -56, 77},
            {120, -67, 82}, {112, -77, 86}, {98, -79, 90}, {98, -82, 90}};

    private static final double[][][] LAMP_ROADS = {
            ROAD_SPINE, ROAD_COMBAT, ROAD_DOOR_EAST, ROAD_COCOA, ROAD_DOOR_WEST,
            ROAD_WEST_LAKE, ROAD_SLED, ROAD_EAST_LAKE, ROAD_EAST_LOOP, ROAD_TALL_SPOT,
            ROAD_DOOR_NORTH_EAST, ROAD_DOOR_NORTH_WEST, ROAD_DOOR_HIGH};

    // ---- Topography -----------------------------------------------------------------------------

    static Land shape() {
        Land land = new Land(ColdStorage.HALF, ColdStorage.UNDER, 0xC01DL);
        // Solid base across the entire grid so the bowl has no open void holes.
        land.terrace(ColdStorage.LAKE, 9, 0, new Lobe(-ColdStorage.HALF, 0, ColdStorage.HALF, 0, ColdStorage.HALF * 2));

        // Frozen lake, snow shore (62-66), stepped glacier bowl (76, 90, 104, 118), and rim (118-130).
        land.reshape((x, z, h) -> {
            double r = Math.hypot(x, z);
            double wobble = (Noise.fbm(0xC01D + 11, x / 34.0, z / 34.0, 3) - 0.5) * 9.0;
            double rw = r + wobble;

            // The lake reaches ~76 out; gentle shore drifts rise to 62-66 beyond it.
            double lakeEdge = 76.0;
            double northness = Noise.step(-10.0, -80.0, z);
            double entryBay = Noise.step(30.0, 12.0, Math.abs(x)) * Noise.step(95.0, 120.0, z);
            double glacierStart = Noise.lerp(northness, 128.0, 104.0) + entryBay * 8.0;
            double rimR = ColdStorage.BOWL;

            double height;
            if (rw <= lakeEdge) {
                height = ColdStorage.LAKE;
            } else if (rw < glacierStart) {
                double shoreT = Noise.step(lakeEdge, lakeEdge + 18.0, rw);
                double drift = (Noise.fbm(0xC01D + 23, x / 22.0, z / 22.0, 2) - 0.5) * 3.2;
                // Blend drift out right against the glacier foot so the step transition stays seamless.
                double calm = Noise.step(glacierStart, glacierStart - 10.0, rw);
                height = Noise.lerp(shoreT, ColdStorage.LAKE, ColdStorage.SHORE + drift * calm);
            } else if (rw < rimR) {
                double u = (rw - glacierStart) / (rimR - glacierStart);
                double scaled = u * 4.0;
                int idx = Math.min(3, (int) Math.floor(scaled));
                double frac = scaled - idx;
                // Crisp ice riser over the first 22% of each band, then a broad flat glacier shelf.
                height = Noise.lerp(Noise.step(0.0, 0.22, frac), STEPS[idx], STEPS[idx + 1]);
            } else {
                double peak = Noise.fbm(0xC01D + 37, x / 28.0, z / 28.0, 3) * 12.0;
                double rimBlend = Noise.step(rimR - 2.0, rimR + 6.0, rw);
                height = ColdStorage.STEP4 + peak * rimBlend;
            }

            // Guarantee the outer perimeter (BOWL..HALF) is always a solid glacier wall at 118-130.
            if (r >= ColdStorage.BOWL) {
                double peak = Noise.fbm(0xC01D + 37, x / 28.0, z / 28.0, 3) * 12.0;
                double wall = ColdStorage.STEP4 + peak * Noise.step(ColdStorage.BOWL, ColdStorage.BOWL + 6.0, r);
                height = Math.max(height, wall);
            }

            // Keep the icebreaker basin flat at LAKE with a smooth 6-block blend outside its hull.
            double shipDx = Math.max(0.0, Math.abs(x) - 44.0);
            double shipDz = z < -74 ? -74.0 - z : z > -46 ? z - (-46.0) : 0.0;
            double shipDist = Math.hypot(shipDx, shipDz);
            if (shipDist < 6.0) {
                height = Noise.lerp(Noise.step(0.0, 6.0, shipDist), ColdStorage.LAKE, height);
            }

            return height;
        });

        // Walkable snow paths and glacier ramps.
        land.roads();
        double broad = 3.4, path = 2.6;
        land.road(broad, 6, ROAD_SPINE);
        land.road(path, 5, ROAD_COMBAT);
        land.road(path, 5, ROAD_DOOR_EAST);
        land.road(path, 5, ROAD_COCOA);
        land.road(path, 5, ROAD_DOOR_WEST);
        land.road(path, 5, ROAD_WEST_LAKE);
        land.road(path, 4, ROAD_SLED);
        land.road(path, 4, ROAD_REROLL_SPUR);
        land.road(path, 4, ROAD_SHOP_SPUR);
        land.road(path, 5, ROAD_EAST_LAKE);
        land.road(path, 4, ROAD_MOUNTAIN_SPUR);
        land.road(path, 5, ROAD_EAST_LOOP);
        land.road(path, 5, ROAD_TALL_SPOT);
        land.road(path, 6, ROAD_DOOR_NORTH_EAST);
        land.road(path, 6, ROAD_DOOR_NORTH_WEST);
        land.road(path, 6, ROAD_DOOR_HIGH);

        // Level every plot and the arena after roads.
        for (Plot p : ColdStorage.PLOTS) {
            land.plot(p.x(), p.z(), p.radius(), p.y(), p.radius() < 7 ? 3 : 6);
        }
        land.plot(0, 0, ColdStorage.ARENA_EDGE, ColdStorage.LAKE, 2);

        // Guarantee exact flatness on the icebreaker footprint after roads and plots.
        land.reshape((x, z, h) -> inIcebreaker(x, z, 0) ? ColdStorage.LAKE : h);

        return land.settle();
    }

    // ---- Surface dressing, lamps and spruce trees -----------------------------------------------

    static void surface(Sculpt s, Land land) {
        iceAndArena(s, land);
        dressGlacierShelves(s, land);
        List<int[]> lamps = placeLamps(s, land);
        placeSpruces(s, land, lamps);
    }

    /**
     * Arena inner floor (r <= 26): SNOW_BLOCK over PACKED_ICE (never BLUE_ICE).
     * Arena breaking ring (26 < r <= 34): pure PACKED_ICE, keeping only the south snow crossing (z > 0 && |x| <= 2).
     * Outer frozen lake (y == LAKE, not paved, not onPlot): pure PACKED_ICE (clear ice slides; §1 Rule 1).
     */
    private static void iceAndArena(Sculpt s, Land land) {
        int lim = ColdStorage.HALF;
        for (int x = -lim; x <= lim; x++) {
            for (int z = -lim; z <= lim; z++) {
                int y = land.top(x, z);
                if (y == Land.NONE) continue;
                double r = Math.hypot(x, z);
                if (r <= ColdStorage.ARENA) {
                    s.set(x, y, z, Blocks.SNOW_BLOCK);
                    s.set(x, y - 1, z, Blocks.PACKED_ICE);
                    s.set(x, y - 2, z, Blocks.PACKED_ICE);
                    s.set(x, y + 1, z, Sculpt.AIR);
                } else if (r <= ColdStorage.ARENA_EDGE) {
                    // Keep the south snow path continuous across the breaking ring so sliding is always a choice (§1 Rule 1).
                    if (z > 0 && Math.abs(x) <= 2) {
                        s.set(x, y, z, Blocks.SNOW_BLOCK);
                        s.set(x, y - 1, z, Blocks.PACKED_ICE);
                        s.set(x, y + 1, z, Sculpt.AIR);
                    } else {
                        s.set(x, y, z, Blocks.PACKED_ICE);
                        s.set(x, y - 1, z, Blocks.PACKED_ICE);
                        s.set(x, y + 1, z, Sculpt.AIR);
                    }
                } else if (y == ColdStorage.LAKE && !land.paved(x, z) && !land.onPlot(x, z)) {
                    // PACKED_ICE counts as clear sliding ice (§1 Rule 1) and never melts next to warm lamps.
                    s.set(x, y, z, Blocks.PACKED_ICE);
                    s.set(x, y - 1, z, Blocks.PACKED_ICE);
                }
            }
        }
    }

    /**
     * Ensures snow sits crisply on every flat glacier shelf (STEP1..STEP4) all the way to its front lip,
     * even where cliff relief >= 4 caused Land.dress() to skip the shelf rim, so all four steps read clearly.
     */
    private static void dressGlacierShelves(Sculpt s, Land land) {
        int lim = ColdStorage.HALF;
        for (int x = -lim; x <= lim; x++) {
            for (int z = -lim; z <= lim; z++) {
                if (land.paved(x, z) || land.onPlot(x, z)) continue;
                int y = land.top(x, z);
                if (y != ColdStorage.STEP1 && y != ColdStorage.STEP2
                        && y != ColdStorage.STEP3 && y != ColdStorage.STEP4) {
                    continue;
                }
                if (!s.v.isFull(x, y, z) || !s.v.isAir(x, y + 1, z)) continue;
                if (land.top(x + 1, z) != y && land.top(x - 1, z) != y
                        && land.top(x, z + 1) != y && land.top(x, z - 1) != y) {
                    continue;
                }
                s.set(x, y, z, Blocks.SNOW_BLOCK);
            }
        }
    }

    /** Places warm lanterns beside snow paths and flush ochre froglights along road centers so light >= 10 (§1 Rule 3). */
    private static List<int[]> placeLamps(Sculpt s, Land land) {
        List<int[]> placed = new ArrayList<>();
        for (int rIdx = 0; rIdx < LAMP_ROADS.length; rIdx++) {
            double[][] road = LAMP_ROADS[rIdx];
            double offset = rIdx == 0 ? 3.8 : 3.2;
            double spacing = rIdx == 0 ? 9.0 : 10.0;
            double carry = spacing * 0.5;
            int side = (rIdx & 1) == 0 ? 1 : -1;
            for (int i = 0; i + 1 < road.length; i++) {
                double ax = road[i][0], az = road[i][1];
                double bx = road[i + 1][0], bz = road[i + 1][1];
                double dx = bx - ax, dz = bz - az;
                double len = Math.hypot(dx, dz);
                if (len < 1e-3) continue;
                double nx = -dz / len, nz = dx / len;
                double d = carry;
                while (d <= len) {
                    double px = ax + dx * (d / len);
                    double pz = az + dz * (d / len);
                    // Flush warm floor light in the snow path center (light 15, >= 10 across 10-block spacing)
                    int cx = (int) Math.round(px), cz = (int) Math.round(pz);
                    if (land.inside(cx, cz) && land.paved(cx, cz) && !land.onPlot(cx, cz)) {
                        int cy = land.top(cx, cz);
                        if (cy != Land.NONE && s.v.isAir(cx, cy + 1, cz)) {
                            s.set(cx, cy, cz, Blocks.OCHRE_FROGLIGHT);
                        }
                    }
                    if (!tryLamp(s, land, placed, (int) Math.round(px + nx * offset * side), (int) Math.round(pz + nz * offset * side))) {
                        tryLamp(s, land, placed, (int) Math.round(px - nx * offset * side), (int) Math.round(pz - nz * offset * side));
                    }
                    side = -side;
                    d += spacing;
                }
                carry = d - len;
            }
        }
        return placed;
    }

    private static boolean tryLamp(Sculpt s, Land land, List<int[]> placed, int x, int z) {
        if (!land.inside(x, z)) return false;
        if (land.paved(x, z) || land.onPlot(x, z)) return false;
        if (inIcebreaker(x, z, 2) || ColdSled.near(x, z)) return false;
        if (Math.hypot(x, z) <= ColdStorage.ARENA_EDGE + 2) return false;
        int y = land.top(x, z);
        if (y == Land.NONE || land.relief(x, z, 1) > 2) return false;
        if (!s.v.isAir(x, y + 1, z)) return false;
        for (int[] other : placed) {
            if (Math.hypot(x - other[0], z - other[1]) < 7.5) return false;
        }
        Frost.lamp(s, x, y + 1, z);
        placed.add(new int[] {x, z});
        return true;
    }

    /** Places snow-laden spruce trees off-road on the shore and glacier steps, keeping sightlines clear. */
    private static void placeSpruces(Sculpt s, Land land, List<int[]> lamps) {
        List<int[]> trees = new ArrayList<>();
        // Curated scenic anchors framing the entry, shores, and lower glacier shelves.
        int[][] anchors = {
                {-34, 124, 9}, {-46, 120, 9}, {-62, 112, 10}, {-80, 98, 9},
                {32, 126, 9}, {60, 116, 9}, {78, 104, 10}, {96, 92, 9},
                {-114, 78, 9}, {-118, 34, 10}, {-116, 12, 9}, {-88, 12, 8},
                {118, 42, 10}, {122, 18, 9}, {116, -50, 9}, {76, -88, 9},
                {-68, -94, 10}, {-48, -112, 9}, {-22, -118, 10}, {46, -118, 9}};
        for (int[] t : anchors) {
            trySpruce(s, land, lamps, trees, t[0], t[1], t[2]);
        }

        // Sparse deterministic fill on off-road snow shore and glacier shelves.
        int lim = ColdStorage.BOWL - 5;
        for (int x = -lim; x <= lim; x += 3) {
            for (int z = -lim; z <= lim; z += 3) {
                int y = land.top(x, z);
                if (y == Land.NONE) continue;
                double roll = s.roll(x, y, z, 67);
                if (roll >= 0.045) continue;
                int height = 7 + (int) (s.roll(x, y, z, 71) * 5);
                trySpruce(s, land, lamps, trees, x, z, height);
            }
        }
    }

    private static void trySpruce(Sculpt s, Land land, List<int[]> lamps, List<int[]> trees, int x, int z, int height) {
        if (!land.inside(x, z)) return;
        if (Math.hypot(x, z) >= ColdStorage.BOWL - 4) return;
        // Keep sightline from entry (to ship, Snow Globe, Ice Hotel) and off-plot prop footprints clear.
        if (Math.abs(x) < 18 && z > 55) return;
        if (Math.abs(x) < 28 && z > 78) return;
        if (x >= 16 && x <= 44 && z >= 68 && z <= 104) return;
        if (x >= 48 && x <= 76 && z >= 60 && z <= 75) return;
        if (x >= -56 && x <= -28 && z >= -32 && z <= -10) return;
        if (inIcebreaker(x, z, 4) || ColdSecrets.near(x, z) || ColdSled.near(x, z)) return;
        if (land.kept(x, z) != 0 || land.onPlot(x, z)) return;
        int y = land.top(x, z);
        if (y == Land.NONE || y < ColdStorage.LAKE + 2 || y > ColdStorage.STEP3) return;
        if (land.relief(x, z, 2) > 2) return;
        if (!s.v.isAir(x, y + 1, z)) return;
        for (int[] lamp : lamps) {
            if (Math.hypot(x - lamp[0], z - lamp[1]) < 4.5) return;
        }
        for (int[] tree : trees) {
            if (Math.hypot(x - tree[0], z - tree[1]) < 9.5) return;
        }
        Frost.spruce(s, x, y + 1, z, height);
        trees.add(new int[] {x, z});
    }

    private static boolean inIcebreaker(int x, int z, int pad) {
        return x >= -44 - pad && x <= 44 + pad && z >= -74 - pad && z <= -46 + pad;
    }
}
