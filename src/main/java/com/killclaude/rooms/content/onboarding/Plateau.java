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
import com.killclaude.rooms.style.Onb;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * The Plateau, Onboarding's hub map (FIRST_PLAYABLE §2a). The big idea: the lab is cut open. A shaft
 * runs down the middle of a rock too high to leave, and through the glass you stand on you see the lab
 * floors stacked in it, down to the ring where the final exam will be.
 *
 * <p>Centre (0, 0); ground is block y 72, so feet are at 73. Clouds are far below.
 */
public final class Plateau {
    private Plateau() {}

    static final int TOP = 72, FEET = 73;
    private static final int ARENA = 47;
    private static final double SHAFT = 15.5, HALL = 27;

    public static Site build() {
        Site site = new Site("plateau", new BlockPos(0, 64, 0), 0x91A7EA0L);
        Sculpt s = site.sculpt;
        mesa(s);
        shaft(s);
        surface(s);
        centre(site, s);
        lifts(site, s);
        buildings(site, s);
        entry(site, s);
        chestLedge(site, s);
        secrets(site, s);
        Onb.plants(s, -70, TOP - 4, -96, 70, TOP + 2, 70, 0.75);
        exam(site, s);
        finds(site, s);

        // The slot the bridge leaves empty.
        site.pits.add(box(-3, TOP - 2, -60, 2, TOP - 1, -46));
        // Off the edge and below the lowest ledge.
        site.pits.add(box(-130, -80, -130, 130, 36, 130));
        // The cliffs have ledges. Nobody climbs back from them, so they count as off the edge too; the middle is the exam hall.
        site.pits.add(box(-130, 37, -130, 130, 60, -37));
        site.pits.add(box(-130, 37, 37, 130, 60, 130));
        site.pits.add(box(-130, 37, -36, -37, 60, 36));
        site.pits.add(box(37, 37, -36, 130, 60, 36));
        site.camera("hero", 40, 100, 62, -4, 66, -8).camera("entry", 0, 75.6, 50, 0, 74, 0).camera("monument", 0, 76, 24, 0, 72, 0)
                .camera("down", 9, 80, 9, 1, 50, 1).camera("arena", 20, 52, 14, -4, 52, -4).camera("ledge", 7, 78, -46, 0, 74, -80)
                .camera("lift", 6, 76, -8, 22, 75, 0).camera("lab", 14, 76, 34, 36, 76, 22).camera("cliff", 96, 60, 30, 0, 56, 0);
        return site;
    }

    private static double rim(double angle) {
        return 57 + (Noise.at(11, Math.cos(angle) * 2.4 + 9, 0, Math.sin(angle) * 2.4 + 9) - 0.5) * 16
                + (Noise.at(12, Math.cos(angle) * 6 + 30, 0, Math.sin(angle) * 6 + 30) - 0.5) * 6;
    }

    private static void mesa(Sculpt s) {
        // A tall mesa: undercut near the top, flaring at the foot, and only a skin of it is real.
        Sdf rock = Sdf.of(new double[] {-88, -40, -88, 88, TOP + 1, 88}, (x, y, z) -> {
            double a = Math.atan2(z, x), t = (TOP - y) / 112.0;
            double r = rim(a) * (1 - 0.13 * Noise.step(0, 0.14, t) + 0.05 * Noise.step(0.14, 0.4, t) + 0.28 * t * t);
            double ledges = (Noise.at(21, Math.cos(a) * 4 + 7, y / 9.0, Math.sin(a) * 4 + 7) - 0.5) * 9;
            // Vertical flutes, the way tall cliffs weather.
            double flute = (Noise.at(22, Math.cos(a) * 11 + 40, y / 40.0, Math.sin(a) * 11 + 40) - 0.5) * 5 * Noise.step(0, 0.1, t);
            double edge = t < 0.02 ? 0 : ledges + flute;
            return Math.max(Math.hypot(x, z) - r - edge, Math.max(y - TOP - 1, -40 - y));
        });
        Sdf core = Sdf.of(rock.bounds(), (x, y, z) -> Math.max(rock.at(x, y, z) + 7, y - (TOP - 9)));
        s.fill(rock.cut(core), Onb.ROCK);
    }

