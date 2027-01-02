package com.killclaude.rooms.content.frontier;

import static com.killclaude.rooms.level.Site.box;

import com.killclaude.rooms.style.GroveNooks;
import com.killclaude.rooms.style.ShrineNooks;
import com.killclaude.rooms.content.frontier.built.derby.Ranch;
import com.killclaude.rooms.content.frontier.built.few_shot.Gallery;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Plot.Kind;
import com.killclaude.rooms.level.Plot.Reach;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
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
 * The Frontier's main area (docs/layers/frontier/README.md): a film-set cowboy town at sundown, under a wall of rock a hundred
 * blocks high with a canyon cut into it, and stone arches wherever one would look good.
 *
 * <p>x is east, z is south. You arrive in the south and look north up Main Street. The station's yard, which is the arena, is
 * at (0, 0). The land is 420 across, larger than other worlds, because a horse covers ground three times as fast as feet.
 */
public final class Frontier {
    private Frontier() {}

    public static final String ID = "frontier";
    /** Ground block of the open country, and of the station's yard and the canyon. */
    public static final int FLOOR = 64, YARD = 66;
    /** How far the country goes before it turns to glare, and where the blocks end. */
    public static final int EDGE = 210, HALF = 236;
    /** Agreed with the storybook's land, which stands at z 4096. */
    public static final BlockPos ORIGIN = new BlockPos(0, 48, 5120);
    private static final int UNDER = 40;

    /** The Long Hall and the Squeeze behind it, from the mouth in: {x, z, half width}. */
    static final double[][] HALL = {{20, -92, 34}, {20, -112, 30}, {22, -150, 20}, {30, -172, 9}, {33, -177, 2.6}, {44, -190, 2.6}, {52, -198, 2.6}};
    /** The dry riverbed, out of the hall and off to the east. */
    private static final double[][] RIVER = {{34, -100}, {62, -72}, {110, -44}, {160, -22}, {HALF, -10}};
    /** The line: {x, z, height of its bank}. The train stands on the straight. */
    static final double[][] RAILWAY = {{-33, 0, YARD}, {-182, 0, YARD}, {-200, -14, YARD}, {-207, -44, YARD}, {-208, -112, YARD}};
    /** Boot Hill's fin, whose back is a ramp a horse will take: {x, z, top}. */
    static final double[][] BOOT_HILL = {{-150, 52, FLOOR}, {-151, 20, FLOOR + 16}, {-152, -12, FLOOR + 32}, {-152, -30, FLOOR + 32}};

    private static Plot plot(String id, Kind kind, int x, int y, int z, int r, Direction faces, int ax, int az) {
        return new Plot(id, kind, x, y, z, r, faces, new BlockPos(ax, y + 1, az), Reach.PLAIN);
    }

    public static final List<Plot> PLOTS = List.of(
            plot("entry", Kind.ENTRY, 0, FLOOR, 172, 8, Direction.NORTH, 0, 162),
            plot("general_store", Kind.SHOP, -18, FLOOR, 122, 7, Direction.EAST, -6, 122),
            plot("cantina", Kind.SHOP, 18, FLOOR, 130, 6, Direction.WEST, 6, 130),
            plot("few_shot", Kind.BRANCH, 42, FLOOR, 88, 22, Direction.WEST, 6, 88),
            plot("last_call", Kind.BRANCH, -24, FLOOR, 86, 10, Direction.EAST, -6, 86),
            plot("wanted_board", Kind.SHRINE, -14, FLOOR, 60, 5, Direction.EAST, -6, 60),
            plot("lint_trap", Kind.SHOP, 20, FLOOR, 50, 6, Direction.WEST, 6, 50),
            plot("station", Kind.ARENA, 0, YARD, 0, 34, Direction.SOUTH, 0, 36),
            plot("derby", Kind.BRANCH, 138, FLOOR, 62, 58, Direction.WEST, 78, 62),
            plot("corral", Kind.SHRINE, -112, FLOOR, 124, 14, Direction.EAST, -96, 124),
            plot("boot_hill", Kind.SHRINE, -152, FLOOR + 32, -22, 7, Direction.SOUTH, -152, -12),
            plot("short_fuse", Kind.BRANCH, -122, FLOOR + 6, -112, 10, Direction.SOUTH, -121, -100),
            plot("heist", Kind.BRANCH, -96, YARD, 10, 6, Direction.NORTH, -90, 16),
            plot("camp", Kind.EASTER_EGG, -72, FLOOR, 40, 8, Direction.EAST, -62, 42),
            plot("squeeze_door", Kind.BRANCH, 52, YARD, -198, 9, Direction.SOUTH, 46, -192),
            plot("tall_spot", Kind.BRANCH, -62, YARD, -72, 24, Direction.SOUTH, -62, -46));

