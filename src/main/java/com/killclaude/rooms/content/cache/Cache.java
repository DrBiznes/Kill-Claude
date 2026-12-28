package com.killclaude.rooms.content.cache;

import static com.killclaude.rooms.level.Site.box;

import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Plot.Kind;
import com.killclaude.rooms.level.Plot.Reach;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Land.Lobe;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.CachePalette;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Cache, one of the two worlds of layer 3 (docs/layers/cache/README.md): "sunken treasure but I can breathe".
 * Settled coordinates and constants shared by terrain, massing, walk, and tests.
 *
 * <p>x is east, z is south, the giant chest sits on the central mound at (0, 0). You arrive on the
 * south wooden ledge and look north into the sun-lit cavern.
 */
public final class Cache {
    private Cache() {}

    public static final String ID = "cache";
    public static final BlockPos ORIGIN = new BlockPos(0, 48, -3072);

    public static final int GROTTO = 26;
    public static final int LAGOON_FLOOR = 38;
    public static final int LAGOON_WATER = 39;
    public static final int SAND = 44;
    public static final int DOOR_FLOOR = 46;
    public static final int MOUND = 48;
    public static final int ENTRY = 58;
    public static final int SHELF = 78;

    public static final int CAVERN_RADIUS = 140;
    public static final int HOLE_RADIUS = 38;
    public static final int LAGOON_IN = 46;
    public static final int LAGOON_OUT = 57;

    static final int HALF = 152;
    private static final int UNDER = 12;
    static final int OPEN_ROOF_Y = 95;

    /** Where a walk visit from the playground can start. */
    static final Map<String, Site.Arrival> VISITS = Map.of(
            "in", new Site.Arrival("in", new Vec3(0.5, ENTRY + 1, 126.5), 180),
            "lagoon", new Site.Arrival("lagoon", new Vec3(0.5, SAND + 1, 66.5), 180),
            "shelf", new Site.Arrival("shelf", new Vec3(84.5, SHELF + 1, -84.5), 135),
            "whale", new Site.Arrival("whale", new Vec3(-62.5, SAND + 1, 10.5), 90),
            "deep", new Site.Arrival("deep", new Vec3(57.5, CacheDeep.FLOOR + 1, -98.5), 30),
            "grotto", new Site.Arrival("grotto", new Vec3(68.5, GROTTO + 1, -112.5), -45));

    private static Plot plot(String id, Kind kind, int x, int y, int z, int r, Direction faces, int ax, int ay, int az) {
        return new Plot(id, kind, x, y, z, r, faces, new BlockPos(ax, ay, az), Reach.PLAIN);
    }

    public static final List<Plot> PLOTS = List.of(
            plot("entry", Kind.ENTRY, 0, ENTRY, 126, 9, Direction.NORTH, 0, ENTRY + 1, 116),
            plot("combat_shrine", Kind.SHRINE, 40, SAND, 106, 11, Direction.WEST, 28, SAND + 1, 106),
            plot("food", Kind.SHOP, -30, SAND, 102, 5, Direction.EAST, -24, SAND + 1, 102),
            plot("tide_wheel", Kind.LANDMARK, 16, SAND, 74, 4, Direction.WEST, 11, SAND + 1, 74),
            plot("shop", Kind.SHOP, 66, SAND, 64, 8, Direction.WEST, 57, SAND + 1, 64),
            plot("finest_findings", Kind.SHOP, -22, SAND, 86, 6, Direction.EAST, -15, SAND + 1, 86),
            plot("wide_spot", Kind.BRANCH, -88, SAND, -33, 24, Direction.EAST, -63, SAND + 1, -33),
            plot("tall_spot", Kind.BRANCH, 98, DOOR_FLOOR, -14, 22, Direction.WEST, 75, DOOR_FLOOR + 1, -14),
            plot("door_west", Kind.BRANCH, -106, DOOR_FLOOR, 52, 10, Direction.EAST, -95, DOOR_FLOOR + 1, 52),
            plot("door_east", Kind.BRANCH, 110, DOOR_FLOOR, 54, 10, Direction.WEST, 99, DOOR_FLOOR + 1, 54),
            plot("door_north", Kind.BRANCH, 0, DOOR_FLOOR, -116, 10, Direction.SOUTH, 0, DOOR_FLOOR + 1, -105),
            plot("door_high", Kind.BRANCH, 96, SHELF, -84, 10, Direction.WEST, 85, SHELF + 1, -84),
            plot("diving_bell", Kind.TRAVEL, 56, SAND, -88, 14, Direction.SOUTH, 56, SAND + 1, -73),
            plot("mountain_shrine", Kind.SHRINE, -34, SAND, 64, 5, Direction.EAST, -28, SAND + 1, 64),
            plot("reroll_shrine", Kind.SHRINE, 74, GROTTO, -112, 4, Direction.WEST, 69, GROTTO + 1, -112));

