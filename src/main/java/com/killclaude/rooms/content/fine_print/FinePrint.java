package com.killclaude.rooms.content.fine_print;

import static com.killclaude.rooms.level.Site.box;

import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Plot.Kind;
import com.killclaude.rooms.level.Plot.Reach;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.CopyPressSpot;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;

/**
 * The land of The Fine Print, one of the worlds of layer 3 (docs/layers/fine_print/README.md §2): a pop-up book the size of a valley,
 * open on a desk. This class holds where everything is and how the ground goes; the other classes of the package build on it.
 *
 * <p>x is east, z is south, the castle's court is at (0, 0). You arrive in the south and look north, up the fold between the two pages.
 */
public final class FinePrint {
    private FinePrint() {}

    public static final String ID = "fine_print";
    public static final BlockPos ORIGIN = new BlockPos(0, 48, 4096);

    /** Heights of the ground blocks: the desk, the book's cloth cover, the Hollow's two floors, the fold and the two heights of loose sheets. */
    static final int DESK = 26, COVER = 33, HOLLOW = 40, STEP = 52, FOLD = 62, SHEETS = 76, HIGH = 84;
    /** The edges of the pages. */
    static final int WEST = -140, EAST = 140, NORTH = -112, SOUTH = 126;
    private static final int HALF = 150;

    private static Plot plot(String id, Kind kind, int x, int y, int z, int r, Direction faces, int ax, int az) {
        return new Plot(id, kind, x, y, z, r, faces, new BlockPos(ax, y + 1, az), Reach.PLAIN);
    }

    public static final List<Plot> PLOTS = List.of(
            plot("entry", Kind.ENTRY, 0, 64, 118, 6, Direction.NORTH, 0, 111),
            plot("combat_shrine", Kind.SHRINE, 38, 67, 98, 11, Direction.WEST, 26, 98),
            plot("food", Kind.SHOP, -30, 66, 98, 6, Direction.EAST, -23, 98),
            plot("arena", Kind.ARENA, 0, FOLD, 0, 34, Direction.SOUTH, 0, 36),
            plot("shop", Kind.SHOP, -42, 68, 58, 8, Direction.EAST, -33, 58),
            plot("footnote", Kind.SHOP, 24, 66, 72, 6, Direction.WEST, 17, 72),
            plot("wide_spot", Kind.BRANCH, 94, 66, 4, 30, Direction.WEST, 63, 4),
            plot("tall_spot", Kind.BRANCH, -98, 66, -30, 24, Direction.EAST, -73, -30),
            plot("door_west", Kind.BRANCH, -98, HOLLOW, 54, 10, Direction.EAST, -87, 54),
            plot("door_east", Kind.BRANCH, 104, 66, 72, 10, Direction.WEST, 93, 72),
            plot("door_north", Kind.BRANCH, 20, SHEETS, -100, 10, Direction.EAST, 31, -100),
            plot("door_high", Kind.BRANCH, 98, HIGH, -84, 10, Direction.WEST, 87, -84),
            plot("mountain_shrine", Kind.SHRINE, 48, 68, 42, 5, Direction.WEST, 42, 42),
            plot("reroll_shrine", Kind.SHRINE, -22, 65, 46, 5, Direction.SOUTH, -22, 52),
            plot("big_chest", Kind.CHEST, 18, 65, 48, 4, Direction.WEST, 13, 48));

    public static Plot plot(String id) {
        return PLOTS.stream().filter(p -> p.id().equals(id)).findFirst().orElseThrow(() -> new IllegalArgumentException("No plot " + id));
    }

    public static Site build() {
        Site site = new Site(ID, ORIGIN, 0xF14E9412A7L);
        site.biome = Biomes.BIRCH_FOREST;
        Sculpt s = site.sculpt;
        Land land = shape();
        Book.build(site, s, land);
        site.roads.addAll(land.allRoads());
        Castle.build(site, s);
        PaperDoors.build(site, s);
        Margins.build(site, s, land);
        PaperFinds.build(site, s, land);
        Woods.build(site, s, land);
        DogEars.build(site, s, plot("footnote"), land::top);
        // Beside the way up the fold, where the first thing you do is read.
        CopyPressSpot.build(site, s, 9, land.top(9, 86) + 1, 86, Direction.WEST, new CopyPressSpot.Look(PaperBlocks.CARD_PALE.get().defaultBlockState(),
                PaperBlocks.BAND.get().defaultBlockState(), PaperBlocks.CARD.get().defaultBlockState(), Blocks.BIRCH_FENCE, PaperBlocks.SHADE.get()));
        QuestPlaces.build(site, s, land);

        Plot entry = plot("entry");
        site.arrival("in", 0.5, entry.y() + 1, entry.z() + 0.5, 180);
        // Where a run from the playground can start (FinePrintWorldStation).
        site.arrival("court", 0.5, FOLD + 1, 30.5, 180).arrival("hollow", -86.5, HOLLOW + 1, 40.5, 0).arrival("sheets", 84.5, HIGH + 1, -84.5, 90);
        // Whoever goes over the edge falls past the cover and is put back.
        site.pits.add(box(-400, -80, -400, 400, COVER + 4, 400));
        cameras(site);
        return site;
    }

