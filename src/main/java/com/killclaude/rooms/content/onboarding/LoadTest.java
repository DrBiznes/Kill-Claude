package com.killclaude.rooms.content.onboarding;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.director.LootRolls.Source;
import com.killclaude.physics.KinematicMover;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Onb;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Load Test, the puzzle wing (FIRST_PLAYABLE §3). Everything is done by walking into crates: hold a
 * plate down, use a crate as a step, take one across on a ferry, then three plates at once while
 * Tokens get in the way. Plates stay down once pressed and every room has a reset, so nothing locks.
 */
public final class LoadTest {
    private LoadTest() {}

    public static Site build() {
        Site site = new Site("load_test", new BlockPos(1024, 112, 768), 0x10ADL);
        Sculpt s = site.sculpt;
        Halls.lobby(site, s, 0, 0, 1, Direction.SOUTH, "killclaude.sign.load_test");
        plate(site, s);
        step(site, s);
        ferry(site, s);
        exam(site, s);
        Halls.corridor(s, 0, 9, 0, 19, 1);
        Halls.corridor(s, 0, 41, 0, 53, 1);
        Halls.gate(site, s, "plate_out", 0, 1, 44, Direction.NORTH, true);
        Halls.corridor(s, 0, 79, 0, 92, 4);
        Halls.corridor(s, 0, 129, 0, 142, 4);
        Halls.gate(site, s, "ferry_out", 0, 4, 133, Direction.NORTH, true);
        s.depth = 0.6f;
        Halls.woolRoom(site, s, "load_test", 0, 200, 9, Direction.NORTH);
        Halls.corridor(s, 0, 179, 0, 191, 9);
        Halls.gate(site, s, "exam_out", 0, 9, 183, Direction.NORTH, true);
        Onb.doorFrame(s, -2, 1, 13, Direction.SOUTH, 5, 4, 1);
        Onb.doorFrame(s, -2, 4, 85, Direction.SOUTH, 5, 4, 1);
        site.camera("plate", -9, 6, 20, 2, 1, 38).camera("step", 9, 8, 53, -3, 2, 72).camera("ferry", -11, 11, 91, 3, 3, 122).camera("exam", -17, 14, 143, 4, 4, 168).camera("exam_up", 14, 16, 177, -6, 5, 150)
                .camera("wool", 6, 13, 192, -2, 10, 202);
        return site;
    }

    private static void plate(Site site, Sculpt s) {
        s.depth = 0.1f;
        Halls.hall(s, Sdf.slabRound(-12, 1, 18, 12, 11, 42, 4), 1, Halls.STRAIGHT);
        Halls.plate(site, s, "plate", 0, 1, 35, live -> live.openDoor("plate_out"));
        Halls.crate(site, s, "p1_a", -6, 1, 29);
        Halls.crate(site, s, "p1_b", 7, 1, 27);
        Halls.reset(site, s, "p1_", -12, 2, 31, Direction.EAST);
        s.sign(4, 1, 22, Direction.NORTH, "killclaude.sign.plate", 4);
        Onb.desk(s, 9, 1, 39, Direction.NORTH);
        Onb.planter(s, -11, 1, 37, -8, 40);
        Onb.observationWindow(s, 13, 5, 30, Direction.WEST);
        // Where the light of the plate runs to the door.
        s.box(0, 0, 38, 0, 0, 41, Blocks.GRAY_CONCRETE);
        site.chest("plate", -10, 1, 21, Direction.EAST, Source.CHEST, 1, null);
    }

    private static void step(Site site, Sculpt s) {
        s.depth = 0.28f;
        Sdf hall = Sdf.slabRound(-13, 1, 52, 13, 15, 80, 4);
        Halls.hall(s, hall, 1, Halls.STRAIGHT);
        // Three up: a crate and a double jump.
        s.box(-13, 1, 68, 13, 2, 80, (x, y, z, seed, depth) -> z == 68 ? (Math.floorMod(x, 6) == 0 ? Blocks.GRAY_CONCRETE.defaultBlockState() : Onb.WALL.at(x, y, z, seed, depth)) : Onb.STEEL.at(x, y, z, seed, depth));
        s.box(-13, 3, 68, 13, 3, 80, Onb.FLOOR);
        s.box(-13, 3, 68, 13, 3, 68, Onb.METAL);
        Halls.crate(site, s, "p2_a", -6, 1, 58);
        Halls.crate(site, s, "p2_b", 7, 1, 60);
        Halls.crate(site, s, "p2_c", 0, 1, 57);
        Halls.reset(site, s, "p2_", -13, 2, 62, Direction.EAST);
        site.route(0, 1, 66, 0, 4, 70);
        s.sign(4, 1, 55, Direction.NORTH, "killclaude.sign.step", 4);
        site.chest("step", 10, 4, 77, Direction.WEST, Source.CHEST, 1, null);
        s.box(-10, 4, 76, -9, 4, 77, Blocks.OAK_PLANKS);
        s.set(-10, 5, 77, Blocks.OAK_PLANKS);
        Onb.face(s, 0, 7, 81, Direction.NORTH, 5, 7, false);
        s.clear(-2, 4, 80, 2, 7, 82);
        // Out on the wall over the entrance, for whoever stacks a second crate.
        s.box(8, 5, 52, 13, 5, 55, Onb.METAL);
        site.chest("stack", 12, 6, 53, Direction.WEST, Source.HIDDEN_CHEST, 1, null);
        site.route(9, 1, 57, 9, 6, 54);
    }