    public static Plot plot(String id) {
        return PLOTS.stream().filter(p -> p.id().equals(id)).findFirst().orElseThrow(() -> new IllegalArgumentException("No plot " + id));
    }

    public static Site build() {
        return build(false, false);
    }

    /** @param bare without stand-ins on the plots, to check the ground every builder gets */
    public static Site build(boolean bare) {
        return build(bare, false);
    }

    /**
     * @param bare     without stand-ins on the plots
     * @param openRoof omits the ceiling dome above y=95 so the whole cavern can be viewed from above
     */
    public static Site build(boolean bare, boolean openRoof) {
        Site site = new Site(ID, ORIGIN, 0xCAC4E001L);
        site.biome = Biomes.WARM_OCEAN;
        Sculpt s = site.sculpt;
        Land land = shape();
        land.build(s, CachePalette.SKIN);
        lagoonWater(s);
        causeway(s);
        cavern(s, openRoof);
        if (!openRoof) waterfalls(s);
        entryLedge(s);
        neShelf(s);
        grotto(s);
        ensurePlots(s);
        lighting(s, land);
        if (bare) site.plots.addAll(PLOTS);
        else {
            CacheMassing.build(s, land, openRoof);
            // Under the bow of the ship on its chains.
            site.sights.put("wreck", new Vec3(-59.5, SAND + 1, -32.5));
            PumpHouse.build(site, s);
            CacheDoors.build(site, s);
            CacheChest.build(site, s);
            CachePlaces.build(site, s, land);
            CacheLagoon.build(site, s);
            CacheDeep.build(site, s);
            CacheBell.build(site, s, openRoof);
            CacheFinds.build(site, s, openRoof);
            CacheWorks.build(site, s);
            CacheIron.build(site, s);
            CacheWhale.build(site, s);
            CacheTubes.build(site, s);
            CacheReef.build(s, land);
            Bottlings.build(site, s);
            CacheLagoon.still(site, s);
        }
        settle(s);
        Plot entry = plot("entry");
        site.arrival("in", entry.x() + 0.5, entry.y() + 1, entry.z() + 0.5, 180);
        // Under the deep: nobody gets there, and if they do they come back.
        site.pits.add(box(-300, -80, -300, 300, CacheDeep.FLOOR - 8, 300));
        cameras(site);
        return site;
    }

    /** Sand with nothing under it would slide away the first time something beside it changes: its lowest block is stone. */
    private static void settle(Sculpt s) {
        int[] b = s.v.bounds();
        for (int x = b[0]; x <= b[3]; x++) for (int z = b[2]; z <= b[5]; z++) for (int y = b[1]; y <= b[4]; y++) {
            BlockState there = s.v.at(x, y, z);
            if (there.getBlock() instanceof FallingBlock && FallingBlock.isFree(s.v.at(x, y - 1, z))) s.set(x, y, z, Blocks.SMOOTH_SANDSTONE);
        }
    }

    // ---- Land ------------------------------------------------------------------------------------