    // ---- The ground ----------------------------------------------------------------------------------

    /** How high a page is this far from the fold: it swells up from there and sinks to its edge. */
    static double page(double x) {
        double far = Math.abs(x);
        if (far < 3) return FOLD;
        return far <= 60 ? FOLD + 7 * Math.sin((far - 3) / 57 * Math.PI / 2) : FOLD + 7 - 5 * Math.pow((far - 60) / 80, 1.4);
    }

    /** A sheet of paper that lies on the page: its middle, half its size, how far it is turned, and its top. */
    private record Sheet(double x, double z, double hx, double hz, double turned, int top) {
        boolean has(double px, double pz) {
            double c = Math.cos(turned), s = Math.sin(turned), dx = px - x, dz = pz - z;
            return Math.abs(dx * c + dz * s) <= hx && Math.abs(-dx * s + dz * c) <= hz;
        }
    }

    /** The stacks in the north. No two sheets lie quite straight on each other, and what sticks out is a ledge. */
    private static final List<Sheet> STACKS = List.of(
            new Sheet(-104, -92, 41, 23, 0.03, 71), new Sheet(-103, -91, 39, 22, -0.035, 74), new Sheet(-104, -91, 38, 22, 0.015, SHEETS),
            new Sheet(-121, -99, 21, 15, -0.05, 79), new Sheet(-120, -99, 20, 15, 0.04, 82), new Sheet(-121, -99, 20, 14, -0.01, HIGH),
            new Sheet(28, -100, 38, 13, -0.03, 70), new Sheet(29, -101, 37, 13, 0.025, 73), new Sheet(29, -101, 36, 12, 0, SHEETS),
            new Sheet(104, -88, 38, 26, 0.03, 70), new Sheet(103, -87, 37, 25, -0.03, 73), new Sheet(104, -88, 37, 25, 0.02, SHEETS),
            new Sheet(105, -87, 36, 24, -0.04, 79), new Sheet(103, -88, 35, 24, 0.03, 82), new Sheet(104, -87, 35, 23, -0.01, HIGH));

