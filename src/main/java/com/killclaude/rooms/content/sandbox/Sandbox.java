package com.killclaude.rooms.content.sandbox;

import static com.killclaude.rooms.level.Site.box;

import com.killclaude.rooms.content.sandbox.built.hourglass.Hourglass;
import com.killclaude.rooms.content.sandbox.built.pyramid.Pyramid;
import com.killclaude.rooms.content.sandbox.built.toy_boat.ToyBoat;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Plot.Kind;
import com.killclaude.rooms.level.Plot.Reach;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Land.Lobe;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Beach;
import com.killclaude.rooms.style.CopyPressSpot;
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
 * The Sandbox, layer 2's main area (docs/layers/sandbox/README.md): the biggest sandcastle ever, on a hill in a wooden
 * sandbox 300 blocks across, with the canyon round its south side that the sand was dug out of.
 *
 * <p><b>A rough shape for james to look at.</b> The land is a first pass; everything standing on it is a stand-in from
 * {@link Massing}. x is east, z is south. You arrive in the south and look north. The castle is at (0, 0).
 */
public final class Sandbox {
    private Sandbox() {}

    /** Ground block of the flat sand, the castle hill, the canyon's floor and the ledge halfway down. */
    public static final int BEACH = 60, COURT = 72, CANYON = 26, LEDGE = 43;
    /** The finale's floor, round (0, 0), at {@link #COURT}. */
    public static final double ARENA = 26;
    /** Inside of the sandbox's frame, on all four sides. */
    public static final int FRAME = 146;

    public static final BlockPos ORIGIN = new BlockPos(0, 48, 3072);
    /** How the castle looks once it has been knocked down for the finale. Only for pictures: in a run it will be a stage. */
    static final boolean FALLEN = false;
    static final int HALF = 158;
    private static final int UNDER = 0;

    /** The middle of the canyon, west to east. */
    private static final double[][] GORGE = {{-170, -64}, {-124, -20}, {-90, 34}, {-44, 66}, {4, 74}, {54, 64}, {96, 28}, {126, -18}, {170, -62}};

    /** A side arm that climbs out of the canyon towards the west of the castle: {x, z, floor}. */
    private static final double[][] ARM = {{-92, 34, CANYON + 1}, {-84, 14, 37}, {-76, -4, 51}, {-68, -16, 64}};

    private static Plot plot(String id, Kind kind, int x, int y, int z, int r, Direction faces, int ax, int ay, int az) {
        return new Plot(id, kind, x, y, z, r, faces, new BlockPos(ax, ay, az), Reach.PLAIN);
    }

    public static final List<Plot> PLOTS = List.of(
            plot("entry", Kind.ENTRY, 0, BEACH, 134, 9, Direction.NORTH, 0, 61, 124),
            plot("combat_shrine", Kind.SHRINE, 38, BEACH, 118, 11, Direction.WEST, 26, 61, 118),
            plot("canteen", Kind.SHOP, -20, BEACH, 108, 5, Direction.EAST, -14, 61, 108),
            plot("by_the_bucket", Kind.SHOP, 18, BEACH, 102, 6, Direction.WEST, 11, 61, 102),
            plot("spade", Kind.LANDMARK, -52, BEACH, 100, 6, Direction.EAST, -45, 61, 104),
            plot("tall_spot", Kind.BRANCH, -92, BEACH + 6, -56, 24, Direction.EAST, -66, 67, -52),
            plot("wide_spot", Kind.BRANCH, 82, BEACH + 4, -50, 30, Direction.WEST, 50, 65, -46),
            plot("bucket", Kind.SHOP, 54, BEACH + 4, 26, 13, Direction.WEST, 40, 65, 24),
            plot("door_south", Kind.BRANCH, -96, BEACH, 104, 10, Direction.EAST, -84, 61, 104),
            plot("door_west", Kind.BRANCH, -108, CANYON, 26, 9, Direction.EAST, -97, 27, 28),
            plot("door_east", Kind.BRANCH, 114, CANYON, 20, 9, Direction.WEST, 103, 27, 20),
            plot("door_north", Kind.BRANCH, 0, BEACH + 4, -108, 10, Direction.SOUTH, 0, 65, -96),
            new Plot("mountain_shrine", Kind.SHRINE, 135, Seat.TOP, -135, 5, Direction.WEST, new BlockPos(129, Seat.TOP + 1, -135), Reach.DETOUR),
            plot("reroll_shrine", Kind.SHRINE, 44, BEACH + 4, -8, 4, Direction.SOUTH, 48, 66, -3));

