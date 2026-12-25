package com.killclaude.rooms.content.onboarding;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;
import static com.killclaude.rooms.level.Site.turret;

import com.killclaude.director.LootRolls.Source;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Onb;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

/**
 * Containment, the combat wing (FIRST_PLAYABLE §3): a pit of Tokens, a pillar hall with a Spinner in the
 * middle, two floors with Cursors on the upper one, then the test chamber. It winds up and back until
 * the chamber stands over the lobby you came in by.
 */
public final class Containment {
    private Containment() {}

    public static Site build() {
        Site site = new Site("containment", new BlockPos(1024, 112, 384), 0x70C2E1L);
        Sculpt s = site.sculpt;
        Halls.lobby(site, s, 0, 0, 1, Direction.SOUTH, "killclaude.sign.containment");
        pit(site, s);
        pillars(site, s);
        floors(site, s);
        chamber(site, s);
        gallery(s);
        // Ways between.
        Halls.corridor(s, 0, 9, 0, 19, 1);
        Halls.gate(site, s, "pit_in", 0, 1, 14, Direction.SOUTH, false);
        Halls.corridor(s, 21, 34, 25, 34, 1);
        Halls.gate(site, s, "pit_out", 24, 1, 34, Direction.WEST, true);
        Halls.corridor(s, 43, 34, 48, 34, 1);
        Halls.gate(site, s, "pillars_in", 45, 1, 34, Direction.EAST, false);
        climb(s);
        Halls.gate(site, s, "pillars_out", 66, 1, 12, Direction.SOUTH, true);
        Halls.gate(site, s, "floors_in", 66, 7, 0, Direction.NORTH, false);
        Halls.corridor(s, 30, -22, 50, -22, 13);
        Halls.gate(site, s, "floors_out", 45, 13, -22, Direction.EAST, true);
        Halls.gate(site, s, "chamber_in", 36, 13, -22, Direction.WEST, false);
        s.depth = 0.7f;
        Halls.woolRoom(site, s, "containment", -30, -22, 13, Direction.EAST);
        Halls.corridor(s, -20, -22, -10, -22, 13);
        Halls.gate(site, s, "chamber_out", -15, 13, -22, Direction.EAST, true);
        site.camera("lobby", 3, 4, 7, -2, 3, -8).camera("pit", -16, 7, 26, 5, -1, 38).camera("gallery", 26, 4, 34, 44, 3, 34).camera("pillars", 50, 9, 20, 70, 1, 38)
                .camera("floors", 80, 16, -8, 58, 8, -28).camera("chamber", 27, 20, -10, 5, 14, -28).camera("wool", -21, 17, -17, -32, 14, -23);
        return site;
    }

    private static void pit(Site site, Sculpt s) {
        s.depth = 0.12f;
        Sdf hall = Sdf.of(new double[] {-22, 1, 17, 23, 14, 52}, (x, y, z) -> {
            double a = (x - 0.5) / 22, b = (z - 34.5) / 17;
            return Math.max((Math.sqrt(a * a + b * b) - 1) * 17, Math.max(1 - y, y - 14));
        });
        Halls.hall(s, hall, 1, Halls.round(0.5, 34.5, 18));
        Sdf pit = Sdf.of(new double[] {-14, -3, 23, 15, 1, 46}, (x, y, z) -> {
            double a = (x - 0.5) / 14, b = (z - 34.5) / 10.5;
            return Math.max((Math.sqrt(a * a + b * b) - 1) * 10.5, Math.max(-3 - y, y - 1));
        });
        s.fill(pit.grow(1.6).and(Sdf.box(-30, -6, 0, 30, 0, 60)), Onb.PANEL);
        s.carve(pit);
        s.fill(Sdf.of(new double[] {-14, -4, 23, 15, -3, 46}, (x, y, z) -> Math.max(pit.at(x, -2.5, z), y + 3)), Onb.FLOOR);
        s.fill(Sdf.cylinder(0.5, 34.5, 3.2, -4, -4), Mix.of(Onb.LIGHT));
        // The lip: METAL, so the edge reads from across the room.
        s.fill(Sdf.of(new double[] {-17, 0, 20, 18, 1, 49}, (x, y, z) -> Math.max(y - 1, Math.max(pit.at(x, 0.5, z) - 1.2, -pit.at(x, 0.5, z)))), Onb.METAL);
        s.flight(-1, -3, 27, Direction.NORTH, 3, 4, Blocks.SMOOTH_QUARTZ_STAIRS, Onb.WALL);
        s.flight(11, -3, 33, Direction.EAST, 3, 4, Blocks.SMOOTH_QUARTZ_STAIRS, Onb.WALL);
        List<Site.Spawn> spawns = List.of(ground(-8, -3, 34), ground(-6, -3, 38), ground(6, -3, 38), ground(0, -3, 40), ground(5, -3, 30), ground(-6, -3, 30), ground(0, -3, 35));
        site.fights.add(new Site.Fight("pit", box(-20, -3, 21, 20, 5, 50), Halls.ids("pit_in"), Halls.ids("pit_out"), spawns, 7, 2, false, null, null));
        site.chest("pit", -18, 1, 34, Direction.EAST, Source.CHEST, 1, "pit");
        Onb.observationWindow(s, 0, 7, 52, Direction.NORTH);
        s.fill(Sdf.torus(0.5, 11, 34.5, 7, 0.9), Mix.of(Onb.LIGHT));
        for (int[] c : new int[][] {{-6, 30}, {7, 30}, {-6, 39}, {7, 39}}) s.box(c[0], 12, c[1], c[0], 14, c[1], Blocks.CHAIN);
    }