    static Land shape() {
        Land land = new Land(HALF, UNDER, 0xCAC4E);
        land.terrace(SAND, 6, 0, Lobe.of(0, 0, CAVERN_RADIUS + 8));

        // Gentle pale-sand ripples outside the lagoon and mound.
        land.reshape((x, z, h) -> {
            double d = Math.hypot(x, z);
            if (d < 64 || d > CAVERN_RADIUS - 4) return h;
            double ripple = Noise.fbm(201, x / 28.0, z / 28.0, 2);
            double edgeFade = Noise.step(64, 76, d) * Noise.step(CAVERN_RADIUS - 4, CAVERN_RADIUS - 18, d);
            return h + (ripple - 0.35) * 1.4 * edgeFade;
        });
        // Dunes between the paths, and shelves of rock at the foot of the wall. Neither where something stands.
        land.reshape((x, z, h) -> {
            double d = Math.hypot(x, z), calm = calm(x, z);
            if (d < 68 || calm <= 0) return h;
            double dune = Math.max(0, Noise.fbm(211, x / 30.0, z / 30.0, 2) - 0.52) * 19 * Noise.step(68, 82, d) * Noise.step(126, 112, d);
            double a = Math.atan2(z, x), high = Noise.fbm(212, Math.cos(a) * 5 + 9, Math.sin(a) * 5 + 9, 2);
            double shelf = Math.max(0, high - 0.38) * 34 * Noise.step(114, 138, d + (Noise.at(213, x / 9.0, 0, z / 9.0) - 0.5) * 9);
            return h + Math.max(dune, Math.floor(shelf / 3) * 3) * calm;
        });

        // Central mound (48) and surrounding lagoon ring (38), keeping the south causeway dry.
        land.reshape((x, z, h) -> {
            double d = Math.hypot(x, z);
            boolean onCauseway = z > 0 && Math.abs(x) <= 6;
            if (d <= LAGOON_IN - 0.5) return MOUND;
            if (onCauseway && d <= LAGOON_OUT + 7) return causewayHeight(z);
            if (d < LAGOON_IN + 0.8) return Noise.lerp((d - (LAGOON_IN - 0.5)) / 1.3, MOUND, LAGOON_FLOOR);
            if (d <= LAGOON_OUT - 0.5) return LAGOON_FLOOR;
            // A rim of rock, so that the tide has an edge, and four beaches to walk out on.
            if (d <= LAGOON_OUT + 5.5) return Noise.lerp(Math.min(1, (d - (LAGOON_OUT - 0.5)) / (beach(x, z) ? 6.0 : 1.2)), LAGOON_FLOOR, SAND);
            return h;
        });

        land.roads();
        double broad = 3.2, path = 2.5;
        // Main south spine from entry stair bottom to the causeway.
        land.road(broad, 4, new double[][] {{0, 102, SAND}, {0, 82, SAND}, {0, 62, SAND}});
        // South shrines, food, tide wheel, shop.
        land.road(path, 4, new double[][] {{0, 100, SAND}, {-14, 101, SAND}, {-24, 102, SAND}});
        land.road(path, 4, new double[][] {{0, 100, SAND}, {16, 104, SAND}, {28, 106, SAND}});
        land.road(path, 4, new double[][] {{0, 74, SAND}, {11, 74, SAND}});
        land.road(path, 4, new double[][] {{0, 74, SAND}, {-16, 68, SAND}, {-28, 64, SAND}});
        land.road(path, 4, new double[][] {{16, 74, SAND}, {38, 68, SAND}, {57, 64, SAND}});
        // West ring to door_west, wide_spot, and door_north.
        land.road(path, 4, new double[][] {{-28, 64, SAND}, {-62, 58, 45}, {-95, 52, DOOR_FLOOR}});
        land.road(path, 4, new double[][] {{-62, 58, 45}, {-68, 16, SAND}, {-63, -33, SAND}});
        land.road(path, 4, new double[][] {{-63, -33, SAND}, {-48, -80, SAND}, {-22, -100, 45}, {0, -105, DOOR_FLOOR}});
        // East ring to door_east, wall stair foot, tall_spot, diving_bell, grotto stair, and door_north.
        land.road(path, 4, new double[][] {{57, 64, SAND}, {80, 58, 45}, {99, 54, DOOR_FLOOR}});
        land.road(path, 4, new double[][] {{99, 54, DOOR_FLOOR}, {116, 44, 45}, {126, 31, SAND}});
        land.road(path, 4, new double[][] {{80, 58, 45}, {72, 18, 45}, {75, -14, DOOR_FLOOR}});
        land.road(path, 4, new double[][] {{75, -14, DOOR_FLOOR}, {68, -50, SAND}, {56, -73, SAND}});
        land.road(path, 4, new double[][] {{56, -73, SAND}, {42, -96, SAND}, {30, -112, SAND}});
        land.road(path, 4, new double[][] {{30, -112, SAND}, {14, -108, 45}, {0, -105, DOOR_FLOOR}});

        // Flatten the floor-level plots (entry, door_high, and reroll_shrine are built separately).
        for (Plot p : PLOTS) {
            if (p.id().equals("entry") || p.id().equals("door_high") || p.id().equals("reroll_shrine")) continue;
            land.plot(p.x(), p.z(), p.radius(), p.y(), p.radius() < 7 ? 3 : 5);
        }
        land.plot(0, 0, 43, MOUND, 2);
        return land.settle();
    }

    /** Whether the lagoon's bank is a slope here and not a wall of rock. */
    private static boolean beach(int x, int z) {
        return Math.abs(Math.abs(x) - Math.abs(z) * 1.4) < 7;
    }

    /** 0 where the ground has to stay flat for what stands on it, 1 far enough away. */
    static double calm(int x, int z) {
        double near = 99;
        for (int[] p : CachePlaces.kept()) near = Math.min(near, Math.hypot(x - p[0], z - p[1]) - p[2]);
        return Noise.step(0, 5, near);
    }

    /** Gentle dry causeway height rising from SAND (44) at z=60 to MOUND (48) at z=47. */
    static int causewayHeight(int z) {
        if (z >= 60) return SAND;
        if (z >= 56) return SAND + 1;
        if (z >= 52) return SAND + 2;
        if (z >= 48) return SAND + 3;
        return MOUND;
    }

    /** Ankle-deep lagoon water at y=39 in the ring 46 <= r <= 57, leaving the south causeway dry. */
    private static void lagoonWater(Sculpt s) {
        for (int x = -LAGOON_OUT - 1; x <= LAGOON_OUT + 1; x++) {
            for (int z = -LAGOON_OUT - 1; z <= LAGOON_OUT + 1; z++) {
                if (z > 0 && Math.abs(x) <= 6) continue;
                double d = Math.hypot(x, z);
                if (d < LAGOON_IN || d > LAGOON_OUT) continue;
                // Carve clean basin floor and fill ankle-deep source water.
                if (d <= LAGOON_OUT - 0.5) {
                    s.set(x, LAGOON_FLOOR - 1, z, Blocks.SANDSTONE);
                    s.set(x, LAGOON_FLOOR, z, Blocks.SAND);
                    s.set(x, LAGOON_WATER, z, Blocks.WATER);
                    for (int y = LAGOON_WATER + 1; y <= MOUND + 2; y++) {
                        if (!s.v.isAir(x, y, z)) s.set(x, y, z, Sculpt.AIR);
                    }
                }
            }
        }
    }