    /** Where a visit can start. */
    static final Map<String, Site.Arrival> VISITS = Map.of(
            "in", new Site.Arrival("in", new Vec3(0.5, FLOOR + 1, 172.5), 180),
            "station", new Site.Arrival("station", new Vec3(0.5, YARD + 1, 30.5), 180),
            "eye", new Site.Arrival("eye", new Vec3(-84.5, FLOOR + 1, 10.5), 100),
            "hall", new Site.Arrival("hall", new Vec3(18.5, YARD + 1, -96.5), 180),
            "ranch", new Site.Arrival("ranch", new Vec3(80.5, FLOOR + 1, 62.5), -90),
            "gallery", new Site.Arrival("gallery", new Vec3(8.5, FLOOR + 1, 88.5), -90),
            "windows", new Site.Arrival("windows", new Vec3(92.5, FLOOR + 1, 168.5), -90));

    public static Plot plot(String id) {
        return PLOTS.stream().filter(p -> p.id().equals(id)).findFirst().orElseThrow(() -> new IllegalArgumentException("No plot " + id));
    }

    public static Site build() {
        Site site = new Site(ID, ORIGIN, 0xF407713L);
        site.biome = Biomes.BADLANDS;
        Sculpt s = site.sculpt;
        Land land = shape();
        land.build(s, Mesa.SKIN);
        riverbed(s, land);
        Rocks.build(s);
        Town.build(site, s, land);
        Ranch.build(site, s);
        Gallery.build(site, s);
        Places.build(site, s, land);
        Canyon.build(site, s);
        Hideaways.build(site, s, land);
        Wools.build(site, s, land);
        Errands.build(site, s, land);
        FrontierRun.build(site, s);
        Drifters.build(site, land);
        Posts.build(s, land);
        // Out on opposite sides of the badlands, so that both have to be gone looking for.
        ShrineNooks.wheel(site, s, 104, 65, -78, Direction.WEST);
        GroveNooks.lode(site, s, -125, 65, 55, Direction.EAST);
        plants(s, land);
        settle(s);
        fence(s, land);
        VISITS.values().forEach(a -> site.arrivals.put(a.id(), a));
        s.chat(-5, FLOOR + 1, 166, "killclaude.sign.frontier.request");
        site.pits.add(box(-600, -48, -600, 600, FLOOR - 12, 600));
        cameras(site);
        return site;
    }

    /** Sand with nothing under it would slide away the first time something beside it changes: its lowest block is rock. */
    private static void settle(Sculpt s) {
        int[] b = s.v.bounds();
        for (int x = b[0]; x <= b[3]; x++) for (int z = b[2]; z <= b[5]; z++) for (int y = b[1]; y <= b[4]; y++) {
            BlockState there = s.v.at(x, y, z);
            if (there.getBlock() instanceof FallingBlock && FallingBlock.isFree(s.v.at(x, y - 1, z))) s.set(x, y, z, Blocks.TERRACOTTA);
        }
    }

    /** Nobody rides off into the glare: a wall nobody sees, well out in the white. Until the horse turns round by itself. */
    private static void fence(Sculpt s, Land land) {
        int far = EDGE + 18;
        for (int a = -far; a <= far; a++) for (int[] at : new int[][] {{a, -far}, {a, far}, {-far, a}, {far, a}}) {
            int top = land.top(at[0], at[1]);
            if (top == Land.NONE || top > FLOOR + 20) continue;
            for (int y = top + 1; y <= top + 14; y++) if (s.v.isAir(at[0], y, at[1])) s.set(at[0], y, at[1], Blocks.BARRIER);
        }
    }

    // ---- Land ------------------------------------------------------------------------------------