    /** Where a visit can start: at the way in, on the canyon's floor, before the castle's gate, in the dunes. */
    static final Map<String, Site.Arrival> VISITS = Map.of(
            "in", new Site.Arrival("in", new Vec3(0.5, BEACH + 1, 134.5), 180),
            "canyon", new Site.Arrival("canyon", new Vec3(-74.5, CANYON + 2, 48.5), -120),
            "castle", new Site.Arrival("castle", new Vec3(0.5, COURT + 1, 35.5), 180),
            "dunes", new Site.Arrival("dunes", new Vec3(9.5, BEACH + 5, -81.5), 180));

    public static Plot plot(String id) {
        return PLOTS.stream().filter(p -> p.id().equals(id)).findFirst().orElseThrow(() -> new IllegalArgumentException("No plot " + id));
    }

    public static Site build() {
        return build(false);
    }

    /** One of its maps, with this branch on each landmark spot ({@code Layer.Land}). */
    static Site build(String map, List<String> buildings) {
        return build(map, buildings, false);
    }

    /** @param bare without anything on the plots, to check the ground every builder gets */
    public static Site build(boolean bare) {
        return build("sandbox", List.of(Hourglass.ID, ToyBoat.ID), bare);
    }

    private static Site build(String map, List<String> buildings, boolean bare) {
        Site site = new Site(map, ORIGIN, 0x5A4DB0L);
        site.biome = Biomes.DESERT;
        Sculpt s = site.sculpt;
        Land land = shape();
        land.build(s, Beach.SKIN);
        river(s, land);
        TurtleWay.bed(s);
        Canyon.weather(s, land);
        Massing.frame(s);
        Seat.build(site, s);
        if (bare) site.plots.addAll(PLOTS);
        else {
            Massing.build(s, land);
            Canyon.falls(site, s, land);
            Hourglass.build(site, s);
            if (buildings.contains(Pyramid.ID)) Pyramid.build(site, s);
            else ToyBoat.build(site, s);
            Court.build(site);
            BucketShop.build(site, s);
            DoorFronts.build(site, s);
            Places.build(site, s);
            TurtleWay.build(site, s);
        }
        handprint(s, land);
        Finds.build(site, land);
        if (!bare) Works.build(site, s);
        if (!bare) QuestPlaces.build(site, s);
        plants(s, land);
        if (!bare) Ninepins.build(site, s);
        // By the row of castles that he made four of: the thing that makes another of yours.
        if (!bare) CopyPressSpot.build(site, s, -11, s.top(-11, 127, BEACH + 20, BEACH - 20) + 1, 127, Direction.EAST, new CopyPressSpot.Look(
                Blocks.SMOOTH_SANDSTONE.defaultBlockState(), Blocks.CUT_RED_SANDSTONE.defaultBlockState(), Blocks.SANDSTONE.defaultBlockState(), Blocks.STRIPPED_ACACIA_LOG, Blocks.LANTERN));
        settle(s);
        if (!bare) TurtleWay.hill(site, s);
        Plot entry = plot("entry");
        site.arrival("in", entry.x() + 0.5, entry.y() + 1, entry.z() + 0.5, 180);
        // The request, beside the way ahead: what this whole world is the answer to.
        if (!bare) s.chat(entry.x() - 4, s.top(entry.x() - 4, entry.z() - 6, entry.y() + 6, entry.y() - 4) + 1, entry.z() - 6, "killclaude.sign.sandbox.request");
        site.pits.add(box(-400, -48, -400, 400, 12, 400));
        cameras(site);
        return site;
    }