    /** Dry wooden causeway crossing the south side of the lagoon from SAND (44) up to MOUND (48). */
    private static void causeway(Sculpt s) {
        for (int z = 34; z <= 64; z++) {
            int y = causewayHeight(z);
            for (int x = -5; x <= 5; x++) {
                boolean curb = Math.abs(x) == 5;
                for (int under = LAGOON_FLOOR - 2; under < y; under++) s.set(x, under, z, Blocks.SANDSTONE);
                s.set(x, y, z, curb ? Blocks.STRIPPED_DARK_OAK_WOOD : Blocks.DARK_OAK_PLANKS);
                s.clear(x, y + 1, z, x, y + 6, z);
            }
            if (z >= 38 && z <= 62 && (z - 38) % 6 == 0) {
                for (int side : new int[] {-5, 5}) {
                    s.set(side, y + 1, z, Blocks.DARK_OAK_FENCE);
                    s.set(side, y + 2, z, Blocks.DARK_OAK_FENCE);
                    s.set(side, y + 3, z, Blocks.LANTERN);
                }
            }
        }
    }

    // ---- Cavern Wall & Ceiling Dome --------------------------------------------------------------

    /** Inner ceiling height at horizontal distance r from (0, 0). Always >= 110, >= 130 over tall_spot. */
    static int ceilingY(int x, int z) {
        double r = Math.hypot(x, z);
        double u = Math.max(0.0, Math.min(1.0, (r - HOLE_RADIUS) / (double) (CAVERN_RADIUS - HOLE_RADIUS)));
        double rough = (Noise.fbm(312, x / 18.0, z / 18.0, 2) - 0.5) * 4.0;
        return Math.max(110, (int) Math.round(170.0 - 60.0 * u * u + rough));
    }

    /** Round cavern wall at radius 140 and domed ceiling with a radius-38 skylight hole (omitted above 95 if openRoof). */
    private static void cavern(Sculpt s, boolean openRoof) {
        int wallOuter = CAVERN_RADIUS + 8;
        for (int x = -wallOuter - 2; x <= wallOuter + 2; x++) {
            for (int z = -wallOuter - 2; z <= wallOuter + 2; z++) {
                double r = Math.hypot(x, z);
                if (r > wallOuter + 1) continue;

                // Inner wall radius stays >= 140 so no plot near the perimeter is clipped.
                double wallWobble = Noise.fbm(301, x / 20.0, z / 20.0, 2) * 3.5;
                double wallIn = CAVERN_RADIUS + 0.5 + wallWobble;
                int ceilBot = ceilingY(x, z);
                int ceilTop = ceilBot + 6;

                int maxY = openRoof ? OPEN_ROOF_Y : ceilTop;
                if (r >= 118) {
                    // Hard beds stand out of the wall, soft ones lie back, and a few great piers carry the ceiling.
                    double pier = pier(x, z), over = 0;
                    // Round the entry no bed is a ledge: running along one would reach the crow's nest (CacheFinds).
                    boolean noLedge = z > 0 && Math.abs(x) < 56;
                    for (int y = UNDER; y <= maxY; y++) {
                        double foot = Math.max(0, 1 - (y - SAND) / 26.0), head = Math.max(0, 1 - (ceilBot - y) / 34.0);
                        double out = CachePalette.jut(x, y, z) + pier * (6 + 5 * foot * foot + 9 * head * head);
                        if (noLedge && y > SAND + 5 && y < ENTRY + 28) out = over = Math.max(over, out);
                        if (r >= wallIn - out && r <= wallOuter) s.set(x, y, z, CachePalette.ROCK);
                    }
                }

                if (openRoof) continue;

                // Domed ceiling outside the radius-38 skylight hole.
                double a = Math.atan2(z, x);
                double holeR = HOLE_RADIUS + (Noise.at(315, Math.cos(a) * 3.0 + 7, 0, Math.sin(a) * 3.0 + 7) - 0.5) * 4.0;
                if (r >= holeR && r <= wallOuter) {
                    for (int y = ceilBot; y <= ceilTop; y++) s.set(x, y, z, CachePalette.CEILING);
                    // Hanging stalactites and kelp curtains around the skylight rim.
                    if (r <= holeR + 4.5) {
                        double hangRoll = s.roll(x, ceilBot, z, 33);
                        if (hangRoll < 0.22) {
                            int len = 2 + (int) (s.roll(x, ceilBot, z, 34) * 6);
                            for (int h = 1; h <= len; h++) s.set(x, ceilBot - h, z, Blocks.DARK_PRISMARINE);
                        } else if (hangRoll > 0.84) {
                            int len = 4 + (int) (s.roll(x, ceilBot, z, 35) * 11);
                            for (int h = 1; h <= len; h++) s.set(x, ceilBot - h, z, (h & 1) == 0 ? Blocks.PRISMARINE_WALL : Blocks.MOSS_BLOCK);
                        }
                    }
                }
            }
        }
    }