    /** The foot of the Rim at this x: it comes forward in buttresses and steps back in alcoves. */
    static double rimFront(double x) {
        return -122 + (Noise.fbm(0xF11, x / 85.0, 3.3, 2) - 0.5) * 34 + 10 * Math.pow(Math.abs(Math.sin(x / 33.0 + 1.3)), 1.6);
    }

    static Land shape() {
        Land land = new Land(HALF, UNDER, 0xF407);
        land.terrace(FLOOR, 9, 0, new Land.Lobe(-300, 0, 300, 0, 400));
        land.swells(58, 2.4, 0.56);
        // The Rim: talus at its foot, then sheer walls with a bench between them, pale domes on top. Towers, because each bench is as wide as it likes.
        land.reshape((x, z, h) -> {
            double d = rimFront(x) + (Noise.fbm(0xF12, x / 17.0, z / 17.0, 2) - 0.5) * 7 - z;
            if (d < -14) return h;
            if (d < 0) return Math.max(h, FLOOR + (d + 14) * 0.6);
            double first = FLOOR + 50 + Noise.at(0xF13, x / 37.0, 0, 5) * 18, bench1 = 3 + Noise.at(0xF14, x / 29.0, 0, z / 60.0) * 13;
            double second = first + 22 + Noise.at(0xF15, x / 43.0, 0, 9) * 14, bench2 = 5 + Noise.at(0xF16, x / 31.0, 0, z / 70.0) * 16;
            double top = FLOOR + 94 + Noise.fbm(0xF17, x / 34.0, z / 34.0, 2) * 9;
            if (d < 2.5) return FLOOR + 8.4 + (first - FLOOR - 8.4) * d / 2.5;
            if (d < 2.5 + bench1) return first;
            if (d < 5 + bench1) return first + (second - first) * (d - 2.5 - bench1) / 2.5;
            if (d < 5 + bench1 + bench2) return second;
            return Math.min(top, second + (d - 5 - bench1 - bench2) * 5);
        });
        // Two that stand free of it.
        land.terrace(FLOOR + 78, 16, 3, Land.Lobe.of(-172, -84, 13));
        land.terrace(FLOOR + 60, 16, 3, Land.Lobe.of(146, -108, 11));
        // The Long Hall, and the Squeeze at the end of it.
        land.reshape((x, z, h) -> {
            double out = 1e9;
            for (int i = 0; i + 1 < HALL.length; i++) {
                double[] a = HALL[i], b = HALL[i + 1];
                double t = along(a, b, x, z), d = Math.hypot(x - a[0] - (b[0] - a[0]) * t, z - a[1] - (b[1] - a[1]) * t);
                double wall = a[2] + (b[2] - a[2]) * t;
                // A wide hall has walls that wander. A slot doesn't.
                if (wall > 4) wall += (Noise.fbm(0xF18, x / 15.0, z / 15.0, 2) - 0.5) * 9;
                out = Math.min(out, d - wall);
            }
            double[] end = HALL[HALL.length - 1];
            out = Math.min(out, Math.hypot(x - end[0], z - end[1]) - 10);
            return out > 12 ? h : Math.min(h, YARD + Math.max(0, out) * 16);
        });
        // Boot Hill: a fin thick enough to ride up, and the graveyard on its top.
        land.reshape((x, z, h) -> {
            double best = 1e9, top = 0;
            for (int i = 0; i + 1 < BOOT_HILL.length; i++) {
                double[] a = BOOT_HILL[i], b = BOOT_HILL[i + 1];
                double t = along(a, b, x, z), d = Math.hypot(x - a[0] - (b[0] - a[0]) * t, z - a[1] - (b[1] - a[1]) * t);
                if (d >= best) continue;
                best = d;
                top = a[2] + (b[2] - a[2]) * t;
            }
            double wide = 4.5 + (top - FLOOR) / 32.0 * 4.5 + (Noise.at(0xF19, x / 8.0, 0, z / 8.0) - 0.5) * 2;
            return best > wide + 3 ? h : Math.max(h, top - Math.max(0, best - wide) * 12);
        });
        // The riverbed: shallow, so that a horse crosses it anywhere.
        land.reshape((x, z, h) -> {
            double d = toRiver(x, z) + (Noise.fbm(0xF1A, x / 22.0, z / 22.0, 2) - 0.5) * 8;
            return d > 9 || h > FLOOR + 3 ? h : Math.min(h, FLOOR - 2 + Math.max(0, d - 3.5) * 0.5);
        });
        land.roads();
        double street = 4.6, track = 2.6;
        land.road(street, 4, new double[][] {{0, 166, FLOOR}, {0, 46, FLOOR}, {0, 35, YARD}});
        // The railway's bank, from the yard out under the Eye and round to the tunnel in the Rim.
        land.road(3.4, 4, RAILWAY);
        land.road(track, 4, new double[][] {{4, 64, FLOOR}, {40, 62, FLOOR}, {80, 62, FLOOR}});
        land.road(track, 4, new double[][] {{-4, 145, FLOOR}, {-50, 140, FLOOR}, {-97, 126, FLOOR}});
        land.road(track, 4, new double[][] {{-4, 71, FLOOR}, {-20, 69, FLOOR}, {-40, 56, FLOOR}, {-62, 42, FLOOR}});
        land.road(track, 4, new double[][] {{-62, 42, FLOOR}, {-80, 26, FLOOR}, {-90, 17, YARD}});
        land.road(track, 4, new double[][] {{-90, 17, YARD}, {-128, 32, FLOOR}, {-146, 50, FLOOR}, {-150, 52, FLOOR}});
        land.road(2.2, 2, BOOT_HILL);
        land.road(track, 4, new double[][] {{-34, 4, YARD}, {-60, -30, YARD}, {-62, -46, YARD}});
        land.road(track, 5, new double[][] {{-62, -46, YARD}, {-100, -74, FLOOR + 2}, {-121, -100, FLOOR + 6}});
        land.road(3.2, 5, new double[][] {{12, -32, YARD}, {12, -70, YARD}, {19, -100, YARD}, {22, -150, YARD}, {30, -172, YARD}});
        land.road(1.6, 1, new double[][] {{30, -172, YARD}, {33, -177, YARD}, {44, -190, YARD}, {50, -196, YARD}});
        for (Plot p : PLOTS) land.plot(p.x(), p.z(), p.radius(), p.y(), p.radius() < 9 ? 3 : 5);
        return land.settle();
    }