    private static void gallery(Sculpt s) {
        s.depth = 0.25f;
        Halls.hall(s, Sdf.box(25, 1, 28, 43, 7, 40), 1, Halls.STRAIGHT);
        for (int i = 0; i < 3; i++) {
            Halls.tank(s, 28 + i * 6, 29, 1, 6, i % 3);
            Halls.tank(s, 28 + i * 6, 39, 1, 6, (i + 2) % 3);
        }
    }

    private static void pillars(Site site, Sculpt s) {
        s.depth = 0.35f;
        Halls.hall(s, Sdf.slabRound(47, 1, 15, 85, 13, 53, 7), 1, Halls.STRAIGHT);
        for (int i = 0; i < 8; i++) {
            double a = (i + 0.5) / 8 * Math.PI * 2;
            int x = (int) Math.floor(66 + Math.cos(a) * 12), z = (int) Math.floor(34 + Math.sin(a) * 12);
            s.fill(Sdf.lathe(x + 0.5, z + 0.5, 4, 1, 13, y -> 1.7 + 1.8 * Math.pow(Math.abs(y - 7.5) / 6.5, 5)),
                    (bx, y, bz, seed, depth) -> y == 7 ? Onb.LIGHT : (y % 6 == 3 ? Onb.PANEL : Onb.WALL).at(bx, y, bz, seed, depth));
        }
        s.fill(Sdf.cylinder(66.5, 34.5, 4.5, 1, 1), Onb.PANEL);
        s.fill(Sdf.cylinder(66.5, 34.5, 3.4, 2, 2), Onb.METAL);
        Onb.planter(s, 49, 1, 48, 54, 51);
        Onb.planter(s, 78, 1, 17, 83, 20);
        Onb.tree(s, 81, 2, 49, 6, 3.4);
        s.fill(Sdf.cylinder(81.5, 49.5, 2.6, 0, 1), Onb.MOSS);
        List<Site.Spawn> spawns = new ArrayList<>(List.of(turret(66, 3, 34), turret(66, 1, 20), ground(78, 1, 34), ground(76, 1, 44), ground(56, 1, 44), ground(66, 1, 48), ground(56, 1, 24), ground(77, 1, 25),
                air(66, 7, 44), air(76, 7, 34)));
        site.fights.add(new Site.Fight("pillars", box(51, 1, 18, 82, 6, 50), Halls.ids("pillars_in"), Halls.ids("pillars_out"), spawns, 14, 2, false, null, null));
        site.chest("pillars", 82, 1, 34, Direction.WEST, Source.CHEST, 1, "pillars");
    }

    private static void climb(Sculpt s) {
        s.depth = 0.45f;
        Halls.hall(s, Sdf.box(64, 1, -5, 68, 12, 16), 1, Halls.STRAIGHT);
        s.box(64, 0, 10, 68, 0, 16, Onb.FLOOR);
        s.box(64, 0, -5, 68, 5, 3, Onb.WALL);
        s.box(64, 6, -5, 68, 6, 3, Onb.FLOOR);
        s.flight(64, 1, 9, Direction.NORTH, 5, 6, Blocks.SMOOTH_QUARTZ_STAIRS, Onb.WALL);
    }