    /** Where the piers stand, in degrees from east to south: between the doors, clear of the stair and the shelf. */
    private static final double[] PIERS = {60, 120, 187, 212, 238, 288, 305};

    /** 1 in the middle of a pier, 0 beside it. */
    private static double pier(int x, int z) {
        double best = 0, a = Math.toDegrees(Math.atan2(z, x));
        for (double p : PIERS) {
            double off = Math.abs(((a - p) % 360 + 540) % 360 - 180) * Math.PI / 180 * CAVERN_RADIUS / 11;
            if (off < 1) best = Math.max(best, Math.sqrt(1 - off * off));
        }
        return best;
    }

    /** Water falling from a spring at {@code top}. Where water flows (not in the run world, StillWaterMixin) a fall without one dries up, and a spring runs into every gap beside it: so it sits in rock. */
    static void fall(Sculpt s, int x, int bottom, int top, int z) {
        for (int y = bottom; y < top; y++) s.set(x, y, z, Land.FALLING);
        s.set(x, top, z, Blocks.WATER);
        for (int k = 0; k < 4; k++) {
            int nx = x + (k == 0 ? 1 : k == 1 ? -1 : 0), nz = z + (k == 2 ? 1 : k == 3 ? -1 : 0);
            if (!s.v.isFull(nx, top, nz) && !s.v.at(nx, top, nz).is(Blocks.WATER)) s.set(nx, top, nz, CachePalette.ROCK);
        }
        if (s.v.isAir(x, top + 1, z)) s.set(x, top + 1, z, CachePalette.ROCK);
    }