    static double toRiver(double x, double z) {
        double best = 1e9;
        for (int i = 0; i + 1 < RIVER.length; i++) {
            double[] a = RIVER[i], b = RIVER[i + 1];
            double t = along(a, b, x, z);
            best = Math.min(best, Math.hypot(x - a[0] - (b[0] - a[0]) * t, z - a[1] - (b[1] - a[1]) * t));
        }
        return best;
    }

    private static double along(double[] a, double[] b, double x, double z) {
        double dx = b[0] - a[0], dz = b[1] - a[1];
        return Math.max(0, Math.min(1, ((x - a[0]) * dx + (z - a[1]) * dz) / (dx * dx + dz * dz)));
    }

    /** Dry: cracked clay and round stones where the water will run. */
    private static void riverbed(Sculpt s, Land land) {
        for (int x = -HALF; x <= HALF; x++) for (int z = -HALF; z <= HALF; z++) {
            int y = land.top(x, z);
            if (y == Land.NONE || y > FLOOR - 1 || toRiver(x, z) > 12 || land.kept(x, z) > 0) continue;
            double roll = s.roll(x, y, z, 7);
            s.set(x, y, z, roll < 0.12 ? Blocks.COBBLESTONE : roll < 0.5 ? Blocks.WHITE_TERRACOTTA : Blocks.LIGHT_GRAY_TERRACOTTA);
        }
    }

    private static void plants(Sculpt s, Land land) {
        for (int x = -EDGE; x <= EDGE; x++) for (int z = -EDGE; z <= EDGE; z++) {
            int y = land.top(x, z);
            if (y == Land.NONE || y > FLOOR + 3 || land.kept(x, z) > 0 || !s.v.isAir(x, y + 1, z) || land.relief(x, z, 1) > 1 || Ranch.near(x, z) || Town.near(x, z) || Canyon.near(x, z) || Hideaways.near(x, z) || Errands.near(x, z)) continue;
            BlockState on = s.v.at(x, y, z);
            if (!on.is(Blocks.RED_SAND) && !on.is(Blocks.COARSE_DIRT)) continue;
            double roll = s.roll(x, y, z, 41), spiny = Noise.step(0.58, 0.78, Noise.at(0xF21, x / 23.0, 0, z / 23.0)), dry = Noise.step(0.5, 0.72, Noise.at(0xF22, x / 17.0, 0, z / 17.0));
            if (roll < 0.0006 + 0.012 * spiny) {
                if (free(s, x, y + 1, z)) for (int h = 1; h <= 2 + (int) (s.roll(x, y, z, 42) * 2); h++) s.set(x, y + h, z, Blocks.CACTUS);
            } else if (roll > 0.998 - 0.05 * dry) s.set(x, y + 1, z, Blocks.DEAD_BUSH);
        }
    }