    private static void shaft(Sculpt s) {
        // The rock around the shaft and the exam hall under it, then the space itself.
        s.fill(Sdf.cylinder(0, 0, HALL + 7, ARENA - 6, TOP - 1), Onb.ROCK);
        Sdf hall = Sdf.lathe(0, 0, HALL + 1, ARENA + 1, ARENA + 17, y -> {
            double t = (y - ARENA - 1) / 17;
            return t < 0.55 ? HALL : Math.max(SHAFT, HALL - (HALL - SHAFT) * Math.pow((t - 0.55) / 0.45, 2));
        });
        s.carve(hall);
        s.carve(Sdf.cylinder(0, 0, SHAFT, ARENA + 1, TOP - 1));
        // Lining of the shaft: bands of white and dark with lab windows cut into it.
        for (int y = ARENA + 17; y < TOP; y++) {
            int v = y - (ARENA + 17);
            int yy = y;
            Mix mix = v % 8 == 0 ? Onb.BASE : v % 8 == 7 ? Onb.PANEL : Onb.WALL;
            s.fill(Sdf.cylinder(0, 0, SHAFT + 2, y, y).cut(Sdf.cylinder(0, 0, SHAFT, y, y)), (x, py, z, seed, depth) -> {
                double a = Math.atan2(z + 0.5, x + 0.5);
                double k = (a / (Math.PI * 2) + 1) * 12;
                double off = Math.abs(k - Math.round(k));
                // Twelve bays; in each a lit window onto a lab.
                if ((yy - (ARENA + 17)) % 8 >= 2 && (yy - (ARENA + 17)) % 8 <= 5 && off < 0.33) return Blocks.LIGHT_GRAY_STAINED_GLASS.defaultBlockState();
                return mix.at(x, py, z, seed, depth);
            });
        }
        // The labs behind the glass: one ring of rooms per floor, lit, furnished, out of reach.
        for (int f = 0; f < 1; f++) {
            int y = ARENA + 18 + f * 8;
            Sdf ring = Sdf.cylinder(0, 0, SHAFT + 7, y, y + 5).cut(Sdf.cylinder(0, 0, SHAFT + 2, y, y + 5));
            s.carve(ring);
            s.fill(Sdf.cylinder(0, 0, SHAFT + 7, y - 1, y - 1).cut(Sdf.cylinder(0, 0, SHAFT + 2, y - 1, y - 1)), Onb.FLOOR);
            for (int i = 0; i < 12; i++) {
                double a = (i + 0.5) / 12 * Math.PI * 2;
                for (double r = SHAFT + 2; r < SHAFT + 7; r += 0.5) for (int h = 0; h < 6; h++) s.set((int) Math.floor(Math.cos(a) * r), y + h, (int) Math.floor(Math.sin(a) * r), Onb.WALL);
                double b = i / 12.0 * Math.PI * 2;
                int lx = (int) Math.floor(Math.cos(b) * (SHAFT + 5)), lz = (int) Math.floor(Math.sin(b) * (SHAFT + 5));
                s.set(lx, y + 5, lz, Onb.LIGHT);
                s.set(lx, y, lz, i % 3 == 0 ? Blocks.BREWING_STAND : i % 3 == 1 ? Blocks.FLOWERING_AZALEA : Blocks.ENCHANTING_TABLE);
            }
        }
    }

    private static void surface(Sculpt s) {
        // Low swells of ground towards the rim; the middle stays level.
        for (int x = -66; x <= 66; x++) {
            for (int z = -66; z <= 66; z++) {
                double d = Math.hypot(x, z), edge = rim(Math.atan2(z, x));
                if (d > edge - 1 || d < SHAFT + 2) continue;
                double swell = Noise.fbm(31, x / 17.0, z / 17.0, 3) * 5.5 - 2.4;
                int up = (int) Math.round(Math.max(0, swell) * Noise.step(27, 42, d) * Noise.step(edge, edge - 9, d) * (Math.abs(x) < 6 && z > 0 ? 0 : 1));
                for (int i = 1; i <= up; i++) s.set(x, TOP + i, z, i == up ? Onb.GROUND : Onb.SOIL);
                if (up == 0) s.set(x, TOP, z, Onb.GROUND);
                s.set(x, TOP - 1, z, Onb.SOIL);
            }
        }
    }

    /** Clears a flat place to build on. */
    private static void level(Sculpt s, Sdf plan, Mix floor) {
        double[] b = plan.bounds();
        s.carve(Sdf.of(new double[] {b[0], TOP + 1, b[2], b[3], TOP + 7, b[5]}, (x, y, z) -> plan.at(x, TOP + 0.5, z)));
        s.fill(plan, floor);
    }