    private static void floors(Site site, Sculpt s) {
        s.depth = 0.55f;
        Sdf hall = Sdf.slabRound(48, 7, -38, 84, 24, -4, 6);
        Halls.hall(s, hall, 7, Halls.STRAIGHT);
        // The upper floor runs round three sides; the south one is open to where you come in.
        Sdf ring = Sdf.box(40, 12, -46, 90, 12, -9).cut(Sdf.slabRound(56, 12, -30, 76, 12, 0, 3));
        Halls.platform(s, hall, ring, 13);
        for (int[] p : new int[][] {{55, -30}, {55, -18}, {77, -30}, {77, -18}, {66, -32}}) MovingParts.column(s, p[0], p[1], 7, 10);
        // One stair against each long wall.
        s.flight(57, 7, -23, Direction.WEST, 3, 1, Blocks.SMOOTH_QUARTZ_STAIRS, Onb.WALL);
        s.clear(57, 7, -23, 57, 7, -21);
        stair(s, 53, -6, 13);
        stair(s, 79, -6, 13);
        for (int x = 58; x <= 74; x += 8) s.box(x, 7, -14, x + 2, 8, -13, Onb.BASE);
        s.box(62, 7, -24, 63, 8, -21, Onb.BASE);
        s.box(69, 7, -24, 70, 8, -21, Onb.BASE);
        Halls.tank(s, 52, -34, 13, 6, 0);
        Halls.tank(s, 80, -34, 13, 6, 2);
        List<Site.Spawn> spawns = List.of(air(66, 16, -34), air(52, 16, -26), air(80, 16, -26), air(66, 18, -22), ground(66, 7, -28), ground(60, 7, -26), ground(73, 7, -26), ground(66, 13, -34), ground(80, 13, -22),
                turret(66, 13, -35));
        site.fights.add(new Site.Fight("floors", box(50, 7, -36, 82, 18, -8), Halls.ids("floors_in"), Halls.ids("floors_out"), spawns, 18, 2, false, null, null));
        site.chest("floors", 66, 7, -30, Direction.SOUTH, Source.CHEST, 1, "floors");
        site.chest("floors_up", 82, 13, -14, Direction.WEST, Source.HIDDEN_CHEST, 1, null);
        Onb.drips(s, 48, 8, -38, 84, 22, -4, 0.03);
    }

    /** From the lower floor up to the upper one, going north, three wide. */
    private static void stair(Sculpt s, int x, int z, int feetTop) {
        for (int i = 0; i < 6; i++) {
            for (int w = 0; w < 3; w++) {
                for (int a = 0; a <= 5; a++) s.set(x + w - 1, 7 + i + a, z - i, Sculpt.AIR);
                s.set(x + w - 1, 7 + i, z - i, Sculpt.stairs(Blocks.SMOOTH_QUARTZ_STAIRS, Direction.NORTH, false));
                for (int y = 7; y < 7 + i; y++) s.set(x + w - 1, y, z - i, Onb.WALL);
            }
        }
    }

    private static void chamber(Site site, Sculpt s) {
        s.depth = 0.6f;
        Sdf hall = Sdf.cylinder(10.5, -21.5, 21, 13, 34).and(Sdf.ellipsoid(10.5, 13, -21.5, 25, 21, 25));
        Halls.hall(s, hall, 13, Halls.round(10.5, -21.5, 16));
        // Behind glass all round: this is where they watched.
        s.fill(Sdf.cylinder(10.5, -21.5, 21.95, 17, 20).cut(Sdf.cylinder(10.5, -21.5, 21, 17, 20)), (x, y, z, seed, depth) -> {
            double a = (Math.atan2(z + 21, x - 10) / (Math.PI * 2) + 1) * 16;
            return Math.abs(a - Math.round(a)) > 0.12 ? Blocks.TINTED_GLASS.defaultBlockState() : Blocks.GRAY_CONCRETE.defaultBlockState();
        });
        s.fill(Sdf.cylinder(10.5, -21.5, 12, 12, 12).cut(Sdf.cylinder(10.5, -21.5, 11, 12, 12)), Mix.of(Blocks.GRAY_CONCRETE));
        s.fill(Sdf.cylinder(10.5, -21.5, 3, 12, 12), Mix.of(Onb.LIGHT));
        for (int i = 0; i < 6; i++) {
            double a = (i + 0.5) / 6 * Math.PI * 2;
            for (double k = -0.16; k <= 0.16; k += 0.03) {
                int x = (int) Math.floor(10.5 + Math.cos(a + k) * 12.5), z = (int) Math.floor(-21.5 + Math.sin(a + k) * 12.5);
                s.box(x, 13, z, x, i % 2 == 0 ? 14 : 13, z, Onb.BASE);
            }
        }
        s.fill(Sdf.torus(10.5, 28, -21.5, 9, 1), Mix.of(Onb.LIGHT));
        s.fill(Sdf.lathe(10.5, -21.5, 3, 24, 34, y -> 1 + (y - 24) * 0.2), Onb.PANEL);
        Onb.rubble(s, 20, -34, 7, 14, 12, 0.5);
        Onb.rubble(s, 0, -10, 7, 14, 12, 0.5);
        List<Site.Spawn> spawns = List.of(ground(10, 13, -36), ground(10, 13, -7), ground(-2, 13, -30), ground(-3, 13, -10), ground(22, 13, -31), ground(22, 13, -12), ground(10, 13, -22), air(10, 20, -34), air(10, 20, -9),
                air(0, 21, -22), turret(10, 13, -29), turret(10, 13, -15));
        site.fights.add(new Site.Fight("chamber", box(-7, 13, -39, 27, 20, -5), Halls.ids("chamber_in"), Halls.ids("chamber_out"), spawns, 24, 3, true, null, null));
    }
}
