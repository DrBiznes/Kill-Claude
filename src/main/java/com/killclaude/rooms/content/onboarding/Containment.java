package com.killclaude.rooms.content.onboarding;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;
import static com.killclaude.rooms.level.Site.turret;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.Site.SupplyKind;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Looks;
import com.killclaude.rooms.style.Onb;
import com.killclaude.rooms.style.Props;
import com.killclaude.rooms.style.Space;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Containment, the combat wing (FIRST_PLAYABLE §3): a pit of Tokens, a pillar hall with a Spinner in the
 * middle, two floors with Cursors on the upper one, then the test chamber. It winds up and back until
 * the chamber stands over the lobby you came in by. It looks like a walled playground (STORY §5e): the lesson was sharing it.
 */
public final class Containment {
    private Containment() {}

    /** The low corners of the chamber's six posts, two by two and seven high. Something heavy is meant to run into them. */
    static final List<BlockPos> POSTS = java.util.stream.IntStream.range(0, 6).mapToObj(i -> {
        double a = (i + 0.5) / 6 * Math.PI * 2;
        return new BlockPos((int) Math.round(10.5 + Math.cos(a) * 13) - 1, 13, (int) Math.round(-21.5 + Math.sin(a) * 13) - 1);
    }).toList();

    public static Site build() {
        Site site = new Site("containment", new BlockPos(1024, 112, 384), 0x70C2E1L);
        Sculpt s = site.sculpt;
        s.look = Looks.PLAYGROUND;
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
        Halls.mouth(s, 0, 1, 18, Direction.SOUTH);
        Halls.mouth(s, 48, 1, 34, Direction.EAST);
        Halls.mouth(s, 66, 1, 16, Direction.SOUTH);
        Halls.mouth(s, 66, 7, -5, Direction.NORTH);
        Halls.mouth(s, 49, 13, -22, Direction.EAST);
        site.camera("lobby", 3, 4, 7, -2, 3, -8).camera("pit", -16, 7, 26, 5, -1, 38).camera("gallery", 24, 3, 34, 44, 3, 34).camera("pillars", 50, 9, 20, 70, 1, 38)
                .camera("floors", 80, 16, -8, 58, 8, -28).camera("chamber", 27, 21, -12, 5, 15, -26).camera("wool", -21, 17, -17, -32, 14, -23);
        return site;
    }