    private static void centre(Site site, Sculpt s) {
        // A broad ring of lab floor round the shaft, a dark kerb, and the glass.
        level(s, Sdf.cylinder(0, 0, 25, TOP, TOP), Onb.FLOOR);
        s.fill(Sdf.cylinder(0, 0, 25, TOP, TOP).cut(Sdf.cylinder(0, 0, 24, TOP, TOP)), Onb.PANEL);
        s.fill(Sdf.cylinder(0, 0, SHAFT + 2, TOP, TOP).cut(Sdf.cylinder(0, 0, SHAFT, TOP, TOP)), Onb.PANEL);
        s.fill(Sdf.cylinder(0, 0, SHAFT, TOP, TOP), Onb.GLASS);
        // The pillar the monument stands on goes all the way down.
        s.fill(Sdf.lathe(0, 0, 9, ARENA + 1, TOP, y -> 3.2 + 2.6 * Math.pow((y - ARENA) / (double) (TOP - ARENA), 5) + 1.6 * Math.pow(1 - (y - ARENA) / (double) (TOP - ARENA), 6)),
                (x, y, z, seed, depth) -> y % 6 == 0 ? Onb.LIGHT : Math.floorMod(y, 6) == 3 ? Onb.PANEL.at(x, y, z, seed, depth) : Onb.WALL.at(x, y, z, seed, depth));
        s.fill(Sdf.cylinder(0, 0, 6, TOP, TOP), Onb.FLOOR);
        s.fill(Sdf.cylinder(0, 0, 6, TOP, TOP).cut(Sdf.cylinder(0, 0, 5, TOP, TOP)), Onb.PANEL);
        // Three bridges cross the glass, towards the three lifts; the way in from the south makes a fourth.
        s.box(-15, TOP, -2, -6, TOP, 1, Onb.FLOOR);
        s.box(5, TOP, -2, 14, TOP, 1, Onb.FLOOR);
        s.box(-2, TOP, -15, 1, TOP, -6, Onb.FLOOR);
        s.box(-2, TOP, 5, 1, TOP, 14, Onb.FLOOR);
        monument(site, s, 0, 0);

        // Second wool: the glass goes, all but the bridges.
        site.stage("open_floor", o -> {
            Sdf hole = Sdf.cylinder(0, 0, SHAFT, TOP, TOP).cut(Sdf.cylinder(0, 0, 6.6, TOP, TOP));
            for (int x = -16; x <= 16; x++) {
                for (int z = -16; z <= 16; z++) {
                    if (hole.at(x + 0.5, TOP + 0.5, z + 0.5) <= 0 && s.v.at(x, TOP, z).is(Blocks.GLASS)) o.set(x, TOP, z, Sculpt.AIR);
                }
            }
        });
    }

    /** A white back with three sockets and a plinth in front of each, facing south. */
    static void monument(Site site, Sculpt s, int cx, int cz) {
        monument(site, s, cx, FEET, cz);
    }

    static void monument(Site site, Sculpt s, int cx, int feet, int cz) {
        for (int i = -1; i <= 1; i++) {
            int x = cx + i * 3;
            s.box(x - 1, feet, cz - 4, x, feet + 4 + (i == 0 ? 2 : 0), cz - 3, Onb.WALL);
            s.box(x - 1, feet, cz - 3, x, feet, cz - 2, Onb.BASE);
            BlockPos socket = new BlockPos(x, feet + 1, cz - 3);
            s.set(x, feet + 1, cz - 3, Blocks.LIGHT_GRAY_STAINED_GLASS);
            s.set(x - 1, feet + 1, cz - 3, Blocks.QUARTZ_PILLAR);
            s.set(x, feet + 2, cz - 3, Blocks.CHISELED_QUARTZ_BLOCK);
            s.set(x, feet + 3 + (i == 0 ? 2 : 0), cz - 3, Onb.LIGHT);
            site.monument.add(socket);
        }
        s.box(cx - 5, feet, cz - 4, cx - 5, feet + 1, cz - 3, Onb.PANEL);
        s.box(cx + 4, feet, cz - 4, cx + 4, feet + 1, cz - 3, Onb.PANEL);
        s.sign(cx - 2, feet, cz + 3, Direction.SOUTH, "killclaude.sign.monument", 4);
    }

