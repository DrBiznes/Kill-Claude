package com.killclaude.rooms.content.onboarding;

import static com.killclaude.rooms.level.Site.box;

import com.killclaude.KcIds;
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
import com.killclaude.rooms.style.Garden;
import com.killclaude.rooms.style.Monument;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Terraces, layer 1's main area (docs/layers/onboarding/TERRAIN.md): garden shelves climbing a mountain above a sea of
 * clouds, with a lake in the middle and a place for every branch in a ring around it. This is the land only.
 * What gets built on it goes on the {@link #PLOTS}.
 *
 * <p>x is east, z is south. You arrive in the south and look north and up. The lake is at (0, 0).
 */
public final class Terraces {
    private Terraces() {}

    /** Ground block of each shelf, from the bottom. */
    public static final int DOORSTEP = 38, LAWN = 46, SHORE = 56, SHOULDER = 67, STATION = 82, CLIFFTOP = 90, SPRING = 96;
    /** The finale: the lake's bed, how far it reaches, its water, and the shelf round it that is only knee-deep. */
    public static final int BED = 46, WATER = 55, SHELF = 54;
    public static final double ARENA = 26, LAKE = 32, ISLAND = 9;

    private static final int HALF = 170, UNDER = 0;

    // ---- What goes where -----------------------------------------------------------------------

    private static Plot plot(String id, Kind kind, int x, int y, int z, int r, Direction faces, int ax, int ay, int az) {
        return new Plot(id, kind, x, y, z, r, faces, new BlockPos(ax, ay, az), Reach.PLAIN);
    }

    private static Plot chest(int n, Reach reach, int x, int y, int z, Direction faces) {
        return new Plot("chest_" + n, Kind.CHEST, x, y, z, 2, faces, new BlockPos(x, y + 1, z).relative(faces, 2), reach);
    }

    /** Every reserved place. The list in docs/layers/onboarding/TERRAIN.md says what each is for. */
    public static final List<Plot> PLOTS = List.of(
            plot("entry", Kind.ENTRY, 10, DOORSTEP, 128, 11, Direction.NORTH, 9, 39, 115),
            plot("welcome_arch", Kind.LANDMARK, 0, LAWN, 88, 6, Direction.SOUTH, 0, 47, 95),
            plot("host_tower", Kind.LANDMARK, -14, SHORE, -66, 23, Direction.SOUTH, -10, 57, -41),
            plot("keeper_walk", Kind.LANDMARK, 0, SHORE, -41, 3, Direction.NORTH, 3, 57, -40),
            plot("load_test", Kind.BRANCH, -78, LAWN, 62, 22, Direction.EAST, -54, 47, 66),
            plot("containment", Kind.BRANCH, -106, SHOULDER, -6, 24, Direction.EAST, -80, 68, -6),
            plot("line_of_sight", Kind.BRANCH, -78, CLIFFTOP, -98, 18, Direction.SOUTH, -76, 91, -78),
            plot("moving_parts", Kind.BRANCH, 78, STATION, -98, 20, Direction.SOUTH, 72, 83, -76),
            plot("drop_tower", Kind.BRANCH, 107, SHOULDER, -26, 28, Direction.WEST, 77, 68, -30),
            plot("greenhouse", Kind.BRANCH, 86, LAWN, 68, 32, Direction.WEST, 40, 47, 68),
            plot("combat_shrine", Kind.SHRINE, 32, LAWN, 88, 11, Direction.WEST, 19, 47, 86),
            plot("mountain_shrine", Kind.SHRINE, -40, SHORE, -32, 5, Direction.EAST, -33, 57, -27),
            plot("reroll_shrine", Kind.SHRINE, 38, SHORE, 36, 4, Direction.WEST, 33, 57, 32),
            plot("shop", Kind.SHOP, 56, SHORE, 12, 8, Direction.WEST, 46, 57, 11),
            plot("big_chest", Kind.LANDMARK, 40, SHORE, -24, 4, Direction.WEST, 35, 57, -22),
            plot("gust_west", Kind.TRAVEL, -52, SHORE, -14, 2, Direction.EAST, -48, 57, -14),
            plot("gust_east", Kind.TRAVEL, 54, SHORE, -36, 2, Direction.WEST, 50, 58, -34),
            plot("lookout", Kind.EASTER_EGG, -52, DOORSTEP, 124, 6, Direction.EAST, -44, 39, 124),
            plot("fishing_spot", Kind.EASTER_EGG, -148, SHOULDER, 14, 2, Direction.EAST, -143, 68, 13),
            plot("spring", Kind.EASTER_EGG, 16, SPRING, -122, 5, Direction.SOUTH, 14, 97, -115),
            chest(1, Reach.PLAIN, 14, LAWN, 76, Direction.SOUTH),
            chest(2, Reach.PLAIN, -14, LAWN, 82, Direction.EAST),
            chest(3, Reach.PLAIN, 34, DOORSTEP, 116, Direction.WEST),
            chest(4, Reach.PLAIN, 30, LAWN, 66, Direction.SOUTH),
            chest(5, Reach.PLAIN, 44, SHORE, -12, Direction.WEST),
            chest(6, Reach.PLAIN, -44, SHORE, 14, Direction.EAST),
            chest(7, Reach.DETOUR, -32, LAWN, 92, Direction.NORTH),
            chest(8, Reach.DETOUR, -104, SHOULDER, 30, Direction.EAST),
            chest(9, Reach.DETOUR, -124, SHOULDER, -36, Direction.EAST),
            chest(10, Reach.DETOUR, 122, SHOULDER, 8, Direction.WEST),
            chest(11, Reach.DETOUR, 106, STATION, -90, Direction.WEST),
            chest(12, Reach.DETOUR, -44, CLIFFTOP, -112, Direction.SOUTH),
            chest(13, Reach.DETOUR, 58, DOORSTEP, 118, Direction.WEST),
            chest(14, Reach.HIDDEN, 44, SHORE, -92, Direction.SOUTH),
            chest(15, Reach.HIDDEN, -48, SPRING + 13, -128, Direction.EAST),
            chest(16, Reach.HIDDEN, 86, DOORSTEP - 6, 122, Direction.WEST));

    /** Plots with something on them. Add yours here when you build it: the level check then stops holding it free. */
    private static final Set<String> BUILT = Set.of("entry", "host_tower", "welcome_arch", "keeper_walk", "combat_shrine", "mountain_shrine", "reroll_shrine", "shop",
            "gust_west", "gust_east", "lookout", "fishing_spot", "spring", "big_chest");

    public static Plot plot(String id) {
        return PLOTS.stream().filter(p -> p.id().equals(id)).findFirst().orElseThrow(() -> new IllegalArgumentException("No plot " + id));
    }

    public static Site build() {
        Site site = new Site("terraces", new BlockPos(0, 48, 2048), 0x7E44ACEL);
        site.biome = ResourceKey.create(Registries.BIOME, KcIds.id("terraces"));
        Sculpt s = site.sculpt;
        Land land = shape();
        land.build(s, Garden.SKIN);
        peak(s);
        archOverTheFall(s);
        stacks(s);
        grotto(s);
        lake(site, s);
        Monument.build(site, s, 0, SHORE + 1, 0);
        plots(s, land);
        growth(s, land);
        HostTower.build(site, s);
        Plot entry = plot("entry");
        StartingPedestals.place(site, s, entry.x() - 7, entry.y() + 1, entry.z() + 1, 7);
        Grounds.build(site, s);
        Traces.build(site, s);
        finds(site, s);
        PLOTS.stream().filter(p -> !BUILT.contains(p.id())).forEach(site.plots::add);
        site.arrival("in", entry.x() + 0.5, entry.y() + 1, entry.z() + 2.5, 180);
        // Off the edge: into the clouds.
        site.pits.add(box(-400, -48, -400, 400, 24, 400));
        cameras(site);
        return site;
    }

    /** Chests and shrines (docs/LOOT.md): a run fills some of the chest spots, and always both shrines. */
    private static void finds(Site site, Sculpt s) {
        for (Plot p : PLOTS) {
            if (p.kind() == Kind.CHEST) Finds.chest(site, s, p.id(), p.x(), p.z(), p.y() + 1, p.faces(), Site.Reach.valueOf(p.reach().name()));
        }
        Plot fight = plot("combat_shrine"), mountain = plot("mountain_shrine");
        Finds.combat(site, s, "first", fight.x(), fight.z(), fight.y() + 1, 9, fight.faces(), Finds.GARDEN);
        Finds.mountain(site, s, "mountain", mountain.x(), mountain.z(), mountain.y() + 1, mountain.faces(), Finds.GARDEN);
        Plot free = plot("big_chest");
        Finds.big(site, s, free.x(), free.z(), free.y() + 1, free.faces(), Finds.GARDEN);
    }

    // ---- Topography ----------------------------------------------------------------------------

    static Land shape() {
        Land land = new Land(HALF, UNDER, 0x51DE);
        // The shelves, bottom to top. Each is a step up from the last with a cliff between.
        land.terrace(DOORSTEP, 5, 7, new Lobe(8, 104, 10, 128, 20), new Lobe(-50, 112, -46, 122, 17), new Lobe(48, 108, 62, 116, 18), new Lobe(-70, 100, 70, 100, 14));
        land.terrace(DOORSTEP - 6, 5, 3, Lobe.of(84, 120, 9));
        land.terrace(LAWN, 5.5, 7, new Lobe(-76, 62, 86, 68, 36));
        land.terrace(SHORE, 5.5, 5, Lobe.of(0, 0, 60), new Lobe(-14, -66, 38, -76, 30), Lobe.of(54, 10, 18));
        land.terrace(SHOULDER, 7, 7, Lobe.of(-108, -8, 34), Lobe.of(-104, 28, 14), Lobe.of(-114, -38, 24), new Lobe(108, -28, 114, 4, 30));
        land.terrace(SHOULDER, 5, 0.8, new Lobe(-126, 10, -148, 14, 5));
        land.terrace(STATION, 7, 6, new Lobe(76, -96, 102, -86, 29));
        land.terrace(CLIFFTOP, 7, 6, new Lobe(-80, -96, -46, -112, 25));
        land.terrace(SPRING, 8, 5, new Lobe(8, -118, 34, -114, 21));
        // A few broad rises in between, so a shelf is not a table.
        land.terrace(LAWN + 5, 0.55, 5, Lobe.of(-22, 84, 3));
        land.terrace(SHOULDER + 5, 0.6, 4, Lobe.of(-122, -44, 5));
        land.terrace(SHOULDER + 5, 0.55, 4, Lobe.of(124, 2, 4));
        // The horseshoe of rock behind it all, open to the south, highest in the north-west.
        land.ridge(2.1, 9, new double[] {-146, -44, 78}, new double[] {-128, -92, 106}, new double[] {-92, -134, 128}, new double[] {-62, -140, 146}, new double[] {-26, -142, 126},
                new double[] {10, -146, 106}, new double[] {52, -142, 138}, new double[] {84, -138, 112}, new double[] {116, -122, 126}, new double[] {134, -96, 98}, new double[] {146, -62, 82});
        land.shelve(SPRING + 4, 17, 0.92);
        land.coast(9, new Lobe(-104, -104, 100, -104, 46), new Lobe(-106, -40, 110, -30, 46), new Lobe(-112, 14, 110, 20, 40), new Lobe(-80, 70, 90, 74, 42), new Lobe(-44, 112, 50, 112, 32), new Lobe(8, 118, 10, 126, 26),
                Lobe.of(84, 120, 12), new Lobe(-126, 10, -146, 14, 10));
        land.swells(23, 2.6, 0.5);

        land.roads();
        double broad = 3.4, path = 2.5;
        // Up the middle.
        land.road(broad, 5, new double[][] {{10, 122, DOORSTEP}, {6, 112, DOORSTEP}, {1, 95, LAWN}, {0, 74, LAWN}, {0, 53, SHORE}, {0, 40, SHORE}});
        // Round the lake.
        double[][] ring = new double[25][];
        for (int i = 0; i < 25; i++) ring[i] = new double[] {Math.cos(i * Math.PI / 12) * 41, Math.sin(i * Math.PI / 12) * 41, SHORE};
        land.road(path, 4, ring);
        // West: the harbour, up to the playground, up to the observatory.
        land.road(path, 5, new double[][] {{0, 80, LAWN}, {-26, 74, LAWN}, {-54, 66, LAWN}});
        land.road(path, 6, new double[][] {{-52, 60, LAWN}, {-58, 42, 48}, {-74, 30, 54}, {-88, 24, 62}, {-96, 18, SHOULDER}, {-98, 14, SHOULDER}});
        land.road(path, 6, new double[][] {{-41, -2, SHORE}, {-52, -2, SHORE}, {-70, -6, 65}, {-80, -6, SHOULDER}});
        land.road(path, 6, new double[][] {{-86, -26, SHOULDER}, {-102, -36, SHOULDER}, {-110, -50, 72}, {-102, -66, 80}, {-90, -76, 87}, {-78, -80, CLIFFTOP}});
        // Along the top, over the fall, to the station.
        land.road(path, 6, new double[][] {{-60, -96, CLIFFTOP}, {-44, -100, CLIFFTOP}, {-20, -106, 94}, {-4, -110, SPRING}, {14, -104, SPRING}, {24, -99, 98}});
        land.road(path, 6, new double[][] {{47, -99, 98}, {54, -100, 94}, {62, -90, 84}, {68, -80, STATION}, {76, -78, STATION}});
        // East: down past the tower to the greenhouse.
        land.road(path, 6, new double[][] {{84, -78, STATION}, {98, -70, 79}, {112, -64, 72}, {110, -55, SHOULDER}});
        land.road(path, 6, new double[][] {{78, -30, SHOULDER}, {66, -24, 64}, {54, -14, SHORE + 1}, {41, -8, SHORE}});
        land.road(path, 6, new double[][] {{112, 4, SHOULDER}, {104, 14, 65}, {90, 22, 58}, {72, 30, 51}, {52, 42, LAWN}, {42, 54, LAWN}, {39, 68, LAWN}});
        land.road(path, 5, new double[][] {{39, 68, LAWN}, {30, 74, LAWN}, {0, 80, LAWN}});
        // Side ways: the picnic lookout, the east meadow, the fishing spot, the tower's back garden.
        land.road(1.7, 4, new double[][] {{6, 112, DOORSTEP}, {-20, 112, DOORSTEP}, {-44, 122, DOORSTEP}});
        land.road(1.7, 4, new double[][] {{8, 114, DOORSTEP}, {34, 113, DOORSTEP}, {58, 116, DOORSTEP}});
        land.road(1.5, 3, new double[][] {{-114, 16, SHOULDER}, {-128, 11, SHOULDER}, {-147, 14, SHOULDER}});
        land.road(1.7, 4, new double[][] {{14, -36, SHORE}, {22, -52, SHORE}, {25, -66, SHORE}});

        // Room for the greenhouse's own stairs, which come out west of it.
        land.plot(48, 68, 7, LAWN, 4);
        for (Plot p : PLOTS) land.plot(p.x(), p.z(), p.radius(), p.y(), p.kind() == Kind.CHEST || p.radius() < 4 ? 3 : 5);

        // The lake that is the finale, the spring, the fall, and the stream out through the harbour.
        land.lake(36, -76, 9, 1.5, WATER, 4, 4);
        land.stream(3, new double[][] {{36, -76, WATER, 3.5}, {33, -56, WATER, 3}, {20, -34, WATER, 3.5}, {18, -26, WATER, 3.5}});
        land.lake(32, -113, 9, 2, SPRING - 1, 3, 4);
        land.stream(2, new double[][] {{35, -112, SPRING - 1, 4}, {36, -93, SPRING - 1, 5.5}, {36, -91, WATER, 6}, {36, -76, WATER, 4}});
        land.stream(3, new double[][] {{-19, 21, WATER, 3}, {-30, 38, WATER, 3}, {-34, 52, WATER, 2.6}, {-36, 57, LAWN + 4, 3}, {-38, 61, LAWN - 1, 3}, {-42, 78, LAWN - 1, 4}, {-56, 94, LAWN - 1, 5}});
        land.lake(-58, 92, 11, 2.5, LAWN - 1, 6, 3);
        land.stream(3, new double[][] {{-64, 98, LAWN - 1, 4}, {-76, 106, LAWN - 1, 3.4}, {-84, 118, DOORSTEP - 1, 3.4}});
        land.spill(-84, 116, 9);
        land.lake(0, 0, LAKE + 2, 2.4, WATER, 1, 0);
        return land.settle();
    }

    // ---- Shapes a height map cannot have ---------------------------------------------------------

    /** The mountain's crown: a horn of rock that curls over at the tip. You would know this island by its outline. */
    private static void peak(Sculpt s) {
        Vec3[] spine = new Vec3[13];
        for (int i = 0; i < spine.length; i++) {
            double t = i / 12.0, bend = Math.max(0, t - 0.35) / 0.65;
            spine[i] = new Vec3(-66 + 36 * Math.pow(bend, 1.7), 122 + 66 * Math.sin(Math.min(1, t * 1.12) * Math.PI / 2) - 17 * Math.pow(bend, 4.5), -138 + 9 * bend);
        }
        Sdf horn = null;
        for (int i = 0; i + 1 < spine.length; i++) {
            Sdf part = Sdf.capsule(spine[i], spine[i + 1], 18 - 15.8 * Math.pow(i / 12.0, 0.6));
            horn = horn == null ? part : horn.blend(part, 5);
        }
        Sdf rough = horn.rough(801, 7, 2.6).rough(802, 3.2, 1);
        s.fillAir(rough, Garden.ROCK);
        s.paintTops(-96, 118, -166, -20, 200, -116, 0.5, 803, Garden.LEDGE);
    }

    /** A natural bridge that carries the high road over the top of the fall. */
    private static void archOverTheFall(Sculpt s) {
        for (int x = 22; x <= 49; x++) {
            double t = (x - 22) / 27.0, rise = Math.sin(t * Math.PI);
            int deck = (int) Math.round(98 + rise * 4);
            double wide = 3.4 + 1.2 * (1 - rise) + (Noise.at(811, x / 4.0, 0, 0) - 0.5);
            for (int z = -106; z <= -92; z++) {
                double d = Math.abs(z + 0.5 + 99) / wide;
                if (d > 1) continue;
                int thick = (int) Math.round((2 + 6 * Math.pow(1 - rise, 2)) * (1 - d * d * 0.6) + Noise.at(812, x / 3.0, 0, z / 3.0) * 1.5);
                for (int y = deck - thick; y < deck; y++) s.set(x, y, z, Garden.ROCK);
                s.set(x, deck, z, d < 0.62 ? Garden.PATH : Garden.LEDGE);
                for (int y = deck + 1; y < deck + 5; y++) if (!s.v.isAir(x, y, z)) s.set(x, y, z, Sculpt.AIR);
            }
        }
    }

    /** Smaller peaks standing out of the clouds: they give the world a horizon. Nobody gets to them. */
    private static void stacks(Sculpt s) {
        double[][] at = {{-190, 96, 60, 15}, {-222, 30, 84, 18}, {-196, -60, 52, 12}, {-150, 168, 40, 11}, {-70, 196, 50, 13}, {60, 204, 34, 10}, {128, 182, 58, 14}, {186, 120, 44, 12}, {214, 40, 76, 17},
                {200, -40, 48, 11}, {232, -110, 92, 20}, {-236, -120, 100, 20}, {110, 164, 30, 7}, {-172, 132, 28, 6}, {172, 70, 30, 6}};
        for (int i = 0; i < at.length; i++) {
            double cx = at[i][0], cz = at[i][1], high = at[i][2], r = at[i][3];
            int seed = 820 + i;
            Sdf stack = Sdf.lathe(cx, cz, r * 1.7, 0, high, y -> {
                double t = y / high;
                // A wide head on a worn waist: the shape of a mushroom that forgot to be one.
                return r * (0.62 + 0.38 * Noise.step(0.55, 0.86, t) + 0.55 * Math.pow(1 - t, 3) - 0.25 * Noise.step(0.95, 1, t));
            }).rough(seed, 7, r * 0.22).rough(seed + 50, 3, 1.1);
            Sdf core = Sdf.lathe(cx, cz, r, 0, high * 0.5, y -> r * 0.3);
            s.fill(stack.cut(core), Garden.ROCK);
            int n = (int) (r * 1.5);
            for (int x = (int) cx - n; x <= cx + n; x++) {
                for (int z = (int) cz - n; z <= cz + n; z++) {
                    int y = s.top(x, z, (int) high + 6, (int) (high * 0.7));
                    if (y != Integer.MIN_VALUE) s.set(x, y, z, Garden.GROUND);
                }
            }
            for (int k = 0; k < 2 + r / 5; k++) {
                int x = (int) (cx + (s.roll(i, k, 0, 830) - 0.5) * r * 1.3), z = (int) (cz + (s.roll(i, k, 0, 831) - 0.5) * r * 1.3);
                int y = s.top(x, z, (int) high + 3, (int) (high * 0.75));
                if (y == Integer.MIN_VALUE) continue;
                if (i % 3 == 0) Garden.cherry(s, x, y + 1, z, 7 + k % 3, 5);
                else Garden.birch(s, x, y + 1, z, 8 + k * 2 % 5);
            }
        }
    }

    /** Behind the fall. The water hides a room with one chest place in it. */
    private static void grotto(Sculpt s) {
        Plot p = plot("chest_14");
        Sdf cave = Sdf.ellipsoid(p.x(), SHORE + 3, p.z() - 2, 8, 6, 6).union(Sdf.capsule(new Vec3(p.x(), SHORE + 3, p.z()), new Vec3(37, SHORE + 2.6, -88), 2.6)).rough(840, 3, 0.8);
        s.fill(cave.grow(3).cut(cave).cut(Sdf.box(20, 0, -90, 60, 120, -60)), Garden.ROCK);
        s.carve(cave.and(Sdf.box(0, SHORE + 1, -120, 80, 90, -86)));
        s.paint(cave.grow(1.6).and(Sdf.box(0, SHORE, -120, 80, SHORE, -89)), Mix.patches(Blocks.MOSS_BLOCK, 3, Blocks.CALCITE, 1));
        for (int[] l : new int[][] {{39, -95}, {48, -96}}) s.set(l[0], SHORE + 1, l[1], Blocks.LANTERN);
    }

    // ---- The lake ------------------------------------------------------------------------------

    private static final Mix STONE = Mix.patches(Blocks.SMOOTH_SANDSTONE, 3, Blocks.CUT_SANDSTONE, 1);

    /**
     * The lake is the finale's arena under water (docs/BOSSES.md). Everything the fight needs to take away or put
     * back is a stage of its own: {@code lake_drained}, {@code island_gone}, {@code walks_gone}, {@code steps_gone} and
     * {@code steps_back}. The bed is plain on purpose, and nothing hangs over it.
     */
    private static void lake(Site site, Sculpt s) {
        int r = (int) LAKE + 7;
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                double d = Math.hypot(x + 0.5, z + 0.5);
                if (d > ARENA + 5) continue;
                if (d > ARENA) {
                    for (int y = BED - 3; y <= SHELF; y++) s.set(x, y, z, d < ARENA + 1.2 && y == SHELF ? STONE : Garden.ROCK);
                    s.set(x, WATER, z, Land.WATER);
                    continue;
                }
                for (int y = BED - 5; y < BED; y++) s.set(x, y, z, Garden.ROCK);
                boolean seam = Math.abs(d - 13) < 0.5 || Math.abs(d - 20.5) < 0.5;
                s.set(x, BED, z, seam ? Blocks.DRIPSTONE_BLOCK : Blocks.SMOOTH_SANDSTONE);
                for (int y = BED + 1; y <= WATER; y++) s.set(x, y, z, Land.WATER);
            }
        }
        // Cover, under water until the lake goes.
        for (int i = 0; i < 4; i++) {
            int px = (int) Math.round(Math.cos(Math.PI / 4 + i * Math.PI / 2) * 17), pz = (int) Math.round(Math.sin(Math.PI / 4 + i * Math.PI / 2) * 17);
            s.box(px - 1, BED + 1, pz - 1, px + 1, BED + 5, pz + 1, (x, y, z, seed, depth) -> (y == BED + 1 || y == BED + 5 ? Blocks.CUT_SANDSTONE : Blocks.SMOOTH_SANDSTONE).defaultBlockState());
        }
        steps(s, true);
        walks(s, true);
        island(s);

        site.stage("lake_drained", o -> {
            for (int x = -r - 2; x <= r + 2; x++) {
                for (int z = -r - 2; z <= r + 2; z++) {
                    // The streams in and out are shut off, or they would run down into the fight.
                    double d = Math.hypot(x + 0.5, z + 0.5);
                    if (d > LAKE + 7 && d < LAKE + 8.6) for (int y = SHELF - 4; y <= WATER; y++) if (s.v.at(x, y, z).is(Blocks.WATER)) o.set(x, y, z, STONE);
                    for (int y = BED + 1; y <= WATER; y++) if (Math.hypot(x + 0.5, z + 0.5) <= LAKE + 7 && s.v.at(x, y, z).is(Blocks.WATER)) o.set(x, y, z, Sculpt.AIR);
                }
            }
        });
        site.stage("island_gone", o -> {
            // With whatever stands on it: the monument and its blooms, which only exist during a run.
            for (int x = -10; x <= 9; x++) for (int z = -10; z <= 9; z++) for (int y = BED + 1; y <= SHORE + 9; y++) if (Math.hypot(x + 0.5, z + 0.5) <= ISLAND + 0.6 && (y > SHORE || Math.hypot(x + 0.5, z + 0.5) <= ISLAND)) o.set(x, y, z, Sculpt.AIR);
        });
        site.stage("walks_gone", o -> walks(o, false));
        site.stage("steps_gone", o -> steps(o, false));
        site.stage("steps_back", o -> steps(o, true));
    }

    /** Four flights from the bed to the shelf, one under the end of each boardwalk. */
    private static void steps(Sculpt s, boolean there) {
        for (Direction out : Direction.Plane.HORIZONTAL) {
            Direction side = out.getClockWise();
            for (int i = 0; i < SHELF - BED; i++) {
                for (int w = -2; w <= 1; w++) {
                    int far = (int) ARENA - (SHELF - BED) + i + (out.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? 1 : 0);
                    int x = out.getStepX() * far + Math.abs(side.getStepX()) * w, z = out.getStepZ() * far + Math.abs(side.getStepZ()) * w;
                    for (int y = BED + 1; y <= BED + 1 + i; y++) {
                        BlockState stone = y == BED + 1 + i ? Sculpt.stairs(Blocks.SMOOTH_SANDSTONE_STAIRS, out, false).setValue(net.minecraft.world.level.block.StairBlock.WATERLOGGED, false)
                                : Blocks.SMOOTH_SANDSTONE.defaultBlockState();
                        s.set(x, y, z, there ? stone : Sculpt.AIR);
                    }
                }
            }
        }
    }

    /** Birch boardwalks from the shore to the island. Plain ones: the monument's builder may replace them. */
    private static void walks(Sculpt s, boolean there) {
        for (Direction out : Direction.Plane.HORIZONTAL) {
            Direction side = out.getClockWise();
            int from = (int) ISLAND, to = (int) LAKE + 6;
            for (int i = from; i <= to; i++) {
                for (int w = -2; w <= 1; w++) {
                    int far = i + (out.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? 1 : 0);
                    int x = out.getStepX() * far + Math.abs(side.getStepX()) * w, z = out.getStepZ() * far + Math.abs(side.getStepZ()) * w;
                    if (Math.hypot(x + 0.5, z + 0.5) < ISLAND || Math.hypot(x + 0.5, z + 0.5) > LAKE + 6 || s.v.isFull(x, SHORE, z) && there) continue;
                    s.set(x, SHORE, z, there ? (w == -2 || w == 1 ? Blocks.STRIPPED_BIRCH_WOOD : Blocks.BIRCH_PLANKS).defaultBlockState() : Sculpt.AIR);
                }
            }
        }
    }

    private static void island(Sculpt s) {
        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) {
                double d = Math.hypot(x + 0.5, z + 0.5);
                if (d > ISLAND) continue;
                // Narrower under water, so it stands like a table.
                for (int y = BED + 1; y <= SHORE; y++) {
                    double wide = y >= WATER ? ISLAND : 6 + 3 * Math.pow((y - BED) / (double) (WATER - BED), 3);
                    if (d > wide) continue;
                    s.set(x, y, z, y == SHORE ? (d > ISLAND - 1.1 ? Blocks.CUT_SANDSTONE : Blocks.SMOOTH_SANDSTONE).defaultBlockState() : Garden.ROCK.at(x, y, z, s.seed, 0));
                }
            }
        }
    }

    // ---- Ground and growth ---------------------------------------------------------------------

    private static void plots(Sculpt s, Land land) {
        for (Plot p : PLOTS) {
            int r = p.radius();
            for (int x = p.x() - r; x <= p.x() + r; x++) {
                for (int z = p.z() - r; z <= p.z() + r; z++) {
                    double d = Math.hypot(x - p.x(), z - p.z());
                    if (d > r + 0.3) continue;
                    // Worn at the edge into the grass around it.
                    if (d > r - 2.5 && r > 3 && s.roll(x, p.y(), z, 900) < (d - r + 2.5) / 2.8) continue;
                    s.set(x, p.y(), z, Garden.PLOT);
                }
            }
        }
        for (int[] l : new int[][] {{5, 108}, {-5, 97}, {6, 80}, {-5, 62}, {5, 48}, {-20, 70}, {-46, 63}, {-62, 46}, {-84, 30}, {-60, -9}, {-104, -42}, {-104, -58}, {-86, -72}, {-32, -108}, {8, -112},
                {58, -100}, {66, -74}, {100, -76}, {116, -58}, {62, -26}, {98, 20}, {66, 36}, {42, 50}, {28, 78}, {28, 28}, {-28, 28}, {-28, -29}, {29, -29}, {44, 4}, {-44, 4}}) {
            int[] at = beside(s, land, l[0], l[1]);
            if (at != null) Garden.lamp(s, at[0], at[1] + 1, at[2]);
        }
    }

    /** The nearest dry spot next to a road and not on it. */
    private static int[] beside(Sculpt s, Land land, int x, int z) {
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

    private static void growth(Sculpt s, Land land) {
        // One old cherry at the picnic lookout, and one above the shore: the trees you remember.
        old(s, land, -57, 116, 19, 13);
        old(s, land, 44, 46, 17, 11);
        old(s, land, -122, 20, 16, 11);
        // The same tree five times in a row: somebody made this more efficient (STORY §3).
        for (int i = 0; i < 5; i++) {
            int x = 22, z = 124 - i * 5, y = land.top(x, z);
            if (y == Land.NONE) continue;
            for (int h = 1; h <= 6; h++) s.set(x, y + h, z, Blocks.BIRCH_LOG);
            Block leaf = Blocks.BIRCH_LEAVES;
            BlockState still = leaf.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int h = 5; h <= 7; h++) if (s.v.isAir(x + dx, y + h, z + dz)) s.set(x + dx, y + h, z + dz, still);
        }
        for (int i = 0; i < 2600; i++) {
            int x = (int) (s.roll(i, 0, 0, 910) * HALF * 2) - HALF, z = (int) (s.roll(i, 0, 0, 911) * HALF * 2) - HALF, y = land.top(x, z);
            if (y == Land.NONE || land.water(x, z) != Land.NONE) continue;
            double k = s.roll(i, 0, 0, 912), grove = Noise.at(921, x / 25.0, 0, z / 25.0), road = land.toRoad(x, z);
            int relief = land.relief(x, z, 1);
            // Close to the lake it stays open: the view is the point.
            // And nothing stands between the way in and the tower.
            boolean open = Math.hypot(x, z) < 50 || z > 50 && Math.abs(x - (10 - (131 - z) * 0.122)) < 9 || z > 0 && Math.abs(x) < 9 || Math.hypot(x - 33, z + 68) < 24 || land.kept(x, z) > 0 || land.nearWater(x, z, 2);
            if (!open && relief <= 2 && clearOfPlots(x, z, 5) && s.v.isAir(x, y + 1, z) && s.v.isAir(x, y + 5, z)) {
                if (grove > 0.5 && road > 5 && apart(s, x, y, z, 4)) {
                    // Cherry in the west and low in the south, birch in the east and up high.
                    boolean cherry = Noise.at(922, x / 40.0, 0, z / 40.0) * 60 - 30 < -x * 0.5 + (y < 60 ? 12 : -14);
                    if (cherry) Garden.cherry(s, x, y + 1, z, 7 + (int) (k * 5), 4.5 + k * 2.5);
                    else Garden.birch(s, x, y + 1, z, 9 + (int) (k * 8));
                    continue;
                }
                if (k < 0.16) {
                    Garden.boulder(s, x, y, z, 1.3 + s.roll(i, 1, 0, 913) * 2.2);
                    continue;
                }
            }
            // Bushes gather at the feet and the rims of cliffs.
            if (land.kept(x, z) <= 0 && Math.hypot(x, z) > 42 && relief >= 1 && relief < 5 && land.relief(x, z, 4) > 6 && k < 0.7 && s.v.isAir(x, y + 1, z)) Garden.bush(s, x, y + 1, z, 1.3 + k * 1.6);
        }
        Garden.waterside(s, land, LAKE + 9);
        Garden.undergrowth(s, land);
    }

    private static void old(Sculpt s, Land land, int x, int z, int height, double spread) {
        Garden.cherry(s, x, land.top(x, z) + 1, z, height, spread);
    }

    private static boolean clearOfPlots(int x, int z, double room) {
        for (Plot p : PLOTS) if (Math.hypot(x - p.x(), z - p.z()) < p.radius() + room) return false;
        return true;
    }

    private static boolean apart(Sculpt s, int x, int y, int z, int r) {
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                for (int h = 1; h < 4; h++) {
                    BlockState there = s.v.at(x + dx, y + h, z + dz);
                    if (there.is(net.minecraft.tags.BlockTags.LOGS)) return false;
                }
            }
        }
        return true;
    }

    private static void cameras(Site site) {
        site.camera("entry", 10, 40.7, 131, -4, 74, -60).camera("hero", 40, 104, 150, -8, 62, -30).camera("above", 0, 190, 100, 0, 40, -14).camera("shore", 6, 60, 44, -14, 74, -66)
                .camera("lawn", -2, 48.7, 98, -2, 60, 30).camera("fall", 23, 59.5, -44, 38, 80, -96).camera("west", -30, 62, 24, -106, 74, -30).camera("playground", -84, 74, 28, -106, 72, -30)
                .camera("observatory", -66, 95, -70, -66, 110, -130).camera("view", -58, 97, -88, 30, 44, 60).camera("arch", 58, 92, -66, 34, 98, -104).camera("station", 60, 88, -72, 92, 92, -112)
                .camera("east", 40, 62, 10, 106, 78, -40).camera("harbour", -34, 66, 104, -78, 48, 74).camera("lookout", -36, 41, 112, -58, 46, 122).camera("greenhouse", 34, 56, 60, 90, 50, 74)
                .camera("tower", 6, 66, -22, -14, 96, -66).camera("spill", -112, 40, 146, -80, 34, 108).camera("monument", 0, 59, 21, 0, 61, 0).camera("island", -190, 70, 190, 0, 60, -20);
    }
}