    /** Sand with nothing under it would slide away the first time something beside it changes: its lowest block is stone. */
    private static void settle(Sculpt s) {
        int[] b = s.v.bounds();
        for (int x = b[0]; x <= b[3]; x++) for (int z = b[2]; z <= b[5]; z++) for (int y = b[1]; y <= b[4]; y++) {
            BlockState there = s.v.at(x, y, z);
            if (there.getBlock() instanceof FallingBlock && FallingBlock.isFree(s.v.at(x, y - 1, z))) s.set(x, y, z, there.is(Blocks.RED_SAND) ? Blocks.SMOOTH_RED_SANDSTONE : Blocks.SMOOTH_SANDSTONE);
        }
    }

    // ---- Land ------------------------------------------------------------------------------------

    static Land shape() {
        Land land = new Land(HALF, UNDER, 0x5A4D);
        land.terrace(BEACH, 9, 0, new Lobe(-60, 0, 60, 0, 230));
        // Dunes: long crests across the wind, a gentle back and a steep face, higher towards the frame.
        land.reshape((x, z, h) -> {
            double bend = (Noise.fbm(91, x / 60.0, z / 60.0, 2) - 0.5) * 60, across = (z * 0.86 + x * 0.42 + bend) / 34, part = across - Math.floor(across);
            double wave = part < 0.72 ? Noise.step(0, 0.72, part) : Noise.step(1, 0.72, part);
            double edge = Math.max(Math.abs(x), Math.abs(z)), north = Noise.step(-40, -90, z);
            return h + wave * (3 + 7 * Noise.step(70, 140, edge) + 6 * north) * (z > 80 ? Noise.step(16, 62, Math.abs(x)) : 1) * (0.4 + Noise.at(92, x / 38.0, 0, z / 38.0));
        });
        // The castle's hill, patted steep, with a dry moat round its foot.
        land.reshape((x, z, h) -> {
            double d = Math.hypot(x, z), moat = BEACH + 4 + (Noise.at(98, x / 9.0, 0, z / 9.0) - 0.5) * 1.5;
            if (d < 36) return COURT;
            if (d < 38) return Noise.lerp((d - 36) / 2, COURT, moat);
            if (d < 42) return moat;
            if (d < 56) return Noise.lerp(Noise.step(44, 56, d), BEACH + 6, h);
            return h;
        });
        land.reshape((x, z, h) -> {
            double d = toGorge(x, z) + (Noise.fbm(93, x / 24.0, z / 24.0, 3) - 0.5) * 12;
            double wide = 17 + Noise.at(94, x / 50.0, 0, z / 50.0) * 5;
            if (d > wide + 14) return h;
            // Floor, a wall, a ledge in places, another wall.
            double ledge = 9 * Noise.step(0.42, 0.62, Noise.at(95, x / 34.0, 0, z / 34.0));
            double cut = d < wide - 4 ? CANYON + Noise.at(96, x / 12.0, 0, z / 12.0) * 2 : d < wide ? Noise.lerp((d - wide + 4) / 4, CANYON + 1, LEDGE) : d < wide + ledge ? LEDGE : LEDGE + (d - wide - ledge) * 8;
            return Math.min(h, cut);
        });
        land.reshape((x, z, h) -> {
            double best = 1e9, floor = 0;
            for (int i = 0; i + 1 < ARM.length; i++) {
                double[] a = ARM[i], b = ARM[i + 1];
                double t = along(a, b, x, z), d = Math.hypot(x - a[0] - (b[0] - a[0]) * t, z - a[1] - (b[1] - a[1]) * t);
                if (d >= best) continue;
                best = d;
                floor = a[2] + (b[2] - a[2]) * t;
            }
            double wide = 3.4 + Noise.at(99, x / 11.0, 0, z / 11.0) * 2.5;
            return best > wide + 5 ? h : Math.min(h, floor + Math.max(0, best - wide) * 9);
        });
        // Behind the castle the dunes are long ridges that the turtle's way runs between: one inside its round, a big one by the climb.
        land.reshape((x, z, h) -> {
            if (z > -40) return h;
            double wobble = (Noise.fbm(77, x / 34.0, z / 34.0, 2) - 0.5) * 12;
            // Crests like the other dunes' run over them, so that none of the ridges is a wall.
            double across = (x * 0.55 + z * 0.84 + 2 * wobble) / 19, part = across - Math.floor(across);
            double crest = part < 0.7 ? Noise.step(0, 0.7, part) : Noise.step(1, 0.7, part);
            double inner = ridge(x, z, -52, -106, 78, -107, 10, wobble);
            double corner = ridge(x, z, 62, -70, 132, -90, 15, wobble);
            double west = ridge(x, z, -138, -100, -94, -138, 16, wobble);
            double high = Math.max(Math.max(16 * inner, 20 * corner), 22 * west);
            return Math.max(h, BEACH + 1 + high * (0.62 + 0.5 * crest));
        });
        land.reshape(Seat::dune);
        land.reshape(TurtleWay::ground);
        land.roads();
        double broad = 3.4, path = 2.6;
        land.road(broad, 5, new double[][] {{0, 130, BEACH}, {0, 112, BEACH}, {0, 99, BEACH + 1}});
        land.road(broad, 6, new double[][] {{0, 49, BEACH + 4.5}, {0, 42, BEACH + 7.5}, {0, 32, COURT}, {0, 28, COURT}});
        // Round the castle, along the canyon's inner rim, and up to meet the way to the gate.
        double[][] ring = new double[33][];
        for (int i = 0; i < 33; i++) {
            double a = i * Math.PI / 16;
            ring[i] = new double[] {Math.cos(a) * 49, Math.sin(a) * 45 - 3, BEACH + 4 + 3.5 * Math.pow(Math.max(0, Math.sin(a)), 8)};
        }
        land.road(path, 5, ring);
        land.road(path, 6, new double[][] {{-47, -14, BEACH + 4}, {-56, -34, BEACH + 5}, {-68, -52, BEACH + 6}});
        land.road(path, 6, new double[][] {{47, -14, BEACH + 4}, {48, -32, BEACH + 4}, {50, -46, BEACH + 4}});
        land.road(path, 5, new double[][] {{30, 0, COURT}, {38, -1, COURT - 3}, {48, -3, BEACH + 4}});
        land.road(path, 5, new double[][] {{-30, 0, COURT}, {-38, -1, COURT - 3}, {-48, -3, BEACH + 4}});
        land.road(path, 6, new double[][] {{0, -30, COURT}, {0, -48, BEACH + 4}, {0, -76, BEACH + 4}});
        // Along the south shore, and down into the canyon at both ends of it.
        land.road(path, 5, new double[][] {{0, 114, BEACH}, {-20, 116, BEACH}, {-46, 112, BEACH}, {-84, 104, BEACH}});
        land.road(path, 5, new double[][] {{0, 114, BEACH}, {28, 118, BEACH}, {64, 112, BEACH}, {92, 92, BEACH}});
        land.road(path, 6, new double[][] {{-84, 104, BEACH}, {-84, 88, 56}, {-72, 76, 48}, {-52, 74, 38}, {-60, 58, CANYON + 3}, {-76, 48, CANYON + 1}});
        land.road(path, 6, new double[][] {{92, 92, BEACH}, {94, 76, 55}, {82, 64, 46}, {66, 73, 37}, {72, 52, CANYON + 3}, {84, 42, CANYON + 1}});
        // Level spots beyond it: where a Subagent gets lost, and a chest.
        land.road(5.6, 3, new double[][] {{-128, -126, 63}, {-118, -124, 63}, {-106, -126, 63}});
        // And beside the turtle's way, whose banks would bury them: chest spots.
        land.plot(-14, -58, 3, 61, 3);
        for (int[] spot : new int[][] {{-122, -134, 64}, {-100, -140, 64}, {40, -110, 69}, {-122, -106, 66}, {-24, -102, 65}, {72, -110, 68}}) land.plot(spot[0], spot[1], 3, spot[2], 3);
        // Where the mountain shrine used to be: its three mountains still stand there.
        land.plot(-46, 22, 5, BEACH + 4, 3);
        // The mountain shrine is on the seat, which lies on its own dune.
        for (Plot p : PLOTS) if (!p.id().equals("mountain_shrine")) land.plot(p.x(), p.z(), p.radius(), p.y(), p.radius() < 7 ? 3 : 6);
        land.plot(0, 0, 33, COURT, 2);
        QuestPlaces.ground(land);
        return land.settle();
    }