    private static void lifts(Site site, Sculpt s) {
        int[][] at = {{-22, 0}, {0, -22}, {22, 0}};
        Direction[] faces = {Direction.EAST, Direction.SOUTH, Direction.WEST};
        String[] slots = {"west", "north", "east"};
        for (int i = 0; i < 3; i++) lift(site, s, at[i][0], at[i][1], TOP, faces[i], slots[i]);
    }

    /** A round glass car under a white cap: how every sealed wing is reached. */
    static void lift(Site site, Sculpt s, int cx, int cz, int floor, Direction faces, String slot) {
        int f = floor + 1;
        com.killclaude.rooms.style.Halls.car(s, cx, cz, floor, faces);
        s.fill(Sdf.cylinder(cx + 0.5, cz + 0.5, 3.4, f + 6, f + 6), Onb.PANEL);
        for (int y = 7; y < 11; y++) s.set(cx, f + y, cz, Blocks.IRON_BARS);
        s.set(cx, f + 11, cz, Blocks.LIGHTNING_ROD);
        com.killclaude.rooms.style.Halls.carDoor(site, s, "gate_" + slot, cx, cz, floor, faces);
        site.slots.add(slot);
        site.portals.add(new Site.Portal("gate_" + slot, box(cx - 2, f, cz - 2, cx + 2, f + 2, cz + 2), true, "wing:" + slot));
        site.arrival("gate_" + slot, cx + 0.5 + faces.getStepX() * 7, f, cz + 0.5 + faces.getStepZ() * 7, faces.toYRot());
        site.labels.put("gate_" + slot, new Vec3(cx + 0.5 + faces.getStepX() * 5.2, f + 4.6, cz + 0.5 + faces.getStepZ() * 5.2));
    }

    private static void buildings(Site site, Sculpt s) {
        // The main lab, east: two floors, the shrine inside, its roof a way to a hidden barrel.
        level(s, Sdf.slabRound(29, TOP, 9, 50, TOP, 33, 6), Onb.FLOOR);
        Onb.lab(s, 31, 11, 48, 31, FEET, 2, 6, 5);
        Onb.doorFrame(s, 31, FEET, 19, Direction.WEST, 4, 4, 1);
        s.box(33, FEET + 5, 13, 46, FEET + 5, 29, Onb.FLOOR);
        s.clear(41, FEET + 5, 14, 45, FEET + 5, 22);
        s.flight(41, FEET, 16, Direction.SOUTH, 3, 6, Blocks.SMOOTH_QUARTZ_STAIRS, Onb.WALL);
        s.clear(38, FEET + 6, 22, 44, FEET + 9, 26);
        Onb.desk(s, 37, FEET, 29, Direction.NORTH);
        Onb.desk(s, 34, FEET + 6, 14, Direction.SOUTH);
        Onb.planter(s, 34, FEET + 6, 26, 37, 29);
        Onb.roofGear(s, 34, 14, 43, 26, FEET + 13);
        // Reroll Shrine: something the lab clearly did not build.
        s.fill(Sdf.cylinder(38, 21, 3, FEET - 1, FEET - 1), Mix.of(Blocks.CHISELED_QUARTZ_BLOCK));
        s.set(37, FEET, 20, Blocks.CHISELED_TUFF_BRICKS);
        site.shrine = new BlockPos(37, FEET + 1, 20);
        s.set(37, FEET + 1, 20, com.killclaude.rooms.style.Halls.shrine());
        s.sign(35, FEET, 21, Direction.WEST, "killclaude.sign.shrine", 3);

        // The dome, west: a specimen house with one tree in it.
        level(s, Sdf.cylinder(-39, 19, 14, TOP, TOP), Onb.PATH);
        s.fill(Sdf.sphere(-39, TOP, 19, 12.5).cut(Sdf.box(-60, 0, 0, -20, TOP, 40)).shell(1.2), (x, y, z, seed, depth) -> {
            double a = Math.atan2(z - 19, x + 39) / (Math.PI / 6);
            boolean rib = Math.abs(a - Math.round(a)) < 0.09 || y == TOP + 6;
            return y <= TOP + 1 ? Onb.BASE.at(x, y, z, seed, depth) : rib ? Blocks.QUARTZ_BLOCK.defaultBlockState() : Blocks.GLASS.defaultBlockState();
        });
        s.carve(Sdf.sphere(-39, TOP, 19, 11.3).cut(Sdf.box(-60, 0, 0, -20, TOP, 40)));
        s.fill(Sdf.cylinder(-39, 19, 10, TOP, TOP), Onb.GROUND);
        s.box(-31, TOP, 17, -25, TOP, 20, Onb.PATH);
        Onb.doorFrame(s, -27, FEET, 20, Direction.EAST, 4, 4, 2);
        Onb.tree(s, -40, FEET, 19, 7, 4.5);

        // A half-buried store, north-west, whose roof is a step up to the rim.
        level(s, Sdf.slabRound(-46, TOP, -30, -28, TOP, -16, 4), Onb.PATH);
        Onb.lab(s, -44, -28, -31, -18, FEET, 1, 6, 4);
        Onb.doorFrame(s, -36, FEET, -18, Direction.SOUTH, 4, 4, 1);
        Onb.desk(s, -40, FEET, -26, Direction.SOUTH);
        Onb.roofGear(s, -42, -26, -36, -21, FEET + 7);

        // Paths between them all, worn into the moss.
        path(s, new Vec3(0, 0, 52), new Vec3(0, 0, 24), 2.6);
        path(s, new Vec3(23, 0, 10), new Vec3(31, 0, 20), 2.2);
        path(s, new Vec3(-23, 0, 10), new Vec3(-28, 0, 19), 2.2);
        path(s, new Vec3(-20, 0, -13), new Vec3(-34, 0, -17), 2.2);
        path(s, new Vec3(17, 0, -18), new Vec3(14, 0, -34), 2.2);
        path(s, new Vec3(14, 0, -34), new Vec3(1, 0, -47), 2.2);

        int[][] trees = {{17, 43, 6}, {-50, -4, 7}, {36, -14, 8}, {27, -36, 6}, {-22, -38, 7}, {48, 2, 5}, {-30, 40, 5}, {30, 42, 6}};
        for (int[] t : trees) {
            int y = s.top(t[0], t[1], TOP + 9, TOP - 2);
            Onb.tree(s, t[0], y + 1, t[1], t[2], t[2] * 0.62);
        }
        int[][] lamps = {{-4, 30}, {3, 30}, {-4, 42}, {3, 42}, {18, -19}, {-19, -19}, {19, 18}, {-20, 18}, {9, -42}};
        for (int[] l : lamps) Onb.lamp(s, l[0], s.top(l[0], l[1], TOP + 5, TOP - 2) + 1, l[1]);
    }