    /** A cactus breaks beside anything solid. */
    private static boolean free(Sculpt s, int x, int y, int z) {
        for (int h = 0; h < 3; h++) for (Direction way : Direction.Plane.HORIZONTAL) if (!s.v.isAir(x + way.getStepX(), y + h, z + way.getStepZ())) return false;
        return true;
    }

    private static void cameras(Site site) {
        site.camera("map_above", 0, 250, 40, 0, 60, 0);
        site.camera("map_corner", -260, 240, 300, 0, 70, -20);
        site.camera("arrive", 0.5, 67, 175, 0, 84, 0);
        site.camera("eye_from_stop", 0.5, 67, 172, -112, 96, -5);
        site.camera("street", 0.5, 67, 150, 0, 70, 60);
        site.camera("saloon_door", 4, 67, 94, -8, 67, 87);
        site.camera("derby_prize", 80, 69, 70, 70, 66, 52);
        site.camera("few_shot_prize", 19, 68, 90, 13, 66, 80);
        site.camera("bell", -2, 69, 42, -6, 68, 20);
        site.camera("baggage", Town.carEast(3) + 4, 70, 14, Town.carEast(3) - 5, 70, 2);
        site.camera("store", -8.5, 67, 127.5, -16, 66, 120);
        site.camera("cantina", 8.5, 67, 126.5, 16, 66, 132);
        site.camera("cantina_front", -3, 67, 122, 7, 69, 130);
        site.camera("wanted", -3, 67, 60.5, -14, 66, 60);
        site.camera("sheriff", 3, 68, 66, -7, 68, 60);
        site.camera("bank", 3, 68, 114, -8, 72, 105);
        site.camera("church", -3, 68, 112, 8, 72, 105);
        site.camera("stage_line", -3, 68, 140, 8, 71, 150);
        site.camera("street_south", 0.5, 70, 44, 0, 68, 150);
        site.camera("corral_shrine", -92, 82, 144, -112, 66, 124);
        site.camera("boot_hill_top", -152, 99, -12, -152, 97, -26);
        site.camera("station", 0, 74, 46, 0, 76, -20);
        site.camera("sun_through_eye", 20, 70, 6, -112, 86, -5);
        site.camera("under_eye", -80, 68, -22, -112, 100, -5);
        site.camera("camp", -56, 68, 46, -80, 72, 34);
        site.camera("rim", 40, 70, -40, -20, 140, -150);
        site.camera("hall_mouth", 14, 69, -84, 24, 90, -160);
        site.camera("squeeze", 31, 68, -174, 44, 80, -190);
        site.camera("boot_hill", -128, 70, 60, -152, 92, -16);
        site.camera("from_boot_hill", -152, 99, -20, 0, 70, 20);
        site.camera("ranch", 76, 80, 110, 138, 64, 62);
        site.camera("ranch_gate", 74, 67, 62, 138, 68, 62);
        site.camera("windows", 88, 68, 168, 190, 74, 168);
        site.camera("hat", 100, 67, 118, 111, 76, 129);
        site.camera("spires", 150, 68, -30, 180, 96, -58);
        site.camera("gallery", 4, 67, 96, 42, 70, 88);
        site.camera("train", -40, 72, 16, -100, 68, 0);
        site.camera("town_from_west", -70, 90, 130, 10, 66, 90);
        site.camera("train_wheels", -66, 69, 9, -74, 68, 0);
        site.camera("train_nose", -36, 69, 7, -46, 69, 0);
        site.camera("cacti", -17, 68, 179, -18, 65, 170);
        site.camera("grok_cacti", 18, 68, 179, 18, 65, 170);
    }
}