    private static void ferry(Site site, Sculpt s) {
        s.depth = 0.42f;
        Sdf hall = Sdf.slabRound(-14, -20, 91, 14, 20, 130, 4);
        Halls.hall(s, hall, 4, Halls.STRAIGHT);
        Halls.pool(s, hall, -20);
        Halls.platform(s, hall, Sdf.box(-20, 3, 88, 20, 3, 101), 4);
        Halls.platform(s, hall, Sdf.box(-20, 3, 119, 20, 3, 132), 4);
        // A deck with sides, slow enough that a crate stays on.
        int x0 = -3, x1 = 3, z0 = 102, z1 = 107, travel = 11;
        s.box(x0, 3, z0, x1, 3, z1, Onb.DECK);
        s.set(0, 3, 104, Onb.LIGHT);
        for (int x : new int[] {x0, x1}) s.box(x, 4, z0, x, 4, z1, Blocks.GRAY_CONCRETE);
        site.body(new Site.Body("ferry", new BlockPos(x0, 3, z0), new BlockPos(x1, 4, z1), 100,
                KinematicMover.shuttle(new Vec3(0, 0, 0.15), new Vec3(0, 0, travel - 0.15), 1.6, 5), null, null));
        site.link(0, 4, 104, 0, 4, 104 + travel);
        Halls.crate(site, s, "p3_a", -6, 4, 95);
        Halls.crate(site, s, "p3_b", 6, 4, 96);
        Halls.crate(site, s, "p3_c", 8, 4, 98);
        Halls.reset(site, s, "p3_", -14, 5, 98, Direction.EAST);
        Halls.plate(site, s, "ferry_plate", 0, 4, 125, live -> live.openDoor("ferry_out"));
        s.sign(4, 4, 94, Direction.NORTH, "killclaude.sign.ferry", 4);
        site.chest("ferry", 11, 4, 127, Direction.WEST, Source.CHEST, 1, null);
        site.pits.add(box(-20, -30, 88, 20, -1, 134));
        for (int[] p : new int[][] {{-4, 108}, {13, 112}, {-10, 116}}) Halls.pipe(s, new Vec3(-16, p[0], p[1]), new Vec3(17, p[0], p[1] - 4), 1.4);
        Onb.observationWindow(s, 15, 8, 110, Direction.WEST);
    }

    private static void press(LiveSite live) {
        int down = (int) live.memory().merge("plates", 1, (a, b) -> (int) a + (int) b);
        if (down == 3) live.openDoor("exam_out");
    }

    private static void exam(Site site, Sculpt s) {
        s.depth = 0.55f;
        Sdf hall = Sdf.slabRound(-20, 4, 141, 20, 22, 180, 6);
        Halls.hall(s, hall, 4, Halls.STRAIGHT);
        // One plate on the floor, one down a slope, one up a lift.
        Halls.plate(site, s, "plate_floor", -12, 4, 152, LoadTest::press);
        s.box(7, 1, 146, 17, 3, 158, Onb.STEEL);
        s.clear(8, 2, 147, 16, 3, 157);
        s.box(8, 1, 147, 16, 1, 157, Onb.FLOOR);
        for (int[] edge : new int[][] {{7, 146, 17, 146}, {7, 158, 17, 158}, {17, 146, 17, 158}, {7, 146, 7, 158}}) s.box(edge[0], 3, edge[1], edge[2], 3, edge[3], Onb.METAL);
        // Slabs, so a player can walk out again wherever they are.
        s.flight(8, 2, 149, Direction.WEST, 3, 2, Blocks.SMOOTH_QUARTZ_STAIRS, Onb.STEEL);
        Halls.plate(site, s, "plate_low", 13, 2, 153, LoadTest::press);
        Halls.platform(s, hall, Sdf.box(-24, 8, 172, 24, 8, 184), 9);
        s.box(-20, 4, 172, 20, 7, 180, (x, y, z, seed, depth) -> z > 172 ? Onb.STEEL.at(x, y, z, seed, depth) : (Math.floorMod(x, 5) == 0 ? Onb.PANEL : Onb.WALL).at(x, y, z, seed, depth));
        Halls.lift(site, s, "exam_lift", -3, 167, 3, 171, 4, 5, 1.6, 4);
        Halls.plate(site, s, "plate_high", -11, 9, 176, LoadTest::press);
        Halls.crate(site, s, "p4_a", -6, 4, 146);
        Halls.crate(site, s, "p4_b", 1, 4, 150);
        Halls.crate(site, s, "p4_c", 4, 4, 156);
        Halls.crate(site, s, "p4_d", -14, 4, 160);
        Halls.crate(site, s, "p4_e", 12, 4, 163);
        Halls.reset(site, s, "p4_", -20, 5, 156, Direction.EAST);
        s.sign(4, 4, 144, Direction.NORTH, "killclaude.sign.exam_plates", 4);
        List<Site.Spawn> spawns = List.of(ground(-16, 4, 166), ground(16, 4, 168), ground(-8, 4, 162), ground(9, 4, 164), ground(14, 9, 176), air(-10, 12, 165), air(12, 13, 160));
        site.fights.add(new Site.Fight("exam", box(-19, 2, 145, 19, 10, 170), List.of(), List.of(), spawns, 12, 3, false, null, null));
        site.chest("exam", 16, 9, 177, Direction.WEST, Source.CHEST, 1, null);
        Onb.drips(s, -20, 5, 141, 20, 22, 180, 0.015);
    }
}