    /** Shrines, and spots for the chests you spend Tokens on. */
    private static void finds(Site site, Sculpt s) {
        Finds.combat(site, s, "first", -17, 38, FEET, 8, Direction.EAST);
        Finds.mountain(site, s, "mountain", 11, 33, FEET, Direction.WEST);
        Finds.chest(site, s, "lawn", -7, 38, FEET, Direction.EAST, Site.Reach.PLAIN);
        Finds.chest(site, s, "path", -6, 29, FEET, Direction.EAST, Site.Reach.PLAIN);
        Finds.chest(site, s, "bend", -25, 28, FEET, Direction.EAST, Site.Reach.PLAIN);
        Finds.chest(site, s, "east", 27, 4, FEET, Direction.WEST, Site.Reach.PLAIN);
        Finds.chest(site, s, "north", 11, -40, FEET, Direction.SOUTH, Site.Reach.PLAIN);
        Finds.chest(site, s, "dome", -46, 19, FEET, Direction.EAST, Site.Reach.DETOUR);
        Finds.chest(site, s, "store", -33, -25, FEET, Direction.WEST, Site.Reach.DETOUR);
        Finds.chest(site, s, "lab", 34, 18, FEET, Direction.EAST, Site.Reach.DETOUR);
        site.lootChest("upstairs", 35, FEET + 6, 23, Direction.EAST, Site.Reach.DETOUR);
    }

    private static void path(Sculpt s, Vec3 a, Vec3 b, double r) {
        Sdf line = Sdf.capsule(new Vec3(a.x, 0, a.z), new Vec3(b.x, 0, b.z), r);
        double[] box = line.bounds();
        for (int x = (int) box[0]; x <= box[3]; x++) {
            for (int z = (int) box[2]; z <= box[5]; z++) {
                if (line.at(x + 0.5, 0, z + 0.5) + (s.roll(x, 0, z, 9) - 0.5) * 1.1 > 0) continue;
                int y = s.top(x, z, TOP + 6, TOP - 2);
                if (y == Integer.MIN_VALUE) continue;
                var there = s.v.at(x, y, z);
                if (there.is(Blocks.MOSS_BLOCK) || there.is(Blocks.GRASS_BLOCK)) s.set(x, y, z, Onb.PATH);
            }
        }
    }