    /** 0 to 1: how much of a ridge of this half width along a line is here, its crest a little uneven. */
    private static double ridge(double x, double z, double ax, double az, double bx, double bz, double wide, double wobble) {
        double[] a = {ax, az}, b = {bx, bz};
        double t = along(a, b, x, z), d = Math.hypot(x - ax - (bx - ax) * t, z + wobble - az - (bz - az) * t);
        double end = Math.min(1, 0.35 + 2 * Math.min(t, 1 - t));
        return Math.max(0, 1 - d / (wide * 1.6)) * end;
    }

    static double toGorge(double x, double z) {
        double best = 1e9;
        for (int i = 0; i + 1 < GORGE.length; i++) {
            double[] a = GORGE[i], b = GORGE[i + 1];
            double t = along(a, b, x, z);
            best = Math.min(best, Math.hypot(x - a[0] - (b[0] - a[0]) * t, z - a[1] - (b[1] - a[1]) * t));
        }
        return best;
    }

    /** How far along the line from a to b the nearest point is, 0 to 1. */
    private static double along(double[] a, double[] b, double x, double z) {
        double dx = b[0] - a[0], dz = b[1] - a[1];
        return Math.max(0, Math.min(1, ((x - a[0]) * dx + (z - a[1]) * dz) / (dx * dx + dz * dz)));
    }