    /** Three slender waterfalls dropping from the skylight hole rim onto the mound's back and flanks. */
    private static void waterfalls(Sculpt s) {
        int[][] falls = {{-36, -16}, {0, -39}, {36, -16}};
        for (int[] f : falls) {
            int fx = f[0], fz = f[1];
            int topY = ceilingY(fx, fz);
            for (int dx = 0; dx <= 1; dx++) fall(s, fx + dx, MOUND + 1, topY, fz);
            // Small catch basin at mound edge so the fall lands cleanly.
            for (int dx = -1; dx <= 2; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    boolean inner = dx >= 0 && dx <= 1 && dz == 0;
                    if (inner) {
                        s.set(fx + dx, MOUND - 1, fz + dz, Blocks.SANDSTONE);
                        s.set(fx + dx, MOUND, fz + dz, Blocks.WATER);
                    } else if (s.v.isFull(fx + dx, MOUND, fz + dz)) {
                        s.set(fx + dx, MOUND, fz + dz, Blocks.STONE);
                    }
                }
            }
        }
    }

    // ---- Entry Ledge, NE Shelf & Grotto ----------------------------------------------------------

    /** South wooden entry ledge at y=58 with a walkable ramp descending north to y=44. */
    private static void entryLedge(Sculpt s) {
        int cx = 0, cz = 126;
        // Rocky cliff supporting the entry ledge.
        for (int x = -12; x <= 12; x++) {
            for (int z = 115; z <= 138; z++) {
                double d = Math.hypot(x - cx, z - cz);
                if (d > 11.2) continue;
                for (int y = SAND - 1; y < ENTRY; y++) {
                    if (y >= ENTRY - 2) s.set(x, y, z, Blocks.STONE);
                    else s.set(x, y, z, CachePalette.ROCK);
                }
                if (d <= 9.6) {
                    s.set(x, ENTRY, z, Blocks.DARK_OAK_PLANKS);
                    s.clear(x, ENTRY + 1, z, x, ENTRY + 10, z);
                }
            }
        }
        // Crack in the south cavern wall behind the entry ledge.
        for (int x = -3; x <= 3; x++) {
            for (int z = 136; z <= 143; z++) {
                int half = Math.max(1, 3 - (z - 136) / 3);
                if (Math.abs(x) <= half) s.clear(x, ENTRY + 1, z, x, ENTRY + 7, z);
            }
        }
        // Flat landing at z=116 (approach for entry plot), then 1-block-per-step wooden ramp z=115..102.
        for (int x = -4; x <= 4; x++) {
            for (int y = SAND - 1; y < ENTRY; y++) s.set(x, y, 116, Blocks.DARK_OAK_LOG);
            s.set(x, ENTRY, 116, Blocks.DARK_OAK_PLANKS);
            s.clear(x, ENTRY + 1, 116, x, ENTRY + 8, 116);
        }
        for (int z = 115; z >= 102; z--) {
            int y = SAND + (z - 102);
            for (int x = -4; x <= 4; x++) {
                boolean rail = Math.abs(x) == 4;
                for (int under = SAND - 1; under < y; under++) s.set(x, under, z, rail ? Blocks.DARK_OAK_LOG : Blocks.STONE);
                s.set(x, y, z, rail ? Blocks.STRIPPED_DARK_OAK_WOOD : Blocks.DARK_OAK_PLANKS);
                s.clear(x, y + 1, z, x, y + 8, z);
                if (rail && z > 102) {
                    s.set(x, y + 1, z, Blocks.DARK_OAK_FENCE);
                    if ((z - 102) % 4 == 2) s.set(x, y + 2, z, Blocks.LANTERN);
                }
            }
        }
        // Corner lanterns on entry ledge outside the plot radius (at r ~ 10.2).
        for (int side : new int[] {-9, 9}) {
            s.set(side, ENTRY, 120, Blocks.DARK_OAK_PLANKS);
            s.set(side, ENTRY + 1, 120, Blocks.DARK_OAK_FENCE);
            s.set(side, ENTRY + 2, 120, Blocks.LANTERN);
        }
    }

    /** NE rock shelf at y=78 for door_high and continuous walkable stair climbing the east cavern wall. */
    private static void neShelf(Sculpt s) {
        // Shelf platform around door_high (96, 78, -84, r=10) and west landing covering VISITS "shelf" (84, 79, -84).
        for (int x = 76; x <= 116; x++) {
            for (int z = -104; z <= -66; z++) {
                double dPlot = Math.hypot(x - 96, z + 84);
                double dLanding = Math.hypot((x - 86) / 10.0, (z + 84) / 10.0);
                double dTopJoin = Math.hypot(x - 106, z + 74);
                boolean onShelf = dPlot <= 11.2 || dLanding <= 1.0 || dTopJoin <= 7.5;
                if (!onShelf) continue;
                int depth = (int) Math.round(10 - Math.min(dPlot, dLanding * 10) * 0.45);
                for (int y = SHELF - Math.max(4, depth); y < SHELF; y++) s.set(x, y, z, CachePalette.ROCK);
                s.set(x, SHELF, z, Blocks.SMOOTH_STONE);
                s.clear(x, SHELF + 1, z, x, SHELF + 14, z);
            }
        }
        // Continuous wall stair hugging the east cavern wall from (126, 44, 31) up to (106, 78, -74).
        double a0 = Math.toRadians(14.0);
        double a1 = Math.toRadians(-35.0);
        int steps = 420;
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps;
            double a = a0 + (a1 - a0) * t;
            int y = (int) Math.round(SAND + (SHELF - SAND) * t);
            for (double r = 126.0; r <= 132.5; r += 0.5) {
                int x = (int) Math.round(Math.cos(a) * r);
                int z = (int) Math.round(Math.sin(a) * r);
                // Keep door_high plot disk untouched by lower stair steps.
                if (Math.hypot(x - 96, z + 84) <= 10.5 && y < SHELF) continue;
                for (int under = y - 5; under < y; under++) s.set(x, under, z, CachePalette.ROCK);
                s.set(x, y, z, r < 127.0 ? Blocks.STONE_BRICKS : Blocks.SMOOTH_STONE);
                s.clear(x, y + 1, z, x, y + 7, z);
            }
            if (i % 45 == 20) {
                int lx = (int) Math.round(Math.cos(a) * 126.0);
                int lz = (int) Math.round(Math.sin(a) * 126.0);
                if (Math.hypot(lx - 96, lz + 84) > 11.0) {
                    s.set(lx, y + 1, lz, Blocks.STONE_BRICK_WALL);
                    s.set(lx, y + 2, lz, Blocks.LANTERN);
                }
            }
        }
        // Lanterns along the shelf west edge (outside door_high r=10 and VISITS "shelf").
        for (int lz : new int[] {-92, -76}) {
            s.set(80, SHELF + 1, lz, Blocks.STONE_BRICK_WALL);
            s.set(80, SHELF + 2, lz, Blocks.LANTERN);
        }
    }

    /** Underground grotto at y=26 for reroll_shrine and diving bell bottom, glowing grotto pool, and long walkable stone stair from sand. */
    private static void grotto(Sculpt s) {
        // 1. Carve the grotto chamber: west basin under diving_bell (56, -88) and east hall around reroll_shrine (74, -112)
        // with extra eastward room for a glowing pool and focal landmark straight ahead from the stair entrance.
        for (int x = 42; x <= 90; x++) {
            for (int z = -125; z <= -74; z++) {
                double dEast = Math.hypot(x - 77, z + 112) - 11.5;
                double dWest = Math.hypot(x - 56, z + 88) - 11.5;
                double dLink = segmentDist(56, -88, 70, -112, x, z) - 5.5;
                double d = Math.min(dEast, Math.min(dWest, dLink));
                if (d > 2.5) continue;
                int ceil = GROTTO + 11 - (int) Math.max(0, d + 1);
                if (d <= 0) {
                    for (int y = GROTTO - 4; y < GROTTO; y++) s.set(x, y, z, Blocks.STONE);
                    s.set(x, GROTTO, z, Blocks.SMOOTH_STONE);
                    s.clear(x, GROTTO + 1, z, x, ceil, z);
                    // Solid ceiling roof so diving_bell plot at y=44 stays completely supported.
                    for (int y = ceil + 1; y <= Math.min(ceil + 3, SAND - 3); y++) s.set(x, y, z, CachePalette.ROCK);
                    // Shallow glowing grotto pool (1 block deep, water at y=26) wrapping north/east/south-east
                    // outside reroll_shrine (74, -112, r=4) and clear of the stair & west corridor.
                    double dShrine = Math.hypot(x - 74, z + 112);
                    boolean onWalkway = dShrine <= 4.7 || (x <= 71 && z >= -115 && z <= -109) || dLink <= 0.5 || dWest <= 0.5;
                    boolean inPoolArc = dEast <= 0.0 && (x >= 79 || z <= -117 || (z >= -107 && x >= 71));
                    if (!onWalkway && inPoolArc) {
                        boolean glow = Math.floorMod(x + z, 5) == 0 && Math.floorMod(x - z, 4) == 0;
                        s.set(x, GROTTO - 2, z, Blocks.DARK_PRISMARINE);
                        s.set(x, GROTTO - 1, z, glow ? Blocks.SEA_LANTERN : Blocks.DARK_PRISMARINE);
                        s.set(x, GROTTO, z, Blocks.WATER);
                    }
                    // Organic ceiling stalactites outside the central shrine disk.
                    if (dShrine > 5.0 && d < -1.0 && s.roll(x, ceil, z, 88) < 0.08) {
                        int len = 1 + (int) (s.roll(x, ceil, z, 89) * 3);
                        for (int h = 0; h < len; h++) {
                            s.set(x, ceil - h, z, h == len - 1 ? Blocks.PRISMARINE_WALL : Blocks.DARK_PRISMARINE);
                        }
                    }
                } else {
                    for (int y = GROTTO - 2; y <= ceil + 2; y++) s.set(x, y, z, CachePalette.ROCK);
                }
            }
        }
        // Two slender waterfalls trickling down the far east grotto wall into the glowing pool, flanking the anchor.
        for (int wz : new int[] {-118, -106}) {
            int wx = 85;
            s.set(wx, GROTTO - 1, wz, Blocks.SEA_LANTERN);
            s.set(wx, GROTTO, wz, Blocks.WATER);
            fall(s, wx, GROTTO + 1, GROTTO + 9, wz);
        }
        // Warm ceiling lanterns in the grotto (keep reroll_shrine r=4 clear!).
        int[][] grottoLights = {{66, -112}, {62, -104}, {56, -98}, {64, -88}, {48, -88}, {74, -104}, {81, -118}, {81, -106}};
        for (int[] l : grottoLights) {
            s.set(l[0], GROTTO + 10, l[1], Blocks.CHAIN);
            s.set(l[0], GROTTO + 9, l[1], Blocks.LANTERN);
        }

        // 2. Long walkable stone stair descending from sand (30, 44, -112) east to grotto (66, 26, -112).
        // 36 blocks horizontal for 18 blocks vertical = 1 block down every 2 blocks.
        for (int x = 28; x <= 68; x++) {
            int stepY = x <= 30 ? SAND : x >= 66 ? GROTTO : SAND - (x - 30) / 2;
            for (int z = -115; z <= -109; z++) {
                boolean wall = z == -115 || z == -109;
                if (wall) {
                    if (x >= 30 && x <= 66) {
                        for (int y = stepY; y <= stepY + 6; y++) s.set(x, y, z, Blocks.STONE_BRICKS);
                    }
                    continue;
                }
                for (int y = stepY - 3; y < stepY; y++) s.set(x, y, z, Blocks.STONE);
                s.set(x, stepY, z, Blocks.SMOOTH_STONE);
                s.clear(x, stepY + 1, z, x, stepY + 5, z);
                // Tunnel ceiling once below sand surface.
                if (x >= 34 && x <= 65 && stepY + 6 < SAND) {
                    s.set(x, stepY + 6, z, Blocks.STONE_BRICKS);
                }
            }
            // Warm inset wall lanterns every 6 blocks along the stair tunnel.
            if (x >= 32 && x <= 64 && (x - 32) % 6 == 0) {
                s.set(x, stepY + 3, -115, Blocks.OCHRE_FROGLIGHT);
                s.set(x, stepY + 3, -109, Blocks.OCHRE_FROGLIGHT);
            }
        }
        // Stone archway at the stair entrance on the sand.
        for (int y = SAND + 1; y <= SAND + 6; y++) {
            s.set(30, y, -115, Blocks.STONE_BRICKS);
            s.set(30, y, -109, Blocks.STONE_BRICKS);
        }
        s.box(30, SAND + 6, -115, 30, SAND + 6, -109, Blocks.STONE_BRICKS);
        s.set(30, SAND + 5, -112, Blocks.LANTERN);
    }

    /** Guarantees every Plot is completely flat, solid at plot.y(), and clear for 3 blocks above. */
    private static void ensurePlots(Sculpt s) {
        for (Plot p : PLOTS) {
            BlockState floor = switch (p.id()) {
                case "entry" -> Blocks.DARK_OAK_PLANKS.defaultBlockState();
                case "door_high", "reroll_shrine" -> Blocks.SMOOTH_STONE.defaultBlockState();
                default -> Blocks.SAND.defaultBlockState();
            };
            BlockState sub = p.id().equals("entry") || p.id().equals("door_high") || p.id().equals("reroll_shrine")
                    ? Blocks.STONE.defaultBlockState()
                    : Blocks.SANDSTONE.defaultBlockState();
            int r = p.radius();
            for (int x = p.x() - r; x <= p.x() + r; x++) {
                for (int z = p.z() - r; z <= p.z() + r; z++) {
                    if (Math.hypot(x - p.x(), z - p.z()) > r) continue;
                    s.set(x, p.y() - 1, z, sub);
                    s.set(x, p.y(), z, floor);
                    s.clear(x, p.y() + 1, z, x, p.y() + 3, z);
                }
            }
            // Ensure approach feet position is standable and clear.
            BlockPos app = p.approach();
            if (!s.v.isFull(app.getX(), app.getY() - 1, app.getZ())) s.set(app.getX(), app.getY() - 1, app.getZ(), sub);
            s.clear(app.getX(), app.getY(), app.getZ(), app.getX(), app.getY() + 2, app.getZ());
        }
    }

    /** Copper lamps along the paths, and floor lights in the grotto. The cavern's own green light is client/sky/CacheScene. */
    private static void lighting(Sculpt s, Land land) {
        Plot grotto = plot("reroll_shrine");
        for (int x = grotto.x() - grotto.radius(); x <= grotto.x() + grotto.radius(); x++) {
            for (int z = grotto.z() - grotto.radius(); z <= grotto.z() + grotto.radius(); z++) {
                int mx = Math.floorMod(x, 6);
                if (mx % 3 != 0 || mx != Math.floorMod(z, 6)) continue;
                if (Math.hypot(x - grotto.x(), z - grotto.z()) <= grotto.radius() && s.v.isFull(x, grotto.y(), z) && s.v.isAir(x, grotto.y() + 1, z)) {
                    s.set(x, grotto.y(), z, Blocks.OCHRE_FROGLIGHT);
                }
            }
        }
        // Lantern posts along main paths outside plot radii.
        int[][] posts = {
                {-10, 96}, {10, 96}, {-10, 82}, {10, 82}, {-14, 68}, {32, 68},
                {-52, 58}, {-82, 54}, {82, 56}, {114, 40},
                {-68, 22}, {-66, -8}, {-52, -72}, {-16, -100},
                {74, 24}, {70, -44}, {44, -96}, {18, -108}
        };
        for (int[] p : posts) {
            if (nearAnyPlot(p[0], p[1], 1)) continue;
            int y = land.top(p[0], p[1]);
            if (y == Land.NONE || y < SAND) continue;
            CacheIron.lamp(s, p[0], y, p[1]);
        }
    }

    static boolean nearAnyPlot(int x, int z, int pad) {
        for (Plot p : PLOTS) {
            if (Math.hypot(x - p.x(), z - p.z()) <= p.radius() + pad) return true;
        }
        return false;
    }

    private static double segmentDist(double ax, double az, double bx, double bz, double x, double z) {
        double dx = bx - ax, dz = bz - az, len = dx * dx + dz * dz;
        double t = len == 0 ? 0 : Math.max(0, Math.min(1, ((x - ax) * dx + (z - az) * dz) / len));
        return Math.hypot(x - ax - dx * t, z - az - dz * t);
    }

    // ---- Cameras ---------------------------------------------------------------------------------

    private static void cameras(Site site) {
        site.camera("arrive", 0, 62, 130, 0, 62, 0);
        site.camera("hero", -48, 72, 118, 0, 60, -10);
        site.camera("map_above", 0, 235, 70, 0, 48, 0);
        site.camera("cavern_high", -70, 96, 95, 10, 48, -10);
        site.camera("lagoon", 30, 56, 76, 0, 44, 48);
        site.camera("wreck", -44, 62, 10, -88, 62, -33);
        site.camera("pump_house", 48, 68, 30, 98, 72, -14);
        site.camera("shelf", 52, 86, -54, 96, 80, -84);
        site.camera("grotto", 65, 30, -112, 84, 29, -112);
        site.camera("doors", -78, 54, 56, -106, 50, 52);
    }
}