    private static void entry(Site site, Sculpt s) {
        // The landing pad you arrive on, half off the edge, with the starting pedestals round it.
        s.fill(Sdf.cone(0, 50, 5, 10, TOP - 5, TOP - 1), Onb.PANEL);
        level(s, Sdf.cylinder(0, 50, 10.5, TOP, TOP), Onb.FLOOR);
        s.fill(Sdf.cylinder(0, 50, 10.5, TOP, TOP).cut(Sdf.cylinder(0, 50, 9.5, TOP, TOP)), Onb.METAL);
        s.fill(Sdf.cylinder(0, 50, 5.4, TOP, TOP).cut(Sdf.cylinder(0, 50, 4.4, TOP, TOP)), Mix.of(Blocks.LIGHT_GRAY_CONCRETE));
        s.ringRail(0, 50, 10.5, FEET, Onb.RAIL, a -> Math.sin(a) < -0.55);
        s.set(-1, TOP, 49, Onb.LIGHT);
        site.arrival("in", 0, FEET, 51, 180);
        StartingPedestals.place(site, s, -7, FEET, 52, 7);
        s.sign(3, FEET, 43, Direction.SOUTH, "killclaude.sign.plateau", 4);
    }

    private static void chestLedge(Site site, Sculpt s) {
        // A stack of rock standing off the north edge. The first wool slides the bridge out to it.
        Sdf stack = Sdf.lathe(0, -79, 14, -30, TOP, y -> {
            double t = (TOP + 1 - y) / 102;
            return 10.5 - 4.5 * Noise.step(0, 0.16, t) + 8 * t;
        }).rough(77, 6, 2.4);
        s.fill(stack, Onb.ROCK);
        s.fill(Sdf.cylinder(0, -79, 9.5, TOP, TOP), Onb.GROUND);
        s.fill(Sdf.cylinder(0, -79, 5, TOP, TOP), Onb.FLOOR);
        s.carve(Sdf.cylinder(0, -79, 12, TOP + 1, TOP + 8));
        // Four fins hold a ring of light over the chest.
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + i * Math.PI / 2;
            for (int h = 0; h < 7; h++) {
                double r = 6.4 - 0.12 * h * h * 0.5;
                s.box((int) Math.floor(Math.cos(a) * r), FEET + h, (int) Math.floor(-79 + Math.sin(a) * r), (int) Math.floor(Math.cos(a) * r), FEET + h, (int) Math.floor(-79 + Math.sin(a) * r), Onb.WALL);
            }
        }
        s.fill(Sdf.torus(0, FEET + 6.5, -79, 3.6, 0.8), Mix.of(Onb.LIGHT));
        s.set(0, FEET, -80, Blocks.CHISELED_QUARTZ_BLOCK);
        s.set(0, FEET + 1, -80, Sculpt.facing(Blocks.ENDER_CHEST, Direction.SOUTH));
        site.bigChest = new BlockPos(0, FEET + 1, -80);