    /** The river of sand on the canyon's floor. */
    private static void river(Sculpt s, Land land) {
        for (int x = -FRAME; x <= FRAME; x++) for (int z = -FRAME; z <= FRAME; z++) {
            int y = land.top(x, z);
            if (y == Land.NONE || y > CANYON + 4) continue;
            double d = toGorge(x, z) + (Noise.at(97, x / 14.0, 0, z / 14.0) - 0.5) * 6;
            if (land.paved(x, z) || land.onPlot(x, z)) continue;
            s.set(x, y, z, d > 7 ? Blocks.RED_SAND : d > 6 ? Blocks.SMOOTH_SANDSTONE : Blocks.SAND);
        }
    }

    /** Somebody big patted the sand here: a palm and five fingers, a block deep. */
    private static void handprint(Sculpt s, Land land) {
        double cx = -34, cz = 106;
        double[][] fingers = {{-4.2, -3, -8.2, -5.5, 1.1}, {-3, -4.5, -4.8, -11, 1.1}, {-0.6, -5, -0.9, -12.5, 1.2}, {1.9, -4.7, 3, -11.6, 1.1}, {4.2, -3.6, 6.8, -8.8, 1}};
        for (int x = (int) cx - 11; x <= cx + 11; x++) for (int z = (int) cz - 15; z <= cz + 6; z++) {
            double d = Math.hypot((x - cx) / 5.2, (z - cz) / 4.6) - 1;
            for (double[] f : fingers) {
                double[] a = {cx + f[0], cz + f[1]}, b = {cx + f[2], cz + f[3]};
                double t = along(a, b, x, z);
                d = Math.min(d, Math.hypot(x - a[0] - (b[0] - a[0]) * t, z - a[1] - (b[1] - a[1]) * t) - f[4]);
            }
            int y = land.top(x, z);
            if (d > 0 || land.kept(x, z) > 0.5) continue;
            s.set(x, y, z, Sculpt.AIR);
            s.set(x, y - 1, z, Blocks.SMOOTH_SANDSTONE);
        }
    }

