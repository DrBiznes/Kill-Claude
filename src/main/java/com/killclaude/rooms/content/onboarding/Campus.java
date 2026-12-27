package com.killclaude.rooms.content.onboarding;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;
import static com.killclaude.rooms.level.Site.turret;

import com.killclaude.director.LootRolls.Source;
import com.killclaude.physics.KinematicMover;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Onb;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Campus, Onboarding's open map (FIRST_PLAYABLE §2b): a high valley with the Host Tower in the
 * middle of it, watching. Two wings are buildings that stand here ({@link DropTower},
 * {@link Greenhouse}); two are lifts at the back of caves. Cliffs on three sides, a drop to the south.
 *
 * <p>Centre (0, 0); the valley floor is around block y 36.
 */
public final class Campus {
    private Campus() {}

    private static final int SIZE = 124, HOLE = Integer.MIN_VALUE;
    /** The tower's plaza, its middle floor and its crown: floor blocks. */
    static final int PLAZA = 38, MIDDLE = 70, CROWN = 119;

    /** A place the ground is levelled for: middle, radius, floor block. */
    private record Pad(int x, int z, int r, int y) {}

    /** Where the two wings that are buildings stand. */
    private static final int TOWER_X = 60, TOWER_Z = -52, TOWER_FLOOR = 37, DOME_X = 66, DOME_Z = 46, DOME_FLOOR = 36;
    private static final Pad[] PADS = {new Pad(0, 0, 31, PLAZA), new Pad(TOWER_X, TOWER_Z, 19, TOWER_FLOOR), new Pad(TOWER_X, TOWER_Z + 22, 11, TOWER_FLOOR),
            new Pad(DOME_X, DOME_Z, 30, DOME_FLOOR), new Pad(30, 46, 9, DOME_FLOOR), new Pad(8, -93, 9, 36), new Pad(20, -79, 10, 36), new Pad(-92, -42, 9, 32),
            new Pad(34, 98, 12, 40), new Pad(-24, 12, 6, 38), new Pad(-60, 12, 6, 38), new Pad(-60, -76, 10, 37), new Pad(-72, 44, 11, 37), new Pad(0, 74, 10, 37), new Pad(44, -84, 9, 36),
            new Pad(-34, -58, 6, 45), new Pad(94, 4, 6, 37)};

    /** The dry river, from the storm drain to the southern edge. */
    private static final double[][] RIVER = {{-100, -42}, {-74, -40}, {-50, -26}, {-42, 12}, {-36, 40}, {-22, 66}, {-18, 90}, {-16, 130}};

    private static int[] heights;

    public static Site build() {
        Site site = new Site("campus", new BlockPos(0, 64, 1024), 0xCA3905L);
        Sculpt s = site.sculpt;
        land(s);
        paths(s);
        growth(s);
        tower(site, s);
        DropTower.build(site, s, TOWER_X, TOWER_Z, TOWER_FLOOR);
        Greenhouse.build(site, s, DOME_X, DOME_Z, DOME_FLOOR);
        caves(site, s);
        entry(site, s);
        travel(site, s);
        camps(site, s);
        secrets(site, s);
        heights = null;
        site.pits.add(box(-140, -64, -140, 140, 19, 140));
        site.camera("hero", 20, 78, 112, 2, 72, 0).camera("entry", 35, 42.6, 101, 0, 74, 0).camera("plaza", 2, 42, 34, 0, 50, 0).camera("atrium", 2, 42, 14, 0, 41, -8)
                .camera("middle", 0, 74, 11, 0, 71, -5).camera("crown", 14, 125, 20, -2, 124, -14).camera("view", 21, 126, 10, 66, 40, 46).camera("north", 8, 52, -58, 14, 44, -100)
                .camera("river", -30, 40, 78, -44, 34, 8).camera("drain", -76, 38, -38, -100, 36, -43).camera("above", -96, 118, 70, 4, 44, -10);
        return site;
    }

    // ---- The land ------------------------------------------------------------------------------

    private static double river(double x, double z) {
        double best = 1e9;
        for (int i = 0; i + 1 < RIVER.length; i++) {
            double ax = RIVER[i][0], az = RIVER[i][1], bx = RIVER[i + 1][0] - ax, bz = RIVER[i + 1][1] - az;
            double t = Math.max(0, Math.min(1, ((x - ax) * bx + (z - az) * bz) / (bx * bx + bz * bz)));
            best = Math.min(best, Math.hypot(x - ax - bx * t, z - az - bz * t));
        }
        // A river is not a line on a map.
        return best + (Noise.at(61, x / 11, 0, z / 11) - 0.5) * 5;
    }

    /** A square with very round corners. */
    private static double reach(double x, double z) {
        return Math.pow(x * x * x * x + z * z * z * z, 0.25);
    }

    private static int compute(int x, int z) {
        double m = reach(x, z), edge = 100 + (Noise.fbm(62, x / 26.0, z / 26.0, 2) - 0.5) * 12;
        boolean south = z > 60 && Math.abs(x + 0) < 78;
        if (m > 118 + (Noise.at(63, x / 13.0, 0, z / 13.0) - 0.5) * 9) return HOLE;
        if (south && z > 103 + (Noise.at(64, x / 12.0, 0, 3) - 0.5) * 12) return HOLE;
        double h = 37 + (Noise.fbm(65, x / 44.0, z / 44.0, 3) - 0.5) * 17;
        double wall = Noise.step(edge, edge + 6, m);
        if (south) wall *= Noise.step(70, 86, Math.abs(x));
        // Cliffs go up in two steps with a ledge between.
        if (wall > 0) h += Math.min(1, wall * 2) * 17 + Noise.step(edge + 7, edge + 11, m) * (16 + Noise.fbm(66, x / 20.0, z / 20.0, 2) * 14) * (south ? wall : 1);
        double bed = Noise.step(15, 6, river(x, z)) * (1 - wall);
        h = Noise.lerp(bed, h, 29 + Noise.at(67, x / 6.0, 0, z / 6.0) * 1.6);
        for (Pad pad : PADS) {
            double t = Noise.step(pad.r + 9, pad.r, Math.hypot(x - pad.x, z - pad.z));
            if (t > 0) h = Noise.lerp(t, h, pad.y);
        }
        return (int) Math.round(h);
    }