        // The abutment on this side, and the slot the bridge sleeps in: under the abutment's floor.
        s.fill(Sdf.box(-5, TOP - 6, -58, 4, TOP, -40), Onb.ROCK);
        level(s, Sdf.box(-4, TOP, -58, 3, TOP, -44), Onb.FLOOR);
        s.clear(-3, TOP, -60, 2, TOP, -59);
        for (int x : new int[] {-5, 4}) s.box(x, FEET, -58, x, FEET + 2, -57, Onb.PANEL);
        s.set(-5, FEET + 3, -58, Onb.LIGHT);
        s.set(4, FEET + 3, -58, Onb.LIGHT);
        s.clear(-3, TOP - 2, -59, 2, TOP - 1, -46);
        // Six wide, thirteen long. It comes out under the floor, then lifts the last block to meet it.
        s.box(-2, TOP - 1, -58, 1, TOP - 1, -46, (x, y, z, seed, depth) -> x == -2 || x == 1 ? Blocks.WAXED_EXPOSED_CUT_COPPER.defaultBlockState() : Blocks.WAXED_CUT_COPPER.defaultBlockState());
        site.body(new Site.Body("bridge", new BlockPos(-2, TOP - 1, -58), new BlockPos(1, TOP - 1, -46), 100, KinematicMover.hold(), null, null));
        site.laterPaths.put("bridge", BRIDGE);
        // A notch in the stack's near edge, where it comes to rest.
        s.clear(-3, TOP - 1, -72, 2, TOP + 3, -59);
        site.link(0, FEET, -58, 0, FEET, -73);
    }

    /** Slides out 13.5 blocks, then rises one. */
    private static final KinematicMover.Path BRIDGE = new KinematicMover.Path() {
        @Override
        public Vec3 offset(double t) {
            double out = Noise.step(0, 5, t) * -13.2, up = Noise.step(5, 6.5, t);
            return new Vec3(0, up, out);
        }

        @Override
        public double topSpeed() {
            return 5;
        }
    };

    private static void secrets(Site site, Sculpt s) {
        // A cave mouth under the landing pad: drop to the ledge, and there is a room.
        s.fill(Sdf.ellipsoid(16, TOP - 10, 54, 11, 6, 9).rough(5, 4, 1.5), Onb.ROCK);
        s.carve(Sdf.ellipsoid(17, TOP - 6, 53, 7, 4, 6));
        s.box(12, TOP - 10, 48, 22, TOP - 10, 58, Onb.MOSS);
        s.carve(Sdf.box(14, TOP - 9, 57, 19, TOP + 2, 66));
        s.fill(Sdf.box(13, TOP - 11, 57, 20, TOP - 10, 63), Onb.ROCK);
        site.lootChest("under", 17, TOP - 9, 48, Direction.SOUTH, Site.Reach.HIDDEN);
        s.set(14, TOP - 9, 50, Blocks.LANTERN);
        // The way back up: a gust out of the rock.
        s.box(18, TOP - 10, 60, 19, TOP - 10, 61, Blocks.CHISELED_TUFF);
        site.launches.add(new Site.Launch(box(18, TOP - 9, 60, 19, TOP - 9, 61), launch(new Vec3(19, TOP - 9, 61), new Vec3(16, FEET, 46), 5)));
        site.route(18, TOP - 9, 60, 16, s.top(16, 46, TOP + 8, TOP - 2) + 1, 46);
        // On the main lab's roof, behind the vents.
        site.lootChest("roof", 46, FEET + 13, 28, Direction.WEST, Site.Reach.HIDDEN);
        s.box(49, FEET, 27, 50, FEET + 1, 29, Onb.PANEL);
        s.box(49, FEET, 23, 50, FEET + 3, 25, Onb.PANEL);
        s.box(49, FEET, 19, 51, FEET + 5, 21, Onb.PANEL);
        s.box(49, FEET, 15, 50, FEET + 7, 17, Onb.PANEL);
        s.box(49, FEET + 9, 11, 50, FEET + 9, 13, Onb.PANEL);
        s.box(45, FEET + 11, 7, 47, FEET + 11, 9, Onb.PANEL);
    }

    /** The first push that carries a player from a to b and {@code over} blocks above the higher of the two, with vanilla's air drag. */
    public static Vec3 launch(Vec3 a, Vec3 b, double over) {
        double apex = Math.max(a.y, b.y) + over, vy = 0.4;
        int ticks = 0;
        for (; vy < 6; vy += 0.02) {
            double y = a.y, v = vy, top = y;
            ticks = 0;
            while (ticks < 400) {
                y += v;
                v = (v - 0.08) * 0.98;
                ticks++;
                top = Math.max(top, y);
                if (v < 0 && y <= b.y) break;
            }
            if (top >= apex) break;
        }
        // Air drag leaves 0.91 of the speed each tick.
        double reach = (1 - Math.pow(0.91, ticks)) / 0.09;
        return new Vec3((b.x - a.x) / reach, vy, (b.z - a.z) / reach);
    }

    private static void exam(Site site, Sculpt s) {
        s.fill(Sdf.cylinder(0, 0, HALL + 1, ARENA, ARENA), Onb.FLOOR);
        s.fill(Sdf.cylinder(0, 0, HALL + 1, ARENA, ARENA).cut(Sdf.cylinder(0, 0, HALL - 1.5, ARENA, ARENA)), Onb.PANEL);
        s.fill(Sdf.cylinder(0, 0, 13, ARENA, ARENA).cut(Sdf.cylinder(0, 0, 12, ARENA, ARENA)), Mix.of(Blocks.LIGHT_GRAY_CONCRETE));
        // Wall base, lights and watching windows round the hall.
        s.fill(Sdf.cylinder(0, 0, HALL + 1.2, ARENA + 1, ARENA + 2).cut(Sdf.cylinder(0, 0, HALL, ARENA + 1, ARENA + 2)), Onb.BASE);
        for (int i = 0; i < 16; i++) {
            double a = i / 16.0 * Math.PI * 2;
            int x = (int) Math.floor(Math.cos(a) * (HALL + 0.4)), z = (int) Math.floor(Math.sin(a) * (HALL + 0.4));
            if (i % 2 == 0) s.box(x, ARENA + 3, z, x, ARENA + 6, z, Onb.LIGHT);
        }
        Onb.observationWindow(s, 0, ARENA + 6, -(int) HALL - 1, Direction.SOUTH);
        // Low cover that never blocks the view of the floor: eight curved white walls and two raised decks.
        for (int i = 0; i < 6; i++) {
            double a = Math.PI / 6 + i / 6.0 * Math.PI * 2;
            for (double k = -0.13; k <= 0.13; k += 0.02) {
                int x = (int) Math.floor(Math.cos(a + k) * 18), z = (int) Math.floor(Math.sin(a + k) * 18);
                s.set(x, ARENA + 1, z, Onb.BASE);
                if (i % 2 == 0) s.set(x, ARENA + 2, z, Onb.WALL);
            }
        }
        for (int side = -1; side <= 1; side += 2) {
            s.fill(Sdf.cylinder(side * 22, 0, 4.2, ARENA + 1, ARENA + 3), Onb.WALL);
            s.fill(Sdf.cylinder(side * 22, 0, 4.2, ARENA + 3, ARENA + 3), Onb.FLOOR);
            s.box(side * 17, ARENA + 1, -1, side * 18, ARENA + 1, 0, Onb.BASE);
        }
        for (int i = 0; i < 10; i++) {
            double a = (i + 0.5) / 10 * Math.PI * 2;
            site.examSpawns.add(ground((int) Math.round(Math.cos(a) * 22 * (i % 5 == 0 || i % 5 == 4 ? 0.9 : 1)), ARENA + 1 + (Math.abs(Math.sin(a)) < 0.2 ? 3 : 0), (int) Math.round(Math.sin(a) * 22)));
        }
        site.examSpawns.add(air(12, ARENA + 1, 15));
        site.examSpawns.add(air(-13, ARENA + 1, 15));
        site.examSpawns.add(air(12, ARENA + 1, -16));
        site.examSpawns.add(air(-13, ARENA + 1, -16));
        site.examSpawns.add(turret(22, ARENA + 4, 0));
        site.examSpawns.add(turret(-22, ARENA + 4, 0));
        site.examTrigger = box(-27, ARENA + 1, -27, 27, ARENA + 10, 27);
        site.examFloor = new Site.ExamFloor(new Vec3(0.5, ARENA + 1, 0.5), 20, false, null);
        // The monument's pillar draws up its foot, so the middle of the floor is free for the fight.
        site.stage("pillar_up", o -> o.fill(Sdf.cylinder(0, 0, 5.5, ARENA + 1, ARENA + 11), Mix.of(Blocks.AIR)));
        site.onExamStart = live -> {
            live.stage("pillar_up");
            live.sound(new BlockPos(0, ARENA + 8, 0), net.minecraft.sounds.SoundEvents.PISTON_CONTRACT, 3f, 0.5f);
        };
        // Down by mistake: a gust back up beside the south bridge.
        s.box(-1, ARENA, 22, 0, ARENA, 23, Blocks.CHISELED_TUFF);

        List<Site.Spawn> ring = List.of(ground(18, FEET, 12), ground(-18, FEET, 12), ground(12, FEET, 19), ground(-13, FEET, 19), ground(17, FEET, -13), ground(-17, FEET, -13),
                air(20, FEET, 8), air(-20, FEET, -8));
        site.fights.add(new Site.Fight("ambush", box(-999, 0, -999, -998, 1, -998), List.of(), List.of(), ring, 12, 2, false, null, null));
        site.onWool = (live, count) -> {
            if (count == 1) {
                live.drive("bridge", BRIDGE);
                live.after(60, () -> live.start("ambush"));
            }
            if (count == 2) live.stage("open_floor");
        };
    }
}