    /** Where acacias stand together: x, z, how many. Out of the way, so that the castle stays in sight. */
    private static final int[][] GROVES = {{-118, 122, 7}, {-34, 126, 3}, {118, 112, 6}, {62, 128, 3}, {124, 66, 4}, {-122, 74, 4}, {-62, 8, 2}, {24, -56, 2}, {-62, -68, 2}, {-126, -118, 4}, {-92, -128, 4}};

    /** Giant grass along the boards, where nobody weeds: x, z. */
    private static final int[][] TUFTS = {{-139, 88}, {-138, 136}, {-88, 139}, {72, 140}, {136, 130}, {140, 82}, {-140, -62}, {-136, -138}, {-98, -141}, {-139, -106}, {-141, -18}, {140, -74}};

    private static void plants(Sculpt s, Land land) {
        for (int[] g : GROVES) for (int k = 0; k < g[2]; k++) {
            double way = k * 2.4 + g[0], out = 5.5 * Math.sqrt(k);
            tree(s, land, g[0] + (int) Math.round(Math.cos(way) * out), g[1] + (int) Math.round(Math.sin(way) * out), 7 + Math.floorMod(k * 5 + g[1], 4));
        }
        for (int[] t : TUFTS) tuft(s, land, t[0], t[1]);
        for (int x = -FRAME; x <= FRAME; x++) for (int z = -FRAME; z <= FRAME; z++) {
            int y = land.top(x, z);
            if (land.kept(x, z) > 0 || TurtleWay.near(x, z) || s.v.isAir(x, y, z) || Finds.near(x, z) || y == Land.NONE || !s.v.isAir(x, y + 1, z) || land.relief(x, z, 1) > 1) continue;
            double roll = s.roll(x, y, z, 41);
            // In patches, with bare sand between them.
            double dry = Noise.step(0.52, 0.72, Noise.at(861, x / 17.0, 0, z / 17.0)), spiny = Noise.step(0.6, 0.75, Noise.at(862, x / 21.0, 0, z / 21.0));
            if (roll < 0.0008 + 0.02 * spiny) {
                if (free(s, x, y + 1, z)) for (int h = 1; h <= 3; h++) s.set(x, y + h, z, Blocks.CACTUS); // Three high, or it would grow during a run.
            } else if (roll > 0.998 - 0.07 * dry) s.set(x, y + 1, z, Blocks.DEAD_BUSH);
        }
    }

    private static void tree(Sculpt s, Land land, int x, int z, int high) {
        if (land.top(x, z) > LEDGE && land.kept(x, z) == 0 && !TurtleWay.near(x, z) && !Finds.near(x, z) && s.v.isAir(x, land.top(x, z) + 1, z)) Beach.acacia(s, x, land.top(x, z) + 1, z, high);
    }

    /** A cactus breaks beside anything solid. */
    private static boolean free(Sculpt s, int x, int y, int z) {
        for (int h = 0; h < 3; h++) for (Direction way : Direction.Plane.HORIZONTAL) if (!s.v.isAir(x + way.getStepX(), y + h, z + way.getStepZ())) return false;
        return true;
    }

