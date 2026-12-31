package com.killclaude.rooms.content.hub;

import com.killclaude.KcIds;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Plot.Kind;
import com.killclaude.rooms.level.Plot.Reach;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Land.Lobe;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.style.Wilds;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The hub's land (docs/HUB.md): Claude's own survival world. An island in an open sea: a bay in the south where you arrive, a
 * yard under an old oak, a river, fields, woods and a mountain that falls into the water in the north. This is the land only;
 * what gets built on it goes on the {@link #PLOTS}. The sea round it is made by the dimension, out to the horizon.
 *
 * <p>x is east, z is south. You arrive in the south and look north, over the yard, to the gate below the mountain.
 *
 * <p>One plan, built twice: {@code before} Claude is saved it has a crack or two (see {@link Cracks}), and after it those are mended.
 */
public final class Homestead {
    private Homestead() {}

    /** Ground block of each level, from the bottom. SEA is the highest water block. */
    public static final int SEA = 112, LANDING = 114, YARD = 120, MEADOW = 123, UPLAND = 134, GATE = 138, HILL = 158, LEDGE = 176;
    /** The floor of the open sea. The dimension's own sea floor (dimension/homestead.json) lies at the same height, so nobody sees where one ends. On a section's edge, so that what is below it need not be written. */
    private static final int DEEP = SEA - 16;
    static final int FOOT = DEEP;
    private static final int HALF = 208;

    public static final BlockPos ORIGIN = BlockPos.ZERO;

    /** From here on the current turns you back, and this many blocks further nobody gets, whatever they move with. */
    public static final double CURRENT = 14;

    /** How far out past the last free water a place is, in blocks. Zero and less is where you may go as you like. */
    public static double out(double x, double z) {
        return Math.hypot(Math.max(Math.abs(x) - 130, 0), Math.max(Math.abs(z) - 130, 0)) - 48;
    }

    /** The way back from there, as long as one block. */
    public static Vec3 back(double x, double z) {
        return new Vec3(-Math.signum(x) * Math.max(Math.abs(x) - 130, 0), 0, -Math.signum(z) * Math.max(Math.abs(z) - 130, 0)).normalize();
    }

    // ---- What goes where -----------------------------------------------------------------------

    private static Plot plot(String id, Kind kind, int x, int y, int z, int r, Direction faces) {
        return new Plot(id, kind, x, y, z, r, faces, new BlockPos(x, y + 1, z).relative(faces, r), Reach.PLAIN);
    }

    /** Every reserved place. The list in docs/HUB.md §4 says what each is for. */
    public static final List<Plot> PLOTS = List.of(
            plot("landing", Kind.ENTRY, 0, LANDING, 84, 10, Direction.NORTH),
            plot("post_office", Kind.LANDMARK, 15, LANDING, 72, 9, Direction.SOUTH),
            plot("vend", Kind.EASTER_EGG, -33, LANDING, 80, 4, Direction.NORTH),
            plot("gate", Kind.LANDMARK, 0, GATE, -98, 16, Direction.SOUTH),
            plot("claude_house", Kind.LANDMARK, -66, YARD + 1, -2, 16, Direction.EAST),
            plot("campfire", Kind.LANDMARK, -14, YARD - 1, 44, 6, Direction.EAST),
            plot("world_workshop", Kind.LANDMARK, 16, YARD, 31, 12, Direction.WEST),
            plot("class_hall", Kind.LANDMARK, 49, YARD, 12, 18, Direction.WEST),
            plot("range", Kind.LANDMARK, 90, MEADOW - 1, -18, 18, Direction.WEST),
            plot("stones", Kind.LANDMARK, 44, YARD - 3, -27, 11, Direction.SOUTH),
            plot("square", Kind.LANDMARK, 43, YARD, 32, 9, Direction.WEST),
            plot("museum", Kind.LANDMARK, 56, YARD, 54, 14, Direction.NORTH),
            plot("ranch", Kind.LANDMARK, 103, MEADOW, 36, 24, Direction.WEST),
            plot("workshop", Kind.LANDMARK, -101, YARD + 2, -13, 10, Direction.SOUTH),
            plot("lighthouse", Kind.LANDMARK, 101, SEA + 7, 121, 10, Direction.NORTH),
            plot("red_bridge_north", Kind.EASTER_EGG, 84, YARD, 74, 4, Direction.SOUTH),
            plot("red_bridge_south", Kind.EASTER_EGG, 93, SEA + 6, 105, 4, Direction.NORTH),
            plot("beacon", Kind.LANDMARK, 70, HILL, -66, 9, Direction.EAST),
            plot("claude_2", Kind.EASTER_EGG, -62, LANDING + 2, 60, 5, Direction.SOUTH),
            plot("opus_3", Kind.EASTER_EGG, -76, LANDING + 1, 83, 6, Direction.NORTH),
            plot("sonnet_35", Kind.EASTER_EGG, -98, LANDING + 2, 77, 9, Direction.NORTH),
            plot("opus_35", Kind.EASTER_EGG, -91, LANDING + 3, 49, 5, Direction.SOUTH),
            plot("sonnet_37", Kind.EASTER_EGG, -124, LANDING + 3, 63, 9, Direction.EAST),
            plot("haiku", Kind.EASTER_EGG, -104, LANDING + 4, 32, 4, Direction.WEST),
            plot("opus_4", Kind.EASTER_EGG, -130, LANDING + 4, 37, 8, Direction.EAST),
            plot("tube_yard", Kind.TRAVEL, 16, YARD, -17, 3, Direction.SOUTH),
            plot("tube_gate", Kind.TRAVEL, 21, GATE - 2, -80, 3, Direction.WEST),
            plot("tube_ranch", Kind.TRAVEL, 77, MEADOW - 1, 7, 3, Direction.WEST),
            // On the outside of the lane's bend, where the lane from the river points straight at it.
            plot("tube_old_town", Kind.TRAVEL, -117, LANDING + 3, 47, 3, Direction.EAST),
            plot("tube_lighthouse", Kind.TRAVEL, 110, SEA + 5, 105, 3, Direction.WEST),
            plot("ledge", Kind.TRAVEL, -74, LEDGE, -91, 7, Direction.SOUTH),
            plot("mine_yard", Kind.EASTER_EGG, 34, GATE, -103, 6, Direction.WEST),
            plot("fishing_spot", Kind.EASTER_EGG, -62, UPLAND, -70, 3, Direction.EAST),
            plot("spare_yard", Kind.LANDMARK, -20, YARD, -25, 13, Direction.EAST),
            // Claude's building site. The plan leaves it bare: what stands there he puts down himself.
            plot("claude_site", Kind.LANDMARK, -13, YARD, -11, 4, Direction.EAST),
            plot("spare_east", Kind.LANDMARK, 116, MEADOW + 2, -44, 12, Direction.SOUTH));

    /** Plots with something on them. Add yours here when you build it: the level check then stops holding it free. */
    private static final java.util.Set<String> BUILT = java.util.Set.of("landing", "gate", "class_hall", "range", "workshop", "museum", "lighthouse", "spare_yard", "claude_house", "post_office", "campfire", "world_workshop", "beacon",
            "tube_yard", "tube_gate", "tube_ranch", "tube_old_town", "tube_lighthouse", "ledge", "stones", "square",
            "claude_2", "opus_3", "sonnet_35", "opus_35", "sonnet_37", "haiku", "opus_4", "vend", "red_bridge_north", "red_bridge_south", "fishing_spot", "ranch", "claude_site", "spare_east");

    public static Plot plot(String id) {
        return PLOTS.stream().filter(p -> p.id().equals(id)).findFirst().orElseThrow(() -> new IllegalArgumentException("No plot " + id));
    }

    /**
     * The way of each mail tube, middle of the pipe, from station to station. Nothing else may come within three blocks of
     * them: trees keep away, and {@code levelViews} marks nothing, so look here before you build something high.
     */
    public static final List<List<Vec3>> TUBES = List.of(
            List.of(new Vec3(15, 138, 72), new Vec3(16, 136, 52), new Vec3(16, 138, 16), new Vec3(16, 130, -17)),
            List.of(new Vec3(16, 130, -17), new Vec3(20, 146, -40), new Vec3(21, 148, -80)),
            List.of(new Vec3(16, 130, -17), new Vec3(44, 142, -8), new Vec3(77, 132, 7)),
            List.of(new Vec3(15, 138, 72), new Vec3(-10, 134, 68), new Vec3(-50, 134, 50), new Vec3(-86, 133, 41), new Vec3(-117, 127, 47)),
            List.of(new Vec3(15, 138, 72), new Vec3(60, 134, 92), new Vec3(110, 128, 105)),
            List.of(new Vec3(21, 148, -80), new Vec3(-10, 164, -72), new Vec3(-50, 180, -78), new Vec3(-74, 186, -91)));

    public static Site build(boolean before) {
        Site site = new Site(before ? "homestead_before" : "homestead", ORIGIN, 0xC1A0DEL);
        site.dimension = before ? KcIds.HOMESTEAD_BEFORE : KcIds.HOMESTEAD;
        Sculpt s = site.sculpt;
        Land land = shape();
        land.build(s, Wilds.SKIN);
        rim(s);
        beaches(s, land);
        Underground.mine(site, s);
        HarbourLand.build(site, land);
        plots(s);
        lamps(s, land);
        Plot oak = new Plot("great_oak", Kind.LANDMARK, -20, YARD, 17, 7, Direction.EAST, BlockPos.ZERO, Reach.PLAIN);
        Wilds.greatOak(s, oak.x(), land.top(oak.x(), oak.z()) + 1, oak.z());
        fields(s, land);
        growth(s, land);
        snow(s, land);
        Wilds.undergrowth(s, land);
        Cracks.draw(s, land, before);
        HubLanding.build(site, before);
        HubGatehouse.build(site, before);
        HubGate.build(site, before);
        HubStorage.build(site, before);
        HubStones.build(site, before);
        HubRange.build(site, before);
        HubArena.build(site, before);
        HubClaudeHouse.build(site, before);
        HubStudy.build(site, before);
        HubCampfire.build(site, before);
        HubSquare.build(site, before);
        HubWorlds.build(site, before);
        HubBeacon.build(site, before);
        HubWorkshop.build(site, before);
        HubMuseum.build(site, before);
        HubLighthouse.build(site, land, before);
        HubKeepers.build(site, before);
        HubOldTown.build(site, land);
        HubRanch.build(site, before);
        HubRedBridge.build(site, land, before);
        HubOddments.build(site, before);
        HubTubes.build(site, land, before);
        HubLedge.build(site, land, before);
        HubLives.build(site, before);
        HubPeople.build(site);
        HubHost.build(site);
        walks(site, land);
        PLOTS.stream().filter(p -> !BUILT.contains(p.id())).forEach(site.plots::add);
        Plot in = plot("landing");
        site.arrival("in", in.x() + 0.5, in.y() + 1, in.z() + 0.5, 180);
        // Nobody has to be able to stand under water or past the current, so the checks need not look there.
        site.pits.add(Site.box(-400, -48, -400, 400, SEA - 1, 400));
        for (int side = -1; side <= 1; side += 2) {
            site.pits.add(Site.box(Math.min(side * 180, side * 400), SEA, -400, Math.max(side * 180, side * 400), 255, 400));
            site.pits.add(Site.box(-400, SEA, Math.min(side * 180, side * 400), 400, 255, Math.max(side * 180, side * 400)));
        }
        cameras(site);
        places(site);
        return site;
    }

    /** What the locator bar and the map name. The easter eggs, the mine and the empty plots are for people to find. */
    private static void places(Site site) {
        place(site, "gate", Items.ENDER_EYE);
        place(site, "landing", Items.OAK_BOAT);
        place(site, "post_office", Items.WRITABLE_BOOK);
        place(site, "claude_house", Items.RED_BED);
        place(site, "campfire", Items.CAMPFIRE);
        place(site, "world_workshop", Items.CRAFTING_TABLE);
        place(site, "class_hall", Items.CHEST);
        place(site, "range", Items.TARGET);
        place(site, "stones", Items.CHISELED_TUFF);
        place(site, "spare_east", Items.SHIELD);
        site.arrival("kits", HubKits.MIDDLE.x, HubKits.MIDDLE.y, HubKits.MIDDLE.z + 3, 180);
        site.place("kits", HubKits.MIDDLE.x, HubKits.MIDDLE.y, HubKits.MIDDLE.z, Items.IRON_SWORD);
        place(site, "museum", Items.SKELETON_SKULL);
        place(site, "ranch", Items.LEAD);
        place(site, "workshop", Items.LEVER);
        place(site, "lighthouse", Items.LANTERN);
        place(site, "beacon", Items.BEACON);
        place(site, "spare_yard", Items.BELL);
        // One for the whole lane, in the middle of it.
        site.place("old_town", -97.5, LANDING + 3, 57.5, Items.COBBLESTONE);
    }

    private static void place(Site site, String id, Item icon) {
        Plot plot = plot(id);
        site.place(id, Vec3.atBottomCenterOf(plot.feet()), icon, Vec3.atBottomCenterOf(plot.approach()));
    }

    /** @param points x, z and height of the ground, from one end to the other */
    public record Road(double wide, double shoulder, double[][] points) {}

    private static final double BROAD = 3.4, PATH = 2.3, TRAIL = 1.7;

    /** Every road, in the order they are laid: a later one lies over an earlier one. Claude walks along them too (world/hub/host). */
    public static final List<Road> ROADS = List.of(
            // From the arrival square through the gatehouse's passage, up through the yard to the gate.
            new Road(BROAD, 6, new double[][] {{0, 80, LANDING}, {0, 62, LANDING}, {1, 44, YARD - 1}, {0, 28, YARD}, {0, -16, YARD}, {0, -31, YARD + 2}, {0, -54, UPLAND}, {0, -70, UPLAND + 2}, {0, -84, GATE}}),
            // West along the shore through the old town, up to the workshop, and home round the fields.
            // It leaves the main road just north of the gatehouse.
            new Road(PATH, 5, new double[][] {{-1, 60, LANDING}, {-18, 60, LANDING}, {-30, 63, LANDING}, {-41, 69, LANDING + 1}, {-52, 74, LANDING + 1}, {-68, 71, LANDING + 1}, {-86, 63, LANDING + 2}, {-108, 50, LANDING + 3}, {-116, 32, LANDING + 4}, {-112, 12, YARD + 1}, {-101, 0, YARD + 2}}),
            new Road(PATH, 5, new double[][] {{-101, 0, YARD + 2}, {-88, 17, YARD + 1}, {-66, 19, YARD + 1}, {-50, 14, YARD + 1}, {-46, -1, YARD + 1}}),
            new Road(PATH, 5, new double[][] {{0, -4, YARD}, {-24, -3, YARD}, {-46, -1, YARD + 1}}),
            // East: classes, storage, the range and the ranch.
            new Road(PATH, 5, new double[][] {{0, 13, YARD}, {31, 12, YARD}}),
            new Road(PATH, 5, new double[][] {{0, -8, YARD}, {30, -8, YARD}, {60, -7, YARD}, {74, -10, MEADOW - 1}}),
            new Road(PATH, 5, new double[][] {{71, -8, MEADOW - 1}, {71, 20, MEADOW - 1}, {77, 36, MEADOW}}),
            // North of the tube station, which stood on its first blocks.
            new Road(TRAIL, 5, new double[][] {{73, -1, MEADOW - 1}, {90, 2, MEADOW}, {106, 5, MEADOW}, {118, -14, MEADOW + 1}, {116, -34, MEADOW + 2}}),
            // The town square: from the main road, south of the workshop, and on to the ranch.
            new Road(PATH, 5, new double[][] {{1, 45, YARD - 1}, {16, 46, YARD - 1}, {27, 41, YARD}, {33, 34, YARD}}),
            new Road(PATH, 5, new double[][] {{53, 32, YARD}, {62, 30, YARD}, {71, 27, MEADOW - 1}}),
            // Down into the hollow of the stones.
            new Road(TRAIL, 4, new double[][] {{44, -8, YARD}, {44, -18, YARD - 3}}),
            // South-east: under the museum's south stair, the strait and the light.
            new Road(PATH, 4, new double[][] {{56, 67, YARD}, {56, 73, YARD - 3}}),
            new Road(PATH, 5, new double[][] {{0, 60, LANDING}, {18, 59, LANDING + 1}, {32, 64, LANDING + 2}, {52, 73, YARD - 3}, {68, 75, YARD - 2}, {82, 75, YARD}, {85, 80, YARD}, {93, 104, SEA + 6}, {98, 110, SEA + 7}}),
            new Road(TRAIL, 4, new double[][] {{93, 106, SEA + 6}, {107, 105, SEA + 5}}),
            // The high ground: over the top of the fall to the lake, round the hill to the beacon, up to the ledge, across to the mine.
            new Road(PATH, 5, new double[][] {{0, -53, UPLAND}, {-22, -50, UPLAND}, {-39, -51, UPLAND}, {-54, -55, UPLAND}, {-59, -68, UPLAND}}),
            new Road(PATH, 6, new double[][] {{0, -57, UPLAND}, {28, -58, UPLAND + 2}, {38, -76, 141}, {54, -92, 147}, {76, -94, 151}, {92, -82, 155}, {90, -67, HILL}, {80, -66, HILL}}),
            new Road(TRAIL, 5, new double[][] {{-15, -97, GATE}, {-38, -103, 147}, {-56, -112, 157}, {-76, -112, 167}, {-86, -100, 173}, {-78, -92, LEDGE}}),
            new Road(PATH, 5, new double[][] {{15, -98, GATE}, {30, -102, GATE}}),
            new Road(TRAIL, 4, new double[][] {{1, -78, GATE - 2}, {18, -80, GATE - 2}}));

    /**
     * The garden paths of the Old Town: from the lane to every door and to the tube station. They are laid as roads, so the
     * ground between the lane and a plot is theirs: a rim of earth stood before Opus 3's and Sonnet 3.5's (james, 2026-12-30).
     * Not in {@link #ROADS}: Claude doesn't walk up to their doors.
     */
    static final List<Road> GARDEN_PATHS = List.of(
            new Road(1.2, 3, new double[][] {{-62, 71, LANDING + 1}, {-62, 66, LANDING + 2}}),
            new Road(1.2, 3, new double[][] {{-78, 67, LANDING + 1}, {-79, 77, LANDING + 1}}),
            new Road(1.2, 3, new double[][] {{-98, 57, LANDING + 2}, {-98, 68, LANDING + 2}}),
            new Road(1.2, 3, new double[][] {{-90, 59, LANDING + 2}, {-90, 55, LANDING + 3}}),
            new Road(1.2, 3, new double[][] {{-104, 54, LANDING + 3}, {-110, 60, LANDING + 3}, {-115, 63, LANDING + 3}}),
            new Road(1.2, 3, new double[][] {{-114, 32, LANDING + 4}, {-109, 32, LANDING + 4}}),
            new Road(1.2, 3, new double[][] {{-115, 37, LANDING + 4}, {-122, 37, LANDING + 4}}),
            new Road(1.2, 3, new double[][] {{-109, 47, LANDING + 3}, {-114, 47, LANDING + 3}}));

    // ---- Topography ----------------------------------------------------------------------------

    static Land shape() {
        Land land = new Land(HALF, FOOT, 0x40B3);
        // Low ground everywhere, then broad rises that melt into it: hills to walk over, not shelves.
        land.terrace(LANDING - 1, 4, 0, Lobe.of(0, 0, 260));
        land.terrace(LANDING + 3, 0.3, 5, new Lobe(-70, 62, -124, 44, 20));
        land.terrace(YARD, 0.35, 5, new Lobe(0, 30, 0, -20, 32), Lobe.of(56, 8, 40), new Lobe(-62, 0, -76, 30, 28));
        land.terrace(YARD - 2, 0.35, 4, Lobe.of(60, 60, 18));
        land.terrace(MEADOW, 0.35, 5, new Lobe(104, 34, 100, -14, 32));
        land.terrace(MEADOW + 5, 0.4, 7, Lobe.of(-128, -16, 26), Lobe.of(132, -40, 22));
        land.terrace(SEA + 8, 0.5, 3, new Lobe(98, 118, 126, 126, 14));
        land.terrace(UPLAND, 0.9, 5, new Lobe(-66, -78, 64, -86, 28));
        land.terrace(HILL, 1.1, 2, Lobe.of(70, -66, 11));
        RanchLand.hills(land);
        land.ridge(1.35, 10, new double[] {-156, -40, 150}, new double[] {-132, -92, 180}, new double[] {-92, -128, 216}, new double[] {-48, -138, 184}, new double[] {0, -138, 170},
                new double[] {46, -142, 180}, new double[] {92, -138, 158}, new double[] {132, -116, 164}, new double[] {152, -70, 142});
        land.swells(29, 7, 0.4);

        land.roads().kerbs();
        for (Road road : ROADS) land.road(road.wide(), road.shoulder(), road.points());
        for (Road road : GARDEN_PATHS) land.road(road.wide(), road.shoulder(), road.points());

        for (Plot p : PLOTS) land.plot(p.x(), p.z(), p.radius(), p.y(), p.radius() < 5 ? 3 : 6);
        land.plot(-20, 17, 7, YARD, 5);
        land.plot(-70, 38, 13, YARD - 1, 5);
        RanchLand.ground(land);
        // The museum is longer than its plot is wide, and the square longer than it is deep.
        land.plot(44, 54, 14, YARD, 5);
        land.plot(68, 54, 14, YARD, 5);
        land.plot(36, 32, 8, YARD, 4);
        land.plot(51, 32, 8, YARD, 4);
        HarbourLand.level(land);
        // A small pond beside the stones.
        land.lake(60, -31, 5, 1.4, YARD - 1, 3, 3);

        // The strait that makes the light's rock an island, the lake on the high ground and the river out of it.
        land.stream(7, new double[][] {{34, 124, SEA, 12}, {60, 106, SEA, 9}, {88, 91, SEA, 9}, {134, 86, SEA, 9}, {170, 88, SEA, 10}});
        land.lake(-36, -74, 17, 3, UPLAND - 2, 5, 5);
        land.stream(3, new double[][] {{-37, -62, UPLAND - 2, 4}, {-38, -45, UPLAND - 2, 4}, {-39, -42, YARD - 2, 5}, {-42, -22, YARD - 2, 3.6}, {-36, 8, YARD - 2, 3.4}, {-32, 36, YARD - 3, 3.4},
                {-40, 56, LANDING, 4}, {-48, 74, LANDING - 1, 4.5}, {-52, 100, SEA, 7}, {-46, 140, SEA, 12}});
        // Rocks out in the water, and then the sea round it all: beaches in the south, cliffs under the mountain.
        for (double[] rock : ROCKS) land.terrace(SEA + rock[3], 1.6, 2, Lobe.of(rock[0], rock[1], rock[2] * 0.5));
        List<Lobe> dry = new java.util.ArrayList<>(List.of(new Lobe(-74, -92, 84, -92, 84), new Lobe(-80, 20, 92, 20, 76), Lobe.of(-88, 74, 62), Lobe.of(4, 53, 43), Lobe.of(103, 122, 27)));
        for (double[] rock : ROCKS) dry.add(Lobe.of(rock[0], rock[1], rock[2]));
        land.sea(SEA, DEEP, (x, z) -> z < -60 ? 3.4 : z > 20 ? 0.6 : Noise.lerp((z + 60) / 80, 3.4, 0.6), 17, dry.toArray(Lobe[]::new));
        HarbourLand.basin(land);
        return land.settle();
    }

    /** Rocks off the coast: x, z, radius, height over the water. */
    private static final double[][] ROCKS = {{-150, 146, 9, 7}, {-128, 164, 5, 4}, {52, 172, 6, 5}, {172, 70, 8, 9}, {164, 92, 4, 3}, {176, -128, 7, 14}, {-176, -40, 7, 8}, {-168, -58, 4, 4}, {-20, -190, 6, 12}};

    // ---- Ground ----------------------------------------------------------------------------------

    /**
     * The sea out to the edge of the last chunks. The land is an odd number of blocks across, so its last row in the east and in the
     * south is the first of a new chunk, and a level is put into the world in whole chunks: the other fifteen rows were air down to
     * the stone, a dry trench in the sea, and gray on the map. They get what the last row has.
     */
    private static void rim(Sculpt s) {
        int end = (HALF | 15) + 1;
        for (int a = HALF + 1; a < end; a++) {
            for (int b = -HALF; b < end; b++) {
                for (int y = 0; y <= SEA; y++) {
                    BlockState east = s.v.get(HALF, y, Math.min(b, HALF)), south = s.v.get(Math.min(b, HALF), y, HALF);
                    if (east != null) s.v.set(a, y, b, east);
                    if (south != null) s.v.set(b, y, a, south);
                }
            }
        }
    }

    /** Sand from the water up to the first grass. */
    private static void beaches(Sculpt s, Land land) {
        for (int x = -HALF; x <= HALF; x++) {
            for (int z = -HALF; z <= HALF; z++) {
                int y = land.top(x, z);
                // Where the floor meets the dimension's own, it is the same sand.
                if (y == DEEP) s.set(x, y, z, Blocks.SAND);
                if (y == Land.NONE || y > SEA + 2 || y < SEA || land.water(x, z) != Land.NONE || land.paved(x, z) || land.onPlot(x, z) || HarbourLand.keepClear(x, z)) continue;
                int reach = 3 + (int) (Noise.at(s.seed + 71, x / 14.0, 0, z / 14.0) * 8);
                if (land.nearWater(x, z, reach) && Wilds.soil(s.v.at(x, y, z))) {
                    s.set(x, y, z, Blocks.SAND);
                    s.set(x, y - 1, z, Blocks.SANDSTONE);
                }
            }
        }
    }

    private static void plots(Sculpt s) {
        for (Plot p : PLOTS) {
            int r = p.radius();
            for (int x = p.x() - r; x <= p.x() + r; x++) {
                for (int z = p.z() - r; z <= p.z() + r; z++) {
                    double d = Math.hypot(x - p.x(), z - p.z());
                    if (d > r + 0.3 || d > r - 2.5 && r > 3 && s.roll(x, p.y(), z, 900) < (d - r + 2.5) / 2.8) continue;
                    s.set(x, p.y(), z, Wilds.PLOT);
                }
            }
        }
    }

    private static void lamps(Sculpt s, Land land) {
        for (int[] l : new int[][] {{5, 57}, {-5, 54}, {6, 38}, {-6, 28}, {6, 4}, {-6, -12}, {6, -28}, {-6, -34}, {6, -56}, {-6, -72}, {-24, 56}, {-56, 70}, {-80, 68}, {-104, 56}, {-112, 38}, {-108, 12}, {-78, 22},
                {-54, 20}, {-28, -7}, {24, 18}, {24, -12}, {54, -11}, {67, 6}, {67, 26}, {30, 57}, {50, 77}, {77, 79}, {101, 109}, {-20, -54}, {-50, -58}, {24, -62}, {42, -72}, {66, -97}, {94, -76}, {102, 9}, {112, -26},
                {-40, -99}, {-70, -108}, {24, -95}}) {
            int[] at = beside(s, land, l[0], l[1]);
            if (at != null) Wilds.lamp(s, at[0], at[1] + 1, at[2]);
        }
    }

    /** The nearest dry, level spot next to a road and not on it. */
    static int[] beside(Sculpt s, Land land, int x, int z) {
        for (int r = 0; r < 7; r++) {
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != r) continue;
                    int px = x + dx, pz = z + dz, y = land.top(px, pz);
                    if (y == Land.NONE || land.paved(px, pz) || land.onPlot(px, pz) || land.toRoad(px, pz) > 6 || land.nearWater(px, pz, 1) || land.relief(px, pz, 1) > 1) continue;
                    if (s.v.isAir(px, y + 1, pz)) return new int[] {px, y, pz};
                }
            }
        }
        return null;
    }

    private static void fields(Sculpt s, Land land) {
        int y = YARD - 1;
        Wilds.field(s, -83, 25, -57, 51, y, (x, z) -> Math.hypot(x + 70, z - 38) < 12.4 && land.top(x, z) == y);
    }

    // ---- Growth ----------------------------------------------------------------------------------

    /** How thick the woods stand, 0 to 1: dark in the west, spruce up the mountain, and open round the yard and on the meadow. */
    private static double woods(int x, int y, int z) {
        double grove = Noise.fbm(931, x / 30.0, z / 30.0, 2);
        double here = Noise.step(-92, -128, x) * 0.5 + Noise.step(-84, -112, z) * 0.35 + Noise.step(112, 144, x) * 0.3 - Noise.step(70, 25, Math.hypot(x - 10, z - 10)) * 0.22 - Noise.step(40, 20, Math.hypot(x - 103, z - 36)) * 0.2;
        return grove + here;
    }

    private static void growth(Sculpt s, Land land) {
        for (int i = 0; i < 6600; i++) {
            int x = (int) (s.roll(i, 0, 0, 910) * 360) - 180, z = (int) (s.roll(i, 0, 0, 911) * 360) - 180, y = land.top(x, z);
            if (y == Land.NONE || land.water(x, z) != Land.NONE || land.kept(x, z) > 0 || land.nearWater(x, z, 2) || !s.v.isAir(x, y + 1, z) || !s.v.isAir(x, y + 6, z)) continue;
            double k = s.roll(i, 0, 0, 912), woods = woods(x, y, z), road = land.toRoad(x, z);
            int relief = land.relief(x, z, 1);
            // The view from the landing to the gate stays open, and out to sea.
            if (HarbourLand.keepClear(x, z) || Math.abs(x) < 9 && z > -90 || Math.abs(x) < 24 && z > 90 || !clear(x, y, z)) continue;
            boolean soil = Wilds.soil(s.v.at(x, y, z));
            if (soil && relief <= 3 && woods > 0.55 && road > 4.5 && y < 186) {
                boolean spruce = y > UPLAND - 4 || x > 118 && Noise.at(923, x / 22.0, 0, z / 22.0) > 0.45;
                if (!apart(s, x, y, z, spruce ? 2 : 4)) continue;
                if (spruce) Wilds.spruce(s, x, y + 1, z, 9 + (int) (k * 13));
                else Wilds.oak(s, x, y + 1, z, 7 + (int) (k * 6), 4 + k * 2.6, x < -96 && Noise.at(924, x / 20.0, 0, z / 20.0) > 0.35);
            } else if (relief <= 2 && k < 0.05) Wilds.boulder(s, x, y, z, 1.2 + s.roll(i, 1, 0, 913) * 2.2);
            else if (soil && relief <= 2 && k > 0.95 && woods > 0.42) Wilds.bush(s, x, y + 1, z, 1.2 + s.roll(i, 1, 0, 914));
        }
    }

    /** Houses you should see from the lane, over whatever crowns stand round them. */
    private static final java.util.Set<String> TALL = java.util.Set.of("sonnet_37", "opus_4", "lighthouse");

    /** Off every plot and out of the way of the tubes. */
    private static boolean clear(int x, int y, int z) {
        if (RanchLand.cleared(x, z)) return false;
        for (Plot p : PLOTS) if (Math.hypot(x - p.x(), z - p.z()) < p.radius() + (TALL.contains(p.id()) ? 10 : 5)) return false;
        for (List<Vec3> tube : TUBES) {
            for (int i = 0; i + 1 < tube.size(); i++) {
                Vec3 a = tube.get(i), b = tube.get(i + 1);
                double dx = b.x - a.x, dz = b.z - a.z, t = Math.max(0, Math.min(1, ((x - a.x) * dx + (z - a.z) * dz) / (dx * dx + dz * dz)));
                if (Math.hypot(x - a.x - dx * t, z - a.z - dz * t) < 9 && y + 16 > a.y + (b.y - a.y) * t - 3) return false;
            }
        }
        return true;
    }

    private static boolean apart(Sculpt s, int x, int y, int z, int r) {
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) for (int h = 1; h < 4; h++) if (Wilds.log(s.v.at(x + dx, y + h, z + dz))) return false;
        return true;
    }

    /** The mountain is white from here up, ragged below that. */
    private static void snow(Sculpt s, Land land) {
        for (int x = -180; x < 180; x++) {
            for (int z = -190; z < -30; z++) {
                double line = 182 + (Noise.fbm(941, x / 12.0, z / 12.0, 2) - 0.5) * 26;
                for (int y = 226; y > line - 22; y--) {
                    if (s.v.isAir(x, y, z) || !s.v.isAir(x, y + 1, z)) continue;
                    BlockState there = s.v.at(x, y, z);
                    if (y > line && s.v.isFull(x, y, z) && !land.paved(x, z)) {
                        s.set(x, y, z, Blocks.SNOW_BLOCK);
                        if (there.getBlock() instanceof LeavesBlock) s.set(x, y, z, there);
                        else if (s.v.isFull(x, y - 1, z)) s.set(x, y - 1, z, Blocks.SNOW_BLOCK);
                        if (there.getBlock() instanceof LeavesBlock) s.set(x, y + 1, z, Blocks.SNOW);
                    } else if (s.v.isFull(x, y, z) && !land.paved(x, z) && !land.onPlot(x, z) && s.roll(x, y, z, 942) < (y - line + 22) / 26) s.set(x, y + 1, z, Blocks.SNOW);
                }
            }
        }
    }

    /** A camera every dozen blocks along every road, at eye height, looking up the road. Only when asked for: {@code levelViews -Plevel=homestead '-Pviews=walk_*'} walks them all. */
    private static void walks(Site site, Land land) {
        if (!System.getProperty("killclaude.views.only", "").contains("walk")) return;
        for (int r = 0; r < ROADS.size(); r++) {
            double[][] points = ROADS.get(r).points();
            int shot = 0;
            double since = 12;
            for (int p = 0; p + 1 < points.length; p++) {
                double[] a = points[p], b = points[p + 1];
                double length = Math.hypot(b[0] - a[0], b[1] - a[1]);
                for (double step = 0; step < length; step++, since++) {
                    if (since < 12) continue;
                    since = 0;
                    double x = a[0] + (b[0] - a[0]) * step / length, z = a[1] + (b[1] - a[1]) * step / length, ahead = Math.min(length, step + 9) / length;
                    double lx = a[0] + (b[0] - a[0]) * ahead, lz = a[1] + (b[1] - a[1]) * ahead;
                    int y = land.top((int) Math.floor(x), (int) Math.floor(z)), ly = land.top((int) Math.floor(lx), (int) Math.floor(lz));
                    if (y == Land.NONE || ly == Land.NONE) continue;
                    site.camera("walk_" + r + "_" + shot++, x, y + 3.2, z, lx, ly + 1, lz);
                }
            }
        }
    }

    private static void cameras(Site site) {
        site.camera("seam", 21, 122.5, 66, 15.5, 116, 54).camera("seam_road", -35, 125, -9, -31, 119, 4);
        site.camera("arrival", 0.5, 116.7, 84.5, 0, 131, -60).camera("meet", 0.5, 116, 93.5, 0.5, 115.2, 84).camera("hero", 150, 200, 190, -6, 126, -14).camera("hero_west", -190, 190, 150, -10, 126, -20)
                .camera("map", 0, 400, 24, 0, 100, 4).camera("town", 4, 158, 92, 44, 118, 26).camera("town_top", 40, 215, 40, 40, 118, 22).camera("town_square", 31, 123, 37, 56, 124, 34).camera("town_road", 2, 122.5, 46, 40, 126, 30).camera("town_north", 14, 152, -40, 46, 118, 30).camera("yard", 14, 123, 24, -60, 128, -40).camera("yard_north", 4, 122, 18, 0, 144, -100).camera("gate", 0, 141, -62, 0, 150, -120).camera("from_gate", 0, 146, -96, 0, 112, 90)
                .camera("beacon", 84, 163, -58, -30, 118, 40).camera("ledge", -72, 179, -84, 20, 112, 70).camera("fall", -24, 122, -20, -39, 128, -48).camera("lake", -10, 141, -56, -52, 140, -100)
                .camera("old_town", -58, 118, 73, -104, 120, 66).camera("old_town_end", -112, 122, 20, -110, 116, 64).camera("fields", -52, 128, 24, -78, 118, 44).camera("ranch", 74, 128, 30, 112, 124, 40)
                .camera("strait", 76, 124, 72, 100, 118, 116).camera("light", 108, 126, 132, 40, 112, 70).camera("coast_east", 200, 132, 60, 120, 118, 40).camera("coast_south", 30, 122, 200, 0, 124, 60).camera("coast_north", 80, 150, -270, 20, 140, -140).camera("coast_west", -205, 128, 40, -120, 122, 20)
                .camera("out_south", 0, 131, 40, 6, 122, 200).camera("out_beach", -30, 116, 104, -60, 116, 260).camera("out_beacon", 78, 162, -60, 200, 128, 30)
                .camera("mine_in", 32, 141, -100, 34, 137, -124).camera("mine_hall", 35.5, 134.5, -125, 24, 128, -136).camera("mine_out", 43.5, 121, -160, 43.5, 116, -190).camera("horizon", -20, 119, 96, 40, 104, 240).camera("geode", 43.5, 121.4, -151, 51, 120.5, -146);
    }
}