    static Land shape() {
        Land land = new Land(HALF, 20, 0xF14E);
        land.terrace(FOLD, 60, 0, new Land.Lobe(0, 0, 0, 0, 230));
        land.reshape((x, z, h) -> x < WEST || x > EAST || z < NORTH || z > SOUTH ? -99 : page(x));
        land.reshape((x, z, h) -> {
            for (Sheet sheet : STACKS) if (sheet.has(x, z)) h = Math.max(h, sheet.top);
            return h;
        });
        // Flat ground for the castle, north of its court.
        land.reshape((x, z, h) -> z < -20 && z > -56 ? Noise.lerp(Noise.step(52, 42, Math.abs(x)) * Noise.step(-56, -50, z), h, FOLD) : h);
        // The Hollow: cut down through the page in two steps, with a knife and a ruler.
        land.reshape((x, z, h) -> inside(x, z, -117, 28, -73, 82) ? HOLLOW : inside(x, z, -124, 20, -66, 92) ? STEP : h);

        land.roads();
        double broad = 3.2, path = 2.5;
        // Up the fold, from the bookmark to the court, and on from behind the castle.
        land.road(broad, 3, new double[][] {{0, 112, 64}, {0, 98, FOLD}, {0, 66, FOLD}, {0, 34, FOLD}});
        land.road(path, 3, new double[][] {{0, -48, FOLD}, {0, -60, FOLD}, {0, -84, FOLD}});
        // To the places in the south.
        land.road(path, 4, new double[][] {{0, 98, FOLD}, {-12, 98, 64}, {-23, 98, 66}});
        land.road(path, 4, new double[][] {{0, 98, FOLD}, {13, 98, 64.5}, {26, 98, 67}});
        land.road(path, 4, new double[][] {{0, 76, FOLD}, {9, 73, 64}, {17, 72, 66}});
        land.road(path, 4, new double[][] {{0, 66, FOLD}, {-14, 61, 65}, {-33, 58, 68}});
        land.road(path, 4, new double[][] {{-14, 61, 65}, {-22, 52, 65}});
        land.road(path, 4, new double[][] {{0, 58, FOLD}, {13, 50, 65}});
        // East: past the mountain shrine to the dragon, and out to the door.
        land.road(path, 4, new double[][] {{17, 72, 66}, {30, 58, 67}, {42, 43, 68}, {54, 22, 68}, {62, 4, 66}});
        land.road(path, 4, new double[][] {{42, 43, 68}, {64, 58, 68}, {92, 72, 66}});
        land.road(path, 5, new double[][] {{34, 2, FOLD}, {48, 3, 65}, {62, 4, 66}});
        // West: over the ink to the lantern's house, up to the inkwell, and down into the Hollow.
        land.road(path, 5, new double[][] {{-34, 0, FOLD}, {-47, -2, 66}, {-60, -10, 68}, {-73, -30, 66}});
        land.road(path, 4, new double[][] {{-73, -30, 66}, {-70, -50, 68}, {-92, -60, 71}, {-108, -72, SHEETS}, {-122, -78, SHEETS}});
        land.road(path, 4, new double[][] {{-33, 58, 68}, {-52, 66, 69}, {-62, 88, 66}, {-90, 87, 58}, {-120, 87, STEP}});
        land.road(path, 2, new double[][] {{-120, 87, STEP}, {-120, 24, STEP}});
        land.road(path, 2, new double[][] {{-113, 80, STEP}, {-113, 38, HOLLOW}, {-104, 36, HOLLOW}});
        land.road(path, 3, new double[][] {{-104, 36, HOLLOW}, {-84, 38, HOLLOW}, {-86, 54, HOLLOW}});
        // North-east: up the sheets.
        land.road(path, 4, new double[][] {{48, 3, 65}, {53, -30, 68}, {54, -66, 68}, {53, -82, 72}, {48, -96, SHEETS}, {31, -100, SHEETS}});
        land.road(path, 4, new double[][] {{48, -96, SHEETS}, {66, -98, 78}, {80, -92, HIGH}, {87, -84, HIGH}});
        land.road(path, 4, new double[][] {{0, -84, FOLD}, {20, -78, 64}, {38, -72, 66}, {54, -66, 68}});

        for (Plot p : PLOTS) land.plot(p.x(), p.z(), p.radius(), p.y(), p.radius() < 7 ? 3 : 5);
        return land.settle();
    }

    private static boolean inside(int x, int z, int x0, int z0, int x1, int z1) {
        return x >= x0 && x <= x1 && z >= z0 && z <= z1;
    }

    static boolean onBook(int x, int z) {
        return inside(x, z, WEST, NORTH, EAST, SOUTH);
    }

    /** How far this is from the nearest place something stands on, 0 on it. */
    static double toPlot(int x, int z) {
        double near = 999;
        for (Plot p : PLOTS) near = Math.min(near, Math.max(0, Math.hypot(x - p.x(), z - p.z()) - p.radius()));
        return near;
    }

    // ---- Pictures ------------------------------------------------------------------------------------

    private static void cameras(Site site) {
        site.camera("arrive", 0.5, 67, 119, 0.5, 72, 0).camera("hero", -8, 92, 128, 0, 74, -20).camera("map_above", 0, 205, 120, 0, 60, 0)
                .camera("far", 190, 150, 200, 0, 60, 0).camera("court", 18, 74, 34, -4, 70, -30).camera("behind", 30, 80, -92, 0, 74, -30)
                .camera("west", -30, 86, 34, -98, 74, -30).camera("hollow", -62, 78, 100, -100, 44, 50).camera("hollow_in", -80, 46, 76, -98, 45, 50)
                .camera("dragon", 42, 82, 40, 94, 72, 4).camera("dragon_door", 54, 69, 8, 74, 70, 4).camera("lantern", -62, 72, -14, -98, 82, -30)
                .camera("stacks", 40, 92, -50, 98, 86, -88).camera("inkwell", -84, 96, -60, -118, 88, -96).camera("south", 60, 88, 128, -20, 64, 60)
                .camera("curl", 92, 78, 116, 138, 76, 70).camera("desk", -120, 120, 150, -170, 90, -110);
    }
}