    private static void pit(Site site, Sculpt s) {
        s.depth = 0.12f;
        Sdf hall = Sdf.of(new double[] {-22, 1, 17, 23, 14, 52}, (x, y, z) -> {
            double a = (x - 0.5) / 22, b = (z - 34.5) / 17;
            return Math.max((Math.sqrt(a * a + b * b) - 1) * 17, Math.max(1 - y, y - 14));
        });
        Space.build(s, hall, null, 1, Space.Bays.round(0.5, 34.5, 12));
        Sdf pit = Sdf.of(new double[] {-14, -3, 23, 15, 1, 46}, (x, y, z) -> {
            double a = (x - 0.5) / 14, b = (z - 34.5) / 10.5;
            return Math.max((Math.sqrt(a * a + b * b) - 1) * 10.5, Math.max(-3 - y, y - 1));
        });
        s.fill(pit.grow(1.6).and(Sdf.box(-30, -6, 0, 30, 0, 60)), Mix.of(Blocks.BIRCH_PLANKS));
        s.carve(pit);
        s.fill(Sdf.of(new double[] {-14, -4, 23, 15, -3, 46}, (x, y, z) -> Math.max(pit.at(x, -2.5, z), y + 3)), Mix.patches(Blocks.SMOOTH_SANDSTONE, 5, Blocks.SANDSTONE, 2));
        // A sandpit, with a sun drawn in it.
        s.fill(Sdf.cylinder(0.5, 34.5, 3.2, -4, -4), Mix.of(Blocks.YELLOW_TERRACOTTA));
        s.fill(Sdf.cylinder(0.5, 34.5, 1.8, -4, -4), Mix.of(s.look.light));
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            for (double r = 4.6; r < 7; r++) s.set((int) Math.floor(0.5 + Math.cos(a) * r), -4, (int) Math.floor(34.5 + Math.sin(a) * r), Blocks.YELLOW_TERRACOTTA);
        }
        // The lip is the branch's bright edge, so it reads from across the room.
        s.fill(Sdf.of(new double[] {-17, 0, 20, 18, 1, 49}, (x, y, z) -> Math.max(y - 1, Math.max(pit.at(x, 0.5, z) - 1.2, -pit.at(x, 0.5, z)))), s.look.rim);
        s.flight(-1, -3, 27, Direction.NORTH, 3, 4, Blocks.BIRCH_STAIRS, Mix.of(Blocks.BIRCH_PLANKS));
        s.flight(11, -3, 33, Direction.EAST, 3, 4, Blocks.BIRCH_STAIRS, Mix.of(Blocks.BIRCH_PLANKS));
        List<Site.Spawn> spawns = List.of(ground(-8, -3, 34), ground(-6, -3, 38), ground(6, -3, 38), ground(0, -3, 40), ground(5, -3, 30), ground(-6, -3, 30), ground(0, -3, 35));
        site.fights.add(new Site.Fight("pit", box(-20, -3, 21, 20, 5, 50), Halls.ids("pit_in"), Halls.ids("pit_out"), spawns, 7, 2, false, null, null));
        site.supply("pit", -18, 1, 34, Direction.EAST);
        // A mobile: a ring of lamps with toy blocks hanging from it.
        s.fill(Sdf.torus(0.5, 11, 34.5, 7, 0.9), (x, y, z, seed, depth) -> Math.floorMod(x + z, 3) == 0 ? s.look.light : Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState());
        for (int[] c : new int[][] {{-6, 30}, {7, 30}, {-6, 39}, {7, 39}}) s.box(c[0], 12, c[1], c[0], 14, c[1], Blocks.CHAIN);
        for (int i = 0; i < 3; i++) {
            int x = new int[] {0, -6, 6}[i], z = new int[] {41, 34, 32}[i];
            s.box(x, 9, z, x, 10, z, Blocks.CHAIN);
            s.set(x, 8, z, Props.PAINT[i]);
        }
        Props.toyBlock(s, -19, 1, 27, 3, Blocks.CHERRY_PLANKS);
        Props.toyBlock(s, -18, 4, 28, 2, Blocks.BAMBOO_PLANKS);
        Props.toyBlock(s, 15, 1, 43, 3, Blocks.LIME_CONCRETE);
        Props.bench(s, -3, 1, 50, Direction.NORTH, 3);
        Props.hopscotch(s, 13, 0, 22, Direction.WEST);
    }

    private static void gallery(Sculpt s) {
        s.depth = 0.25f;
        Space.build(s, Sdf.box(26, 1, 28, 42, 9, 40), Space.barrel(28, 40, 5, 5, false), 1, Space.Bays.STRAIGHT);
        // The nature table: a pond, a flower, and one somebody dropped.
        for (int i = 0; i < 3; i++) {
            Halls.tank(s, 28 + i * 6, 29, 1, 6, i % 3);
            Halls.tank(s, 28 + i * 6, 39, 1, 6, (i + 2) % 3);
        }
    }

    private static void pillars(Site site, Sculpt s) {
        s.depth = 0.35f;
        Space.build(s, Sdf.slabRound(47, 1, 15, 85, 14, 53, 7), null, 1, Space.Bays.STRAIGHT);
        for (int i = 0; i < 8; i++) {
            double a = (i + 0.5) / 8 * Math.PI * 2;
            int x = (int) Math.floor(66 + Math.cos(a) * 12), z = (int) Math.floor(34 + Math.sin(a) * 12);
            // Fat painted posts, wide at the foot and the head.
            int first = i;
            s.fill(Sdf.lathe(x + 0.5, z + 0.5, 4, 1, 14, y -> 1.7 + 1.8 * Math.pow(Math.abs(y - 8) / 7, 5)),
                    (bx, y, bz, seed, depth) -> y == 1 || y >= 13 ? s.look.beam : y == 7 ? s.look.light : (y % 3 == 1 ? Blocks.WHITE_CONCRETE : Props.PAINT[first % 3]).defaultBlockState());
        }
        // The roundabout.
        s.fill(Sdf.cylinder(66.5, 34.5, 4.5, 1, 1), Mix.of(Blocks.STRIPPED_BIRCH_WOOD));
        s.fill(Sdf.cylinder(66.5, 34.5, 3.4, 2, 2), (x, y, z, seed, depth) -> (Math.floorMod((int) Math.floor(Math.atan2(z - 34, x - 66) / Math.PI * 4), 2) == 0 ? Blocks.BAMBOO_PLANKS : Blocks.WHITE_CONCRETE).defaultBlockState());
        Props.flowerBed(s, 51, 1, 47, 55, 50, Blocks.DANDELION, Blocks.OXEYE_DAISY);
        Props.flowerBed(s, 77, 1, 18, 81, 21, Blocks.PINK_TULIP, Blocks.WHITE_TULIP);
        Props.toyBlock(s, 51, 1, 19, 3, Blocks.BAMBOO_PLANKS);
        Props.toyBlock(s, 54, 1, 18, 2, Blocks.CHERRY_PLANKS);
        Props.renovation(s, 57, 1, 53, Direction.NORTH, "killclaude.sign.order_play");
        Props.hopscotch(s, 58, 0, 18, Direction.SOUTH);
        Onb.tree(s, 81, 2, 49, 6, 3.4);
        s.fill(Sdf.cylinder(81.5, 49.5, 2.6, 0, 1), Onb.MOSS);
        List<Site.Spawn> spawns = new ArrayList<>(List.of(turret(66, 3, 34), turret(66, 1, 20), ground(78, 1, 34), ground(76, 1, 44), ground(56, 1, 44), ground(66, 1, 48), ground(56, 1, 24), ground(77, 1, 25),
                air(66, 7, 44), air(76, 7, 34)));
        site.fights.add(new Site.Fight("pillars", box(51, 1, 18, 82, 6, 50), Halls.ids("pillars_in"), Halls.ids("pillars_out"), spawns, 14, 2, false, null, null));
        site.supply("pillars", 82, 1, 34, Direction.WEST);
    }

    private static void climb(Sculpt s) {
        s.depth = 0.45f;
        Halls.passage(s, Sdf.box(64, 1, -5, 68, 12, 16), 1);
        s.box(64, 0, 10, 68, 0, 16, s.look.floor);
        s.box(64, 0, -5, 68, 5, 3, s.look.fill);
        s.box(64, 6, -5, 68, 6, 3, s.look.floor);
        s.flight(64, 1, 9, Direction.NORTH, 5, 6, Blocks.BIRCH_STAIRS, Mix.of(Blocks.BIRCH_PLANKS));
    }

    private static void floors(Site site, Sculpt s) {
        s.depth = 0.55f;
        Sdf hall = Sdf.slabRound(48, 7, -38, 84, 24, -4, 6);
        Space.build(s, hall, null, 7, Space.Bays.STRAIGHT);
        // The upper floor runs round three sides; the south one is open to where you come in.
        Sdf ring = Sdf.box(40, 12, -46, 90, 12, -9).cut(Sdf.slabRound(56, 12, -30, 76, 12, 0, 3));
        Halls.platform(s, hall, ring, 13);
        for (int[] p : new int[][] {{55, -30}, {55, -18}, {77, -30}, {77, -18}, {66, -32}}) MovingParts.column(s, p[0], p[1], 7, 10);
        // One stair against each long wall.
        s.flight(57, 7, -23, Direction.WEST, 3, 1, Blocks.BIRCH_STAIRS, Mix.of(Blocks.BIRCH_PLANKS));
        s.clear(57, 7, -23, 57, 7, -21);
        stair(s, 53, -6, 13);
        stair(s, 79, -6, 13);
        for (int i = 0; i < 3; i++) Props.toyBlock(s, 58 + i * 8, 7, -14, 2, Props.PAINT[i]);
        Props.toyBlock(s, 62, 7, -24, 2, Blocks.LIME_CONCRETE);
        Props.toyBlock(s, 62, 7, -22, 2, Blocks.WHITE_CONCRETE);
        Props.toyBlock(s, 69, 7, -24, 2, Blocks.BAMBOO_PLANKS);
        for (int x : new int[] {60, 72}) for (int z : new int[] {-26, -14}) Props.lantern(s, x, 18, z);
        Props.bunting(s, new Vec3(50, 21, -21), new Vec3(83, 21, -21), 3);
        Halls.tank(s, 52, -34, 13, 6, 0);
        Halls.tank(s, 80, -34, 13, 6, 2);
        List<Site.Spawn> spawns = List.of(air(66, 16, -34), air(52, 16, -26), air(80, 16, -26), air(66, 18, -22), ground(66, 7, -28), ground(60, 7, -26), ground(73, 7, -26), ground(66, 13, -34), ground(80, 13, -22),
                turret(66, 13, -35));
        site.fights.add(new Site.Fight("floors", box(50, 7, -36, 82, 18, -8), Halls.ids("floors_in"), Halls.ids("floors_out"), spawns, 18, 2, false, null, null));
        site.supply("floors", 63, 7, -31, Direction.SOUTH);
        site.supply("floors_up", 82, 13, -14, Direction.WEST, SupplyKind.MONEY);
        Onb.drips(s, 48, 8, -38, 84, 22, -4, 0.03);
    }

    /** From the lower floor up to the upper one, going north, three wide. */
    private static void stair(Sculpt s, int x, int z, int feetTop) {
        for (int i = 0; i < 6; i++) {
            for (int w = 0; w < 3; w++) {
                for (int a = 0; a <= 5; a++) s.set(x + w - 1, 7 + i + a, z - i, Sculpt.AIR);
                s.set(x + w - 1, 7 + i, z - i, Sculpt.stairs(s.look.step, Direction.NORTH, false));
                for (int y = 7; y < 7 + i; y++) s.set(x + w - 1, y, z - i, s.look.fill);
            }
        }
    }

    private static void chamber(Site site, Sculpt s) {
        s.depth = 0.6f;
        Sdf hall = Sdf.cylinder(10.5, -21.5, 21, 13, 34);
        Space.build(s, hall, Space.dome(10.5, -21.5, 21, 22, 12), 13, Space.Bays.round(10.5, -21.5, 12));
        // The lobby's roof is right underneath.
        s.fill(Sdf.cylinder(10.5, -21.5, 20, 12, 12), s.look.floor);
        // The court: a line at the posts and a circle to start from.
        s.fill(Sdf.cylinder(10.5, -21.5, 10, 12, 12).cut(Sdf.cylinder(10.5, -21.5, 9, 12, 12)), Mix.of(Blocks.BIRCH_PLANKS));
        s.fill(Sdf.cylinder(10.5, -21.5, 3, 12, 12), Mix.of(Blocks.YELLOW_TERRACOTTA));
        s.fill(Sdf.cylinder(10.5, -21.5, 2, 12, 12), Mix.of(Blocks.SMOOTH_SANDSTONE));
        for (int i = 0; i < POSTS.size(); i++) Props.toyPost(s, POSTS.get(i).getX(), 13, POSTS.get(i).getZ(), 7, i);
        s.fill(Sdf.torus(10.5, 28, -21.5, 9, 1), (x, y, z, seed, depth) -> Math.floorMod(x + z, 3) == 0 ? Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState() : s.look.light);
        for (int[] c : new int[][] {{19, -22}, {1, -22}, {10, -13}, {10, -31}}) for (int y = 29; s.v.isAir(c[0], y, c[1]) && y < 40; y++) s.set(c[0], y, c[1], Blocks.CHAIN);
        List<Site.Spawn> spawns = List.of(ground(10, 13, -36), ground(10, 13, -7), ground(-2, 13, -30), ground(-3, 13, -10), ground(22, 13, -31), ground(22, 13, -12), ground(10, 13, -22), air(10, 22, -34), air(10, 22, -9),
                air(0, 21, -22), turret(10, 13, -29), turret(10, 13, -15));
        site.fights.add(new Site.Fight("chamber", box(-7, 13, -39, 27, 20, -5), Halls.ids("chamber_in"), Halls.ids("chamber_out"), spawns, 24, 3, true, null, null));
    }
}