    /** Blades as tall as trees, each bending its own way, and a daisy among them. */
    private static void tuft(Sculpt s, Land land, int cx, int cz) {
        for (int k = 0; k < 11; k++) {
            double way = k * 2.4, out = 1.6 * Math.sqrt(k), x = cx + 0.5 + Math.cos(way) * out, z = cz + 0.5 + Math.sin(way) * out;
            int px = (int) Math.floor(x), pz = (int) Math.floor(z), ground = land.top(px, pz);
            if (ground < LEDGE || land.kept(px, pz) > 0) continue;
            double high = 9 + 8 * s.roll(px, ground, pz, 51), lean = 2 + 4 * s.roll(px, ground, pz, 52);
            Vec3 foot = new Vec3(x, ground - 1, z), side = new Vec3(Math.cos(way), 0, Math.sin(way));
            Vec3 bend = foot.add(side.scale(lean * 0.3)).add(0, high * 0.65, 0), tip = foot.add(side.scale(lean)).add(0, high, 0);
            if (k == 0) {
                daisy(s, foot, foot.add(0, 19, 0));
                continue;
            }
            Mix blade = Mix.of(k % 3 == 0 ? Blocks.LIME_TERRACOTTA : Blocks.GREEN_TERRACOTTA);
            s.fill(Sdf.capsule(foot, bend, 0.75), blade);
            s.fill(Sdf.capsule(bend, tip, 0.5), blade);
        }
    }

    private static void daisy(Sculpt s, Vec3 foot, Vec3 head) {
        s.fill(Sdf.capsule(foot, head, 0.6), Mix.of(Blocks.GREEN_TERRACOTTA));
        int x = (int) Math.floor(head.x), y = (int) head.y, z = (int) Math.floor(head.z);
        for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) {
            double d = Math.hypot(dx, dz), petal = Math.cos(Math.atan2(dz, dx) * 8);
            if (d < 1.9) s.set(x + dx, y + 1, z + dz, Blocks.YELLOW_TERRACOTTA);
            else if (d < 5.2 && petal > -0.5) s.set(x + dx, y + (d > 4 ? 0 : 1), z + dz, Blocks.WHITE_WOOL);
        }
    }

    private static void cameras(Site site) {
        for (String id : DoorFronts.SLOTS) {
            Spot p = Spot.of(id);
            Vec3 eye = p.mid(23, 8, id.equals("door_north") || id.equals("door_west") ? 9 : -7);
            site.camera("front_" + id, eye.x, eye.y, eye.z, p.plot().x(), p.feet() + 9, p.plot().z());
        }
        site.camera("map_above", 0, 285, 120, 0, 50, 6);
        site.camera("map_corner", -215, 215, 235, 0, 50, 0);
        site.camera("arrive", 2, 66, 137, 0, 84, 0);
        site.camera("hero", -30, 92, 142, 2, 74, 0);
        site.camera("bridge", 14, 78, 106, 0, 86, 0);
        site.camera("canyon_west", -84, 31, 40, 0, 58, 66);
        site.camera("canyon_east", 62, 34, 58, 104, 48, 14);
        site.camera("bucket", 26, 58, 92, 52, 66, 36);
        site.camera("spade", -8, 82, 126, -54, 82, 92);
        site.camera("court", 3, 80, 44, 0, 92, 0);
        site.camera("hourglass", -40, 78, -20, -92, 92, -56);
        site.camera("boat", 36, 80, -8, 84, 74, -52);
        site.camera("needle_bridge", 2, 65, 88, 29, 58, 74);
        site.camera("needle_west", -128, 72, 18, -120, 52, -13);
        site.camera("shaft_south", -15, 42, 70, -19, 37, 86);
        site.camera("arm", -96, 50, 46, -78, 48, -2);
        site.camera("hand", -34, 82, 126, -34, 60, 102);
        site.camera("lid", 4, 68, 114, 11, 60, 106);
        site.camera("moat", 30, 78, 62, 14, 68, 36);
        site.camera("hall", 0, 80, 14, 0, 77, -4);
        site.camera("bells", 6, 78, 34, 0, 77, 18);
        site.camera("door", -76, 66, 100, -96, 67, 104);
        site.camera("door_canyon", 94, 30, 30, 114, 34, 20);
        site.camera("dunes", 60, 96, -40, -40, 58, -112);
        site.camera("tuft", -112, 74, 108, -140, 70, 138);
        site.camera("arena", 26, 122, 62, 0, 72, -4);
        site.camera("back", 20, 110, -140, 0, 80, 0);
    }
}