    private static int height(int x, int z) {
        if (Math.abs(x) > SIZE || Math.abs(z) > SIZE) return HOLE;
        return heights[(x + SIZE) * (SIZE * 2 + 1) + z + SIZE];
    }

    /** The height a player stands at on the bare land. */
    private static int feet(int x, int z) {
        return height(x, z) + 1;
    }

    private static void land(Sculpt s) {
        int n = SIZE * 2 + 1;
        heights = new int[n * n];
        for (int x = -SIZE; x <= SIZE; x++) for (int z = -SIZE; z <= SIZE; z++) heights[(x + SIZE) * n + z + SIZE] = compute(x, z);
        Mix bed = Mix.patches(Blocks.GRAVEL, 4, Blocks.CALCITE, 3, Blocks.DIORITE, 3, Blocks.MOSS_BLOCK, 1);
        s.terrain(-SIZE, -SIZE, SIZE, SIZE, Campus::height, 5, (x, y, z, seed, depth) -> (river(x, z) < 8 ? bed : Onb.GROUND).at(x, y, z, seed, depth), Onb.SOIL, Onb.ROCK);
        // Where the land ends it is a mountain, not a carpet.
        for (int x = -SIZE; x <= SIZE; x++) {
            for (int z = -SIZE; z <= SIZE; z++) {
                int h = height(x, z);
                if (h == HOLE) continue;
                int near = 99;
                for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++) if (height(x + dx, z + dz) == HOLE) near = Math.min(near, Math.max(Math.abs(dx), Math.abs(dz)));
                if (near > 5) continue;
                int bottom = (int) (-14 + near * 3 + Noise.at(68, x / 5.0, 0, z / 5.0) * 26);
                for (int y = bottom; y < h; y++) if (s.v.get(x, y, z) == null) s.set(x, y, z, Onb.ROCK);
            }
        }
    }

    private static final double[][][] PATHS = {{{34, 98}, {26, 74}, {8, 52}, {0, 28}}, {{26, 12}, {30, 34}, {28, 46}}, {{24, -16}, {40, -36}, {TOWER_X - 14, TOWER_Z}}, {{4, -28}, {10, -60}, {8, -92}},
                {{-28, 6}, {-32, 12}}, {{-60, 12}, {-74, -12}, {-86, -36}}, {{40, -36}, {24, -70}, {20, -78}}, {{-28, -10}, {-34, -34}, {-58, -70}}, {{-60, 14}, {-70, 40}}, {{26, 74}, {4, 74}}};

    private static List<Sdf> tubes() {
        List<Sdf> out = new ArrayList<>();
        for (double[][] line : PATHS) {
            Vec3[] points = new Vec3[line.length];
            for (int i = 0; i < line.length; i++) points[i] = new Vec3(line[i][0], 0, line[i][1]);
            out.add(Sdf.tube(2.3, points));
        }
        return out;
    }

    private static void paths(Sculpt s) {
        for (Sdf tube : tubes()) {
            double[] b = tube.bounds();
            for (int x = (int) b[0] - 1; x <= b[3] + 1; x++) {
                for (int z = (int) b[2] - 1; z <= b[5] + 1; z++) {
                    int h = height(x, z);
                    if (h == HOLE || tube.at(x + 0.5, 0, z + 0.5) + (s.roll(x, 0, z, 9) - 0.5) * 1.2 > 0 || river(x, z) < 9) continue;
                    s.set(x, h, z, Onb.PATH);
                }
            }
        }
        for (int[] l : new int[][] {{30, 88}, {23, 70}, {11, 50}, {-4, 34}, {33, 30}, {34, -28}, {44, -46}, {4, -46}, {14, -62}, {4, -80}, {-70, -4}, {-80, -30}, {-44, -44}, {-64, 28}}) {
            if (height(l[0], l[1]) != HOLE) Onb.lamp(s, l[0], feet(l[0], l[1]), l[1]);
        }
    }

    private static boolean free(int x, int z, double room) {
        if (reach(x, z) > 95 || z > 92 || river(x, z) < 12) return false;
        for (Pad pad : PADS) if (Math.hypot(x - pad.x, z - pad.z) < pad.r + room) return false;
        return true;
    }

    private static void growth(Sculpt s) {
        List<Sdf> tubes = tubes();
        for (int i = 0; i < 330; i++) {
            int x = (int) (s.roll(i, 0, 0, 101) * 200) - 100, z = (int) (s.roll(i, 0, 0, 102) * 200) - 100;
            double grove = Noise.at(71, x / 24.0, 0, z / 24.0), k = s.roll(i, 0, 0, 103);
            if (!free(x, z, 3) || s.v.at(x, height(x, z), z).is(Blocks.POLISHED_ANDESITE)) continue;
            if (tubes.stream().anyMatch(t -> t.at(x, 0, z) < 4)) continue;
            if (grove > 0.52) {
                int tall = 5 + (int) (k * 6);
                Onb.tree(s, x, feet(x, z), z, tall, tall * 0.58);
            } else if (k < 0.3) {
                // Pale boulders, mossy on top.
                double r = 1.6 + s.roll(i, 1, 0, 104) * 2.6;
                int h = height(x, z);
                s.fill(Sdf.ellipsoid(x, h + r * 0.25, z, r * 1.25, r, r).rough(i, 2.5, 0.8), Onb.ROCK);
                s.paintTops(x - 6, h, z - 6, x + 6, h + 6, z + 6, 0.5, i, Onb.MOSS);
            }
        }
        Onb.plants(s, -110, 26, -110, 110, 56, 110, 0.55);
    }

    // ---- The Host Tower ------------------------------------------------------------------------

    private static double girth(double y) {
        double t = (y - PLAZA) / (CROWN - PLAZA);
        return 13 + 5.5 * Math.pow(1 - t, 3) + 5 * Noise.step(0.8, 1, t) - 2.5 * Noise.step(0.42, 0.72, t) * Noise.step(1, 0.82, t);
    }

    private static void tower(Site site, Sculpt s) {
        s.fill(Sdf.cylinder(0.5, 0.5, 30, PLAZA, PLAZA), Onb.FLOOR);
        s.fill(Sdf.cylinder(0.5, 0.5, 30, PLAZA, PLAZA).cut(Sdf.cylinder(0.5, 0.5, 28.8, PLAZA, PLAZA)), Onb.PANEL);
        s.carve(Sdf.cylinder(0.5, 0.5, 30, PLAZA + 1, PLAZA + 9));
        s.fill(Sdf.cylinder(0.5, 0.5, 24, PLAZA, PLAZA).cut(Sdf.cylinder(0.5, 0.5, 23, PLAZA, PLAZA)), Onb.METAL);

        // The shell: ten white fins with dark glass between, and a bright ring on every storey.
        Sdf skin = Sdf.lathe(0.5, 0.5, 20, PLAZA + 1, CROWN - 1, Campus::girth);
        Sdf inner = Sdf.lathe(0.5, 0.5, 20, PLAZA + 1, CROWN - 1, y -> girth(y) - 1.6);
        Halls.Ribs fins = Halls.round(0.5, 0.5, 10);
        s.fill(skin.cut(inner), (x, y, z, seed, depth) -> {
            int v = Math.floorMod(y - PLAZA, 16);
            // One clean white, unlike the smaller buildings: from across the valley patches turn to dirt.
            if (v == 0 || v == 15 || fins.at(x, z)) return Blocks.WHITE_CONCRETE.defaultBlockState();
            return v == 14 || v == 7 ? Blocks.GRAY_CONCRETE.defaultBlockState() : Blocks.GRAY_STAINED_GLASS.defaultBlockState();
        });
        s.carve(inner);
        // Fins stand proud of the glass and run up into the crown.
        for (int i = 0; i < 10; i++) {
            double a = i / 10.0 * Math.PI * 2;
            for (int y = PLAZA + 1; y < CROWN; y++) {
                double far = girth(y + 0.5) + 1.4 + (y < PLAZA + 9 ? (PLAZA + 9 - y) * 0.4 : 0);
                for (double r = girth(y + 0.5); r <= far; r += 0.5) {
                    for (double w = -0.7; w <= 0.7; w += 0.7) {
                        s.set((int) Math.floor(0.5 + Math.cos(a) * r - Math.sin(a) * w), y, (int) Math.floor(0.5 + Math.sin(a) * r + Math.cos(a) * w), Blocks.WHITE_CONCRETE);
                    }
                }
            }
        }
        // The face you see from the way in. It hangs on the south side, under the crown.
        s.box(-12, 85, 13, 12, 108, 15, Blocks.WHITE_CONCRETE);
        s.box(-11, 84, 13, 11, 84, 15, Onb.PANEL);
        Onb.face(s, 0, 86, 16, Direction.SOUTH, 11, 22, true);
        // Storeys nobody goes to, lit.
        for (int y : new int[] {PLAZA + 16, PLAZA + 48, PLAZA + 64}) {
            s.fill(Sdf.cylinder(0.5, 0.5, girth(y) - 1, y, y), Onb.ROOF);
            for (int i = 0; i < 8; i++) {
                double a = (i + 0.5) / 8 * Math.PI * 2;
                s.box((int) Math.floor(Math.cos(a) * 8), y - 1, (int) Math.floor(Math.sin(a) * 8), (int) Math.floor(Math.cos(a) * 8), y + 1, (int) Math.floor(Math.sin(a) * 8), Onb.LIGHT);
            }
        }

        atrium(site, s);
        middle(site, s);
        crown(site, s);
        site.onWool = (live, count) -> {
            if (count == 1) {
                live.openDoor("tower_lift");
                live.after(60, () -> live.start("ambush"));
            }
            if (count == 2) live.openDoor("crown_lift");
        };
        List<Site.Spawn> ring = List.of(ground(24, PLAZA + 1, 10), ground(-24, PLAZA + 1, 10), ground(10, PLAZA + 1, 24), ground(-10, PLAZA + 1, 24), ground(0, PLAZA + 1, 26), air(22, PLAZA + 2, 16),
                air(-22, PLAZA + 2, 16));
        site.fights.add(new Site.Fight("ambush", NEVER, List.of(), List.of(), ring, 12, 2, false, null, null));
    }

    /** The trigger of a fight that only code starts. */
    static final AABB NEVER = box(-999, 0, -999, -998, 1, -998);

    private static void atrium(Site site, Sculpt s) {
        int f = PLAZA + 1;
        s.fill(Sdf.cylinder(0.5, 0.5, 16, PLAZA, PLAZA), Onb.FLOOR);
        // Four tall ways in, with a canopy over each.
        for (Direction d : Direction.Plane.HORIZONTAL) {
            Direction r = d.getClockWise();
            for (int out = 12; out <= 24; out++) {
                for (int w = -3; w <= 3; w++) {
                    int x = d.getStepX() * out + r.getStepX() * w, z = d.getStepZ() * out + r.getStepZ() * w;
                    boolean jamb = Math.abs(w) == 3;
                    for (int h = 0; h < 7; h++) if (!jamb) s.set(x, f + h, z, Sculpt.AIR);
                    if (out >= 17 && out <= 22) s.set(x, f + 7, z, jamb ? Onb.PANEL : Onb.ROOF);
                }
            }
            s.set(d.getStepX() * 17, f + 7, d.getStepZ() * 17, Onb.LIGHT);
        }
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + i * Math.PI / 2;
            int x = (int) Math.floor(0.5 + Math.cos(a) * 11), z = (int) Math.floor(0.5 + Math.sin(a) * 11);
            Onb.planter(s, x - 1, f, z - 1, x + 1, z + 1);
        }
        s.fill(Sdf.torus(0.5, f + 11, 0.5, 9, 0.9), Mix.of(Onb.LIGHT));
        Plateau.monument(site, s, 0, f, 4);
        Halls.car(s, 0, -9, PLAZA, Direction.SOUTH);
        Halls.carDoor(site, s, "tower_lift", 0, -9, PLAZA, Direction.SOUTH);
        site.portals.add(new Site.Portal("tower_up", box(-2, f, -11, 2, f + 2, -7), false, "middle"));
        site.arrival("atrium", 1.5, f, -3.5, 90);
        site.shrine = new BlockPos(12, f + 1, 4);
        s.set(12, f, 4, Blocks.CHISELED_TUFF_BRICKS);
        s.set(12, f + 1, 4, Halls.shrine());
        s.sign(11, f, 6, Direction.WEST, "killclaude.sign.shrine", 3);
    }

    private static void middle(Site site, Sculpt s) {
        int f = MIDDLE + 1;
        s.fill(Sdf.cylinder(0.5, 0.5, girth(MIDDLE), MIDDLE - 1, MIDDLE), Onb.STEEL);
        s.fill(Sdf.cylinder(0.5, 0.5, girth(MIDDLE) - 1, MIDDLE, MIDDLE), Onb.FLOOR);
        s.fill(Sdf.cylinder(0.5, 0.5, girth(MIDDLE + 9), f + 9, f + 9), Halls.CEILING);
        // A balcony all round.
        Sdf ring = Sdf.cylinder(0.5, 0.5, 20, MIDDLE, MIDDLE).cut(Sdf.cylinder(0.5, 0.5, girth(MIDDLE) - 0.5, MIDDLE, MIDDLE));
        s.fill(ring, Onb.FLOOR);
        s.fill(Sdf.cone(0.5, 0.5, girth(MIDDLE) + 0.5, 19.5, MIDDLE - 5, MIDDLE - 1).cut(Sdf.cylinder(0.5, 0.5, girth(MIDDLE) - 0.5, MIDDLE - 5, MIDDLE - 1)), Onb.WALL);
        s.ringRail(0.5, 0.5, 20, f, Onb.PANE, a -> Math.abs(Math.sin(a * 2)) > 0.96);
        for (Direction d : new Direction[] {Direction.SOUTH, Direction.EAST, Direction.WEST}) {
            Direction r = d.getClockWise();
            for (int out = 10; out <= 16; out++) for (int w = -1; w <= 1; w++) for (int h = 0; h < 4; h++) s.set(d.getStepX() * out + r.getStepX() * w, f + h, d.getStepZ() * out + r.getStepZ() * w, Sculpt.AIR);
        }
        Halls.car(s, -6, -4, MIDDLE, Direction.SOUTH);
        site.portals.add(new Site.Portal("middle_down", box(-8, f, -6, -4, f + 2, -2), false, "atrium"));
        site.arrival("middle", -5.5, f, 3.5, 0);
        Halls.car(s, 6, -4, MIDDLE, Direction.SOUTH);
        Halls.carDoor(site, s, "crown_lift", 6, -4, MIDDLE, Direction.SOUTH);
        site.portals.add(new Site.Portal("middle_up", box(4, f, -6, 8, f + 2, -2), false, "crown"));
        s.fill(Sdf.cylinder(0.5, 6.5, 2.4, MIDDLE, MIDDLE), Onb.PANEL);
        s.set(0, f, 6, Blocks.CHISELED_QUARTZ_BLOCK);
        s.set(0, f + 1, 6, Sculpt.facing(Blocks.ENDER_CHEST, Direction.NORTH));
        site.bigChest = new BlockPos(0, f + 1, 6);
    }

    private static void crown(Site site, Sculpt s) {
        int f = CROWN + 1;
        s.fill(Sdf.cone(0.5, 0.5, girth(CROWN), 24, CROWN - 6, CROWN - 1), Onb.WALL);
        s.fill(Sdf.cylinder(0.5, 0.5, 25, CROWN - 1, CROWN), Onb.PANEL);
        s.fill(Sdf.cylinder(0.5, 0.5, 24, CROWN, CROWN), Onb.FLOOR);
        s.fill(Sdf.cylinder(0.5, 0.5, 13, CROWN, CROWN).cut(Sdf.cylinder(0.5, 0.5, 12, CROWN, CROWN)), Mix.of(Blocks.GRAY_CONCRETE));
        s.fill(Sdf.cylinder(0.5, 0.5, 3, CROWN, CROWN), Mix.of(Onb.LIGHT));
        // A parapet with glass on it: a push does not end the exam.
        s.fill(Sdf.cylinder(0.5, 0.5, 25, f, f).cut(Sdf.cylinder(0.5, 0.5, 24, f, f)), Onb.BASE);
        s.fill(Sdf.cylinder(0.5, 0.5, 25, f + 1, f + 2).cut(Sdf.cylinder(0.5, 0.5, 24, f + 1, f + 2)), Onb.GLASS);
        // The screen, on two pylons, over the north side. It is what you see from everywhere.
        for (int side = -1; side <= 1; side += 2) s.box(side * 13 - 1, f, -17, side * 13 + 1, f + 24, -16, Onb.WALL);
        s.box(-17, f + 7, -17, 17, f + 25, -16, Onb.WALL);
        Onb.face(s, 0, f + 8, -15, Direction.SOUTH, 16, 17, true);
        s.box(-15, f + 26, -17, 15, f + 26, -16, Onb.PANEL);
        for (int x : new int[] {-10, 10}) for (int y = 27; y < 34; y++) s.set(x, f + y, -17, y == 33 ? Blocks.LIGHTNING_ROD : Blocks.IRON_BARS);
        Halls.car(s, 0, -19, CROWN, Direction.SOUTH);
        site.portals.add(new Site.Portal("crown_down", box(-2, f, -21, 2, f + 2, -17), false, "middle"));
        site.arrival("crown", 0.5, f, -12.5, 0);
        // Low cover, and two raised decks for whoever likes height.
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 6 + i / 6.0 * Math.PI * 2;
            if (Math.sin(a) < -0.9) continue;
            for (double k = -0.14; k <= 0.14; k += 0.03) {
                int x = (int) Math.floor(0.5 + Math.cos(a + k) * 14), z = (int) Math.floor(0.5 + Math.sin(a + k) * 14);
                s.box(x, f, z, x, i % 2 == 0 ? f + 1 : f, z, Onb.BASE);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            s.fill(Sdf.cylinder(side * 19 + 0.5, 3.5, 3.6, f, f + 2), Onb.WALL);
            s.fill(Sdf.cylinder(side * 19 + 0.5, 3.5, 3.6, f + 2, f + 2), Onb.FLOOR);
            s.box(side * 15, f, 3, side * 15 + 1, f, 4, Onb.BASE);
        }
        site.examTrigger = box(-22, f, -9, 22, f + 10, 23);
        site.examSpawns.addAll(List.of(ground(16, f, 14), ground(-16, f, 14), ground(8, f, 20), ground(-8, f, 20), ground(0, f, 21), ground(19, f + 3, 3), ground(-19, f + 3, 3), ground(17, f, -8),
                ground(-17, f, -8), air(12, f + 1, 17), air(-12, f + 1, 17), air(14, f + 1, -11), air(-14, f + 1, -11), turret(19, f + 3, 4), turret(-19, f + 3, 4)));
    }

    // ---- Wings behind lifts --------------------------------------------------------------------

    private static void caves(Site site, Sculpt s) {
        Mix floor = Mix.patches(Blocks.STONE, 3, Blocks.MOSS_BLOCK, 3, Blocks.ANDESITE, 2);
        // The Freight Shaft, in the north cliff.
        Halls.hall(s, Sdf.ellipsoid(8.5, 37, -109.5, 11, 10, 9).cut(Sdf.box(-20, 20, -130, 40, 36, -80)).rough(8, 4, 0.9), Onb.ROCK, floor, Onb.ROCK);
        mouth(s, 8, -104, -94, 36, 5, 7);
        s.fill(Sdf.cylinder(8.5, -109.5, 8, 36, 36), Onb.FLOOR);
        Plateau.lift(site, s, 8, -110, 36, Direction.SOUTH, "freight");
        site.arrival("gate_freight", 8.5, 37, -95.5, 0);
        site.labels.put("gate_freight", new Vec3(8.5, 47.5, -95));
        for (int z = -103; z <= -94; z += 3) {
            // Timbers, and rails that go nowhere now.
            for (int side = -1; side <= 1; side += 2) s.box(8 + side * 5, 37, z, 8 + side * 5, 42, z, Blocks.STRIPPED_SPRUCE_WOOD);
            s.box(3, 43, z, 13, 43, z, Blocks.STRIPPED_SPRUCE_WOOD);
            s.set(8, 42, z, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        }

        // The Storm Drain, a round concrete outfall in the west cliff.
        Halls.hall(s, Sdf.cylinder(-111.5, -41.5, 8.6, 33, 42), 33, Halls.round(-111.5, -41.5, 10));
        Sdf pipe = Sdf.capsule(new Vec3(-106, 36.5, -41.5), new Vec3(-93, 36.5, -41.5), 5);
        s.fill(pipe.grow(1.3).and(Sdf.box(-105, 25, -60, -94, 50, -20)), Onb.STEEL);
        s.fill(pipe.grow(2).and(Sdf.box(-95, 25, -60, -94, 50, -20)), Onb.PANEL);
        s.carve(pipe.and(Sdf.box(-108, 33, -60, -90, 50, -20)));
        s.box(-105, 32, -44, -92, 32, -40, Onb.STEEL);
        s.box(-105, 32, -42, -90, 32, -41, Blocks.MOSS_BLOCK);
        Plateau.lift(site, s, -112, -42, 32, Direction.EAST, "drain");
        site.arrival("gate_drain", -94.5, 33, -41.5, -90);
        site.labels.put("gate_drain", new Vec3(-91, 44, -41.5));
        for (int x : new int[] {-103, -97}) s.set(x, 41, -42, Onb.LIGHT);
    }

    /** A squared passage through a cliff that runs north. */
    private static void mouth(Sculpt s, int x, int z0, int z1, int floor, int half, int high) {
        Halls.hall(s, Sdf.box(x - half, floor + 1, z0, x + half, floor + high, z1), Onb.ROCK, Onb.PATH, Onb.ROCK);
        s.box(x - half, floor, z0, x + half, floor, z1, Onb.PATH);
        // The skin closes the end; open it again.
        s.clear(x - half, floor + 1, z1 + 1, x + half, floor + high, z1 + 4);
    }

    private static void entry(Site site, Sculpt s) {
        int x = 34, z = 98, f = 41;
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 11, f - 1, f - 1), Onb.FLOOR);
        s.fill(Sdf.cylinder(x + 0.5, z + 0.5, 11, f - 1, f - 1).cut(Sdf.cylinder(x + 0.5, z + 0.5, 10, f - 1, f - 1)), Onb.METAL);
        s.fill(Sdf.cone(x + 0.5, z + 0.5, 6, 10.5, f - 7, f - 2), Onb.PANEL);
        s.carve(Sdf.cylinder(x + 0.5, z + 0.5, 11, f, f + 7));
        s.ringRail(x + 0.5, z + 0.5, 11, f, Onb.RAIL, a -> Math.sin(a) < 0.1);
        s.set(x, f - 1, z, Onb.LIGHT);
        site.arrival("in", x + 0.5, f, z + 2.5, 160);
        StartingPedestals.place(site, s, x - 7, f, z + 3, 7);
        s.sign(x + 3, f, z - 7, Direction.SOUTH, "killclaude.sign.campus", 4);
    }

    private static void travel(Site site, Sculpt s) {
        // A gust from the pad by the entry to the foot of the plaza.
        gust(site, s, 24, feet(24, 86), 86, new Vec3(6.5, PLAZA + 1, 27.5), 14);
        // Two lines down from the balcony.
        zip(site, s, new BlockPos(14, MIDDLE + 1, 14), new Vec3(30.5, DOME_FLOOR + 1, 38.5));
        zip(site, s, new BlockPos(14, MIDDLE + 1, -13), new Vec3(TOWER_X - 16.5, TOWER_FLOOR + 1, TOWER_Z + 4.5));
        // The ferry over the riverbed.
        for (int[] dock : new int[][] {{-30, -26}, {-59, -54}}) {
            s.box(dock[0], 38, 9, dock[1], 38, 15, Onb.FLOOR);
            s.box(dock[0], 37, 9, dock[1], 37, 15, Onb.PANEL);
            for (int x = dock[0]; x <= dock[1]; x += 4) for (int z : new int[] {9, 15}) for (int y = 36; y > 24 && s.v.isOpen(x, y, z); y--) s.set(x, y, z, Onb.STEEL);
            s.clear(dock[0], 39, 9, dock[1], 43, 15);
        }
        s.clear(-53, 37, 9, -31, 43, 15);
        Halls.shuttle(site, s, "ferry", -35, 10, -31, 14, 39, Direction.WEST, 18, 4, 3);
    }

    static void gust(Site site, Sculpt s, int x, int feet, int z, Vec3 to, double over) {
        s.box(x - 1, feet - 1, z - 1, x + 1, feet - 1, z + 1, Blocks.GRAY_CONCRETE);
        s.box(x, feet - 1, z, x, feet - 1, z, Blocks.CHISELED_TUFF);
        s.clear(x - 1, feet, z - 1, x + 1, feet + 6, z + 1);
        site.launches.add(new Site.Launch(box(x - 1, feet, z - 1, x + 1, feet, z + 1), Plateau.launch(new Vec3(x + 0.5, feet, z + 0.5), to, over)));
        site.route(x, feet, z, (int) Math.floor(to.x), (int) to.y, (int) Math.floor(to.z));
    }

    /** A line from a post at {@code post} down to {@code to}: use the post and you ride. */
    private static void zip(Site site, Sculpt s, BlockPos post, Vec3 to) {
        int x = post.getX(), y = post.getY(), z = post.getZ();
        s.set(x, y, z, Blocks.LODESTONE);
        s.box(x, y + 1, z, x, y + 3, z, Blocks.IRON_BARS);
        s.set(x, y + 4, z, Blocks.QUARTZ_BRICKS);
        int ex = (int) Math.floor(to.x), ey = (int) to.y, ez = (int) Math.floor(to.z);
        s.box(ex + 1, ey, ez, ex + 1, ey + 3, ez, Blocks.IRON_BARS);
        s.set(ex + 1, ey + 4, ez, Blocks.QUARTZ_BRICKS);
        s.cable(new Vec3(x + 0.5, y + 3.5, z + 0.5), new Vec3(to.x, to.y + 3.5, to.z), 0, Blocks.CHAIN.defaultBlockState().setValue(net.minecraft.world.level.block.ChainBlock.AXIS, Math.abs(to.x - x) > Math.abs(to.z - z) ? Direction.Axis.X : Direction.Axis.Z));
        site.zips.add(new Site.Zip(post, new Vec3(x + 0.5, y + 0.6, z + 0.5), to));
        site.route(x, y, z, ex, ey, ez);
    }

    // ---- Camps and finds -----------------------------------------------------------------------

    private static void poiFight(Site site, String id, int x, int z, int feet, List<Site.Spawn> spawns, int budget, int waves, boolean elite) {
        site.fights.add(new Site.Fight(id, box(x - 9, feet - 2, z - 9, x + 9, feet + 5, z + 9), List.of(), List.of(), spawns, budget, waves, elite, id, null));
    }

    private static void camp(Site site, Sculpt s, String id, int x, int z, int feet, int budget, int waves, boolean elite) {
        site.pois.add(id);
        List<Site.Spawn> spawns = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            double a = i / 6.0 * Math.PI * 2 + 0.3;
            int sx = (int) Math.round(x + Math.cos(a) * 7), sz = (int) Math.round(z + Math.sin(a) * 7), top = s.top(sx, sz, feet + 4, feet - 8);
            if (top == HOLE) continue;
            if (i % 3 == 2) {
                int y = top + 5;
                while (!s.v.isOpen(sx, y, sz) || !s.v.isOpen(sx, y + 1, sz)) y++;
                spawns.add(air(sx, y, sz));
            }
            else {
                s.clear(sx, top + 1, sz, sx, top + 3, sz);
                spawns.add(ground(sx, top + 1, sz));
            }
        }
        spawns.add(turret(x + 3, feet, z + 3));
        s.clear(x + 3, feet, z + 3, x + 3, feet + 2, z + 3);
        poiFight(site, id, x, z, feet, spawns, budget, waves, elite);
        s.clear(x, feet, z, x, feet + 1, z);
        site.chests.add(new Site.Chest(id, new BlockPos(x, feet, z), Direction.SOUTH, Source.CHEST, elite ? 2 : 1, id, id));
    }

    private static void camps(Site site, Sculpt s) {
        // A field lab that lost to the grove.
        int f = 38;
        s.fill(Sdf.cylinder(-59.5, -75.5, 6, 37, 37), Onb.FLOOR);
        Halls.tank(s, -66, -78, f, 6, 0);
        Halls.tank(s, -61, -83, f, 6, 2);
        Halls.tank(s, -54, -80, f, 6, 1);
        Onb.desk(s, -57, f, -70, Direction.NORTH);
        camp(site, s, "camp_grove", -60, -76, f, 9, 2, false);

        // Ruins: the first lab, before they got the money.
        s.fill(Sdf.cylinder(-71.5, 44.5, 8, 37, 37), Onb.PATH);
        for (int i = 0; i < 9; i++) {
            if (i == 2 || i == 6) continue;
            double a = i / 9.0 * Math.PI * 2;
            int x = (int) Math.floor(-71.5 + Math.cos(a) * 9.5), z = (int) Math.floor(44.5 + Math.sin(a) * 9.5), tall = 2 + (int) (s.roll(i, 0, 0, 111) * 7);
            s.box(x, f, z, x + 1, f + tall, z + 1, Onb.WALL);
            s.box(x, f + tall, z, x + 1, f + tall, z, Onb.MOSS);
        }
        Onb.rubble(s, -72, 44, 12, 44, 34, 0.35);
        camp(site, s, "camp_ruins", -72, 44, f, 12, 2, true);

        // Containers waiting for a crane that moves one of them.
        container(s, 40, 37, -92, true);
        container(s, 48, 37, -88, false);
        container(s, 40, 37, -78, true);
        container(s, 41, 40, -91, true);
        camp(site, s, "camp_yard", 44, -84, 37, 10, 2, false);

        // A picnic, abandoned on the way in.
        for (int[] t : new int[][] {{-5, 70}, {4, 78}, {-4, 79}}) {
            s.box(t[0], f, t[1], t[0] + 2, f, t[1], Sculpt.slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
            s.box(t[0], f, t[1] - 1, t[0] + 2, f, t[1] - 1, Sculpt.stairs(Blocks.SMOOTH_QUARTZ_STAIRS, Direction.SOUTH, false));
        }
        camp(site, s, "camp_picnic", 0, 74, f, 7, 1, false);

        // In the riverbed, where the drain washed things out.
        int bx = -39, bz = 34, bed = feet(bx, bz);
        Halls.pipe(s, new Vec3(-46, bed + 0.5, 28), new Vec3(-34, bed + 0.5, 26), 1.5);
        Onb.rubble(s, bx, bz, 10, bed + 3, bed - 3, 0.4);
        camp(site, s, "camp_river", bx, bz, bed, 9, 2, false);

        // The mast on the hill: no fight, just a climb.
        site.pois.add("mast");
        s.box(-36, 45, -60, -33, 45, -57, Onb.FLOOR);
        for (int y = 46; y < 66; y++) for (int[] c : new int[][] {{-36, -60}, {-33, -60}, {-36, -57}, {-33, -57}}) s.set(c[0], y, c[1], y % 5 == 0 ? Blocks.QUARTZ_BRICKS : Blocks.IRON_BARS);
        int[][] steps = {{-38, -58, 47}, {-35, -62, 49}, {-31, -59, 51}, {-34, -55, 53}, {-38, -58, 55}};
        for (int[] p : steps) s.box(p[0] - 1, p[2], p[1] - 1, p[0], p[2], p[1], Onb.METAL);
        s.box(-36, 57, -60, -33, 57, -57, Onb.FLOOR);
        for (int y = 66; y < 74; y++) s.set(-35, y, -59, y == 73 ? Blocks.LIGHTNING_ROD : Blocks.IRON_BARS);
        s.box(-36, 65, -60, -33, 65, -57, Onb.PANEL);
        site.chests.add(new Site.Chest("mast", new BlockPos(-34, 58, -59), Direction.SOUTH, Source.CHEST, 1, null, "mast"));

        crane(site, s);
    }

    private static void container(Sculpt s, int x, int y, int z, boolean alongX) {
        int lx = alongX ? 6 : 2, lz = alongX ? 2 : 6;
        s.box(x, y, z, x + lx, y + 2, z + lz, (bx, by, bz, seed, depth) -> {
            boolean corner = (bx == x || bx == x + lx) && (bz == z || bz == z + lz);
            return corner ? Blocks.GRAY_CONCRETE.defaultBlockState() : Math.floorMod(bx + bz, 2) == 0 ? Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState() : Blocks.WHITE_TERRACOTTA.defaultBlockState();
        });
    }

    /** The freight crane, which still lifts one container to a shelf in the cliff and back. Ride it. */
    private static void crane(Site site, Sculpt s) {
        int mx = 30, mz = -82, top = 80;
        s.box(mx - 2, 36, mz - 2, mx + 3, 38, mz + 3, Onb.STEEL);
        for (int y = 39; y <= top; y++) {
            for (int[] c : new int[][] {{0, 0}, {1, 0}, {0, 1}, {1, 1}}) {
                int x = mx - 1 + c[0] * 3, z = mz - 1 + c[1] * 3;
                s.set(x, y, z, Onb.METAL);
            }
            if (y % 4 == 0) for (int i = 0; i < 4; i++) {
                s.set(mx - 1 + i, y, mz - 1, Blocks.IRON_BARS);
                s.set(mx - 1 + i, y, mz + 2, Blocks.IRON_BARS);
                s.set(mx - 1, y, mz - 1 + i, Blocks.IRON_BARS);
                s.set(mx + 2, y, mz - 1 + i, Blocks.IRON_BARS);
            }
        }
        // The arm, over the yard and out over the shelf.
        for (int side = 0; side <= 1; side++) s.fill(Sdf.box(2, top + 1, mz - 1 + side * 3, 48, top + 1, mz - 1 + side * 3), Onb.METAL);
        for (int x = 2; x <= 48; x++) {
            s.set(x, top + 4, mz + 1, Blocks.IRON_BARS);
            if (x % 4 == 0) s.box(x, top + 1, mz - 1, x, top + 1, mz + 2, Onb.METAL);
            if (x % 4 == 0) s.box(x, top + 2, mz + 1, x, top + 3, mz + 1, Blocks.IRON_BARS);
        }
        s.box(43, top - 2, mz - 1, 48, top + 2, mz + 2, Onb.PANEL);
        s.box(mx - 2, top + 1, mz - 2, mx + 3, top + 5, mz + 3, Onb.WALL);
        s.box(mx - 2, top + 3, mz - 2, mx + 3, top + 3, mz + 3, Blocks.TINTED_GLASS);

        site.pois.add("crane");
        s.clear(15, 37, -99, 25, 62, -72);
        container(s, 18, 37, -83, false);
        s.box(18, 39, -83, 20, 39, -77, Onb.DECK);
        s.box(22, 37, -80, 23, 37, -79, Blocks.LIGHT_GRAY_CONCRETE);
        site.body(new Site.Body("container", new BlockPos(18, 37, -83), new BlockPos(20, 39, -77), 100,
                KinematicMover.shuttle(new Vec3(0, 0.05, 0), new Vec3(0, 18, -14), 4, 4), null, null));
        Halls.hall(s, Sdf.ellipsoid(19.5, 58, -104, 8, 6, 7).cut(Sdf.box(0, 40, -130, 40, 57, -80)), Onb.ROCK, Onb.MOSS, Onb.ROCK);
        s.box(14, 55, -103, 24, 57, -99, Onb.ROCK);
        s.box(14, 57, -103, 24, 57, -99, Onb.FLOOR);
        s.clear(15, 58, -104, 23, 62, -93);
        site.link(19, 40, -80, 19, 58, -94);
        site.chests.add(new Site.Chest("crane", new BlockPos(19, 58, -107), Direction.SOUTH, Source.CHEST, 2, null, "crane"));
    }

    private static void secrets(Site site, Sculpt s) {
        // Behind the vines in the east cliff.
        site.pois.add("vines");
        Halls.hall(s, Sdf.ellipsoid(109, 38, 4.5, 7, 6, 7).cut(Sdf.box(90, 20, -20, 130, 37, 30)), Onb.ROCK, Onb.MOSS, Onb.ROCK);
        Halls.hall(s, Sdf.box(97, 38, 3, 105, 41, 6), Onb.ROCK, Onb.MOSS, Onb.ROCK);
        s.box(97, 37, 3, 105, 37, 6, Onb.MOSS);
        s.clear(93, 38, 3, 96, 40, 6);
        s.set(109, 42, 4, Onb.LIGHT);
        site.chests.add(new Site.Chest("vines", new BlockPos(112, 38, 4), Direction.WEST, Source.HIDDEN_CHEST, 2, null, "vines"));
        Onb.drips(s, 97, 38, 3, 114, 46, 9, 0.35);
        // On the plaza side of the riverbank, inside the old culvert.
        site.pois.add("culvert");
        int f = feet(-42, -14);
        Halls.hall(s, Sdf.box(-31, f, -16, -24, f + 3, -12), Onb.STEEL, Onb.STEEL, Onb.STEEL);
        s.clear(-38, f, -15, -30, f + 2, -13);
        s.set(-25, f + 3, -14, Onb.LIGHT);
        site.chests.add(new Site.Chest("culvert", new BlockPos(-24, f, -14), Direction.WEST, Source.HIDDEN_CHEST, 1, null, "culvert"));
    }

    static net.minecraft.world.level.block.state.BlockState ladder(Direction faces) {
        return Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, faces);
    }
}
