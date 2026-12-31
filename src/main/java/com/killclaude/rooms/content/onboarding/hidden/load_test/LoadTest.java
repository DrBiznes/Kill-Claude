package com.killclaude.rooms.content.onboarding.hidden.load_test;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.enemy.Asks;
import com.killclaude.enemy.Tag;
import com.killclaude.physics.KinematicMover;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.Site.SupplyKind;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Looks;
import com.killclaude.rooms.style.Onb;
import com.killclaude.rooms.style.Props;
import com.killclaude.rooms.style.Space;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Load Test, the puzzle wing (FIRST_PLAYABLE §3). Everything is done by walking into crates: hold a
 * plate down, use a crate as a step, take one across on a ferry, then three plates at once while
 * Tokens get in the way. A plate is down only while a crate is on it, and its door shuts again when the crate leaves
 * ({@link Halls#heldPlate}). Once somebody is through a door it stays open, and every room has a reset, so nothing locks.
 * It looks like a warehouse on a quay (STORY §5e): the lesson was lifting.
 */
public final class LoadTest {
    private LoadTest() {}

    public static Site build() {
        Site site = new Site("load_test", new BlockPos(1024, 112, 768), 0x10ADL);
        site.mapInside = true;
        Sculpt s = site.sculpt;
        s.look = Looks.WAREHOUSE;
        Halls.lobby(site, s, 0, 0, 1, Direction.SOUTH, "killclaude.sign.load_test");
        site.hints(site.id)
                .step("plate", live -> !live.facts().has("plate", "plate"))
                .step("ferry", live -> !live.facts().has("plate", "ferry_plate"))
                .step("exam", live -> !Stream.of("plate_floor", "plate_low", "plate_high").allMatch(id -> live.facts().has("plate", id)))
                .step("boss", live -> !live.isCleared("yard"))
                .step("wool", live -> true);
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
        Halls.woolRoom(site, s, "load_test", 0, 249, 9, Direction.NORTH);
        warehouse(site, s);
        Halls.corridor(s, 0, 179, 0, 192, 9);
        Halls.corridor(s, 0, 228, 0, 240, 9);
        Halls.gate(site, s, "yard_in", 0, 9, 188, Direction.NORTH, false);
        Halls.gate(site, s, "yard_out", 0, 9, 233, Direction.NORTH, true);
        for (int[] m : new int[][] {{1, 18, 0}, {1, 42, 1}, {1, 52, 0}, {4, 91, 0}, {4, 130, 1}, {4, 141, 0}, {9, 180, 1}, {9, 192, 0}, {9, 228, 1}}) Halls.mouth(s, 0, m[0], m[1], m[2] == 0 ? Direction.SOUTH : Direction.NORTH);
        Halls.gate(site, s, "exam_out", 0, 9, 183, Direction.NORTH, true);
        Onb.doorFrame(s, -2, 1, 13, Direction.SOUTH, 5, 4, 1);
        Onb.doorFrame(s, -2, 4, 85, Direction.SOUTH, 5, 4, 1);
        site.camera("plate", -9, 6, 20, 2, 1, 38).camera("step", 9, 8, 53, -3, 2, 72).camera("ferry", -11, 11, 91, 3, 3, 122).camera("exam", -17, 14, 143, 4, 4, 168).camera("exam_up", 14, 16, 177, -6, 5, 150)
                .camera("yard", -14, 16, 194, 6, 10, 220).camera("wool", 6, 13, 241, -2, 10, 251);
        return site;
    }

    private static void plate(Site site, Sculpt s) {
        s.depth = 0.1f;
        Space.build(s, Sdf.slabRound(-12, 1, 18, 12, 14, 42, 1), Space.gable(-12, 12, 9, 0.5), 1, Space.Bays.STRAIGHT);
        trusses(s, 12, 10, 18, 42);
        Props.barrels(s, 8, 1, 20, Direction.EAST);
        Props.slungLoad(s, -7, 8, 24);
        Halls.heldPlate(site, s, "plate", 0, 1, 35);
        Halls.heldDoor(site, "plate_out", Direction.SOUTH, "plate");
        Halls.crate(site, s, "p1_a", -6, 1, 29);
        Halls.crate(site, s, "p1_b", 7, 1, 27);
        Halls.reset(site, s, "p1_", -12, 2, 31, Direction.EAST);
        s.text(4, 1, 22, "killclaude.sign.plate", 4);
        Onb.desk(s, 9, 1, 39, Direction.NORTH);
        Onb.planter(s, -11, 1, 37, -8, 40);
        Props.lampPost(s, -9, 1, 34, 4);
        // Where the light of the plate runs to the door.
        s.box(0, 0, 38, 0, 0, 41, Blocks.DARK_OAK_PLANKS);
        site.supply("plate", -10, 1, 21, Direction.EAST, SupplyKind.MONEY);
    }

    private static void step(Site site, Sculpt s) {
        s.depth = 0.28f;
        Sdf hall = Sdf.slabRound(-13, 1, 52, 13, 18, 80, 1);
        Space.build(s, hall, Space.gable(-13, 13, 13, 0.45), 1, Space.Bays.STRAIGHT);
        trusses(s, 13, 14, 52, 80);
        // Three up: a crate and a double jump.
        s.box(-13, 1, 68, 13, 2, 80, (x, y, z, seed, depth) -> z == 68 && Math.floorMod(x, 6) == 0 ? s.look.beam : s.look.base.at(x, y, z, seed, depth));
        s.box(-13, 3, 68, 13, 3, 80, s.look.floor);
        s.box(-13, 3, 68, 13, 3, 68, s.look.rim);
        Halls.crate(site, s, "p2_a", -6, 1, 58);
        Halls.crate(site, s, "p2_b", 7, 1, 60);
        Halls.crate(site, s, "p2_c", 0, 1, 57);
        Halls.reset(site, s, "p2_", -13, 2, 62, Direction.EAST);
        site.route(0, 1, 66, 0, 4, 70);
        s.text(4, 1, 55, "killclaude.sign.step", 4);
        site.supply("step", 10, 4, 77, Direction.WEST, SupplyKind.MONEY);
        Props.barrels(s, -11, 4, 78, Direction.EAST);
        Props.barrels(s, 6, 4, 78, Direction.EAST);
        Props.renovation(s, -3, 4, 80, Direction.NORTH, "killclaude.sign.order_load");
        s.clear(-2, 4, 80, 2, 7, 82);
        // Out on the wall over the entrance, for whoever stacks a second crate.
        s.box(8, 5, 52, 13, 5, 55, s.look.rim);
        site.supply("stack", 12, 6, 53, Direction.WEST, SupplyKind.MONEY);
        site.route(9, 1, 57, 9, 6, 54);
    }

    private static void ferry(Site site, Sculpt s) {
        s.depth = 0.42f;
        Sdf hall = Sdf.slabRound(-14, -20, 91, 14, 23, 130, 1);
        Space.build(s, hall, Space.gable(-14, 14, 17, 0.5), 4, Space.Bays.STRAIGHT);
        trusses(s, 14, 18, 91, 130);
        Halls.pool(s, hall, -20);
        Halls.platform(s, hall, Sdf.box(-20, 3, 88, 20, 3, 101), 4);
        Halls.platform(s, hall, Sdf.box(-20, 3, 119, 20, 3, 132), 4);
        // A deck with sides, slow enough that a crate stays on.
        int x0 = -3, x1 = 3, z0 = 102, z1 = 107, travel = 11;
        s.box(x0, 3, z0, x1, 3, z1, s.look.deck);
        s.set(0, 3, 104, s.look.light);
        for (int x : new int[] {x0, x1}) s.box(x, 4, z0, x, 4, z1, Blocks.SPRUCE_PLANKS);
        site.body(new Site.Body("ferry", new BlockPos(x0, 3, z0), new BlockPos(x1, 4, z1), 100,
                KinematicMover.shuttle(new Vec3(0, 0, 0.15), new Vec3(0, 0, travel - 0.15), 1.6, 5), null, null));
        site.link(0, 4, 104, 0, 4, 104 + travel);
        Halls.crate(site, s, "p3_a", -6, 4, 95);
        Halls.crate(site, s, "p3_b", 6, 4, 96);
        Halls.crate(site, s, "p3_c", 8, 4, 98);
        Halls.reset(site, s, "p3_", -14, 5, 98, Direction.EAST);
        Halls.heldPlate(site, s, "ferry_plate", 0, 4, 125);
        Halls.heldDoor(site, "ferry_out", Direction.SOUTH, "ferry_plate");
        s.chat(4, 4, 94, "killclaude.sign.ferry");
        site.supply("ferry", 11, 4, 127, Direction.WEST, SupplyKind.MONEY);
        site.pits.add(box(-20, -30, 88, 20, -1, 134));
        // Mooring posts along the quay, and a boat nobody has asked for in years.
        for (int x : new int[] {-11, 11}) for (int z : new int[] {100, 120}) {
            s.box(x, 4, z, x, 5, z, Blocks.STRIPPED_SPRUCE_WOOD);
            s.set(x, 5, z, Blocks.HAY_BLOCK);
        }
        boat(s, -1, -18, 112);
        // A pier on either side of the crossing, and a Cursor on each once you are aboard. No doors shut: fight or ride on.
        // Hopping over by way of a pier is fine, because the plate on the far side still wants a crate.
        for (int x : new int[] {-10, 10}) {
            s.box(x - 1, -20, 109, x + 1, 2, 111, s.look.base);
            s.box(x - 2, 3, 108, x + 2, 3, 112, s.look.rim);
            s.box(x - 1, 3, 109, x + 1, 3, 111, s.look.floor);
        }
        site.fights.add(new Site.Fight("ferry", box(-3, 4, 103, 3, 9, 118), List.of(), List.of(), List.of(air(-10, 5, 110), air(10, 5, 110)), 6, 1, false, null, null)
                .wave(Asks.two(Tag.FLYING, Tag.TELEPORTS)));
        Props.slungLoad(s, 9, 14, 110);
        Props.barrels(s, -12, 4, 129, Direction.EAST);
    }

    private static void exam(Site site, Sculpt s) {
        s.depth = 0.55f;
        Sdf hall = Sdf.slabRound(-20, 4, 141, 20, 27, 180, 1);
        Space.build(s, hall, Space.gable(-20, 20, 18, 0.45), 4, Space.Bays.STRAIGHT);
        trusses(s, 20, 19, 141, 180);
        // One plate on the floor, one down a slope, one up a lift. The door wants all three held at once.
        Halls.heldPlate(site, s, "plate_floor", -12, 4, 152);
        s.box(7, 1, 146, 17, 3, 158, s.look.base);
        s.clear(8, 2, 147, 16, 3, 157);
        s.box(8, 1, 147, 16, 1, 157, s.look.floor);
        for (int[] edge : new int[][] {{7, 146, 17, 146}, {7, 158, 17, 158}, {17, 146, 17, 158}, {7, 146, 7, 158}}) s.box(edge[0], 3, edge[1], edge[2], 3, edge[3], s.look.rim);
        // Slabs, so a player can walk out again wherever they are.
        s.flight(8, 2, 149, Direction.WEST, 3, 2, Blocks.MUD_BRICK_STAIRS, s.look.base);
        Halls.heldPlate(site, s, "plate_low", 13, 2, 153);
        Halls.platform(s, hall, Sdf.box(-24, 8, 172, 24, 8, 184), 9);
        s.box(-20, 4, 172, 20, 7, 180, (x, y, z, seed, depth) -> z == 172 && Math.floorMod(x, 5) == 0 ? s.look.beam : s.look.base.at(x, y, z, seed, depth));
        // Flush with the floor at the bottom, so a crate goes on without catching.
        Halls.lift(site, s, "exam_lift", -3, 167, 3, 171, 4, 0.0, 5, 1.6, 4);
        Halls.heldPlate(site, s, "plate_high", -11, 9, 176);
        Halls.heldDoor(site, "exam_out", Direction.SOUTH, "plate_floor", "plate_low", "plate_high");
        Halls.crate(site, s, "p4_a", -6, 4, 146);
        Halls.crate(site, s, "p4_b", 1, 4, 150);
        Halls.crate(site, s, "p4_c", 4, 4, 156);
        Halls.crate(site, s, "p4_d", -14, 4, 160);
        Halls.crate(site, s, "p4_e", 12, 4, 163);
        Halls.reset(site, s, "p4_", -20, 5, 156, Direction.EAST);
        s.text(4, 4, 144, "killclaude.sign.exam_plates", 4);
        List<Site.Spawn> spawns = List.of(ground(-16, 4, 166), ground(16, 4, 168), ground(-8, 4, 162), ground(9, 4, 164), ground(14, 9, 176), air(-10, 12, 165), air(12, 13, 160));
        site.fights.add(new Site.Fight("exam", box(-19, 2, 145, 19, 10, 170), List.of(), List.of(), spawns, 12, 3, false, null, null));
        site.supply("exam", 16, 9, 177, Direction.WEST, SupplyKind.MONEY);
        Onb.drips(s, -20, 5, 141, 20, 22, 180, 0.015);
    }

    private static void trusses(Sculpt s, int half, int y, int z0, int z1) {
        int mid = Math.floorDiv(z0 + z1, 2);
        for (int z = z0; z <= z1; z++) if (Math.floorMod(z - mid + 4, 8) == 0) Props.truss(s, -half, half, y, y + 12, z);
    }

    /** A rowing boat with its nose to the south. */
    private static void boat(Sculpt s, int x, int y, int z) {
        for (int l = -4; l <= 4; l++) {
            int w = l > 2 ? 4 - l : 2;
            for (int i = -w; i <= w; i++) {
                s.set(x + i, y, z + l, Blocks.SPRUCE_PLANKS);
                if (Math.abs(i) == w || l == -4) s.set(x + i, y + 1, z + l, Blocks.DARK_OAK_PLANKS);
                else s.set(x + i, y + 1, z + l, l % 3 == 0 ? Sculpt.slab(Blocks.BIRCH_SLAB, true) : Sculpt.AIR);
            }
        }
    }

    /**
     * The yard behind the exam, where the branch's boss works (docs/BOSSES.md): a clear floor with a painted square in the
     * middle, crates along the walls, and nothing overhead from thirteen up but the rail for its crane.
     */
    private static void warehouse(Site site, Sculpt s) {
        s.depth = 0.5f;
        Sdf hall = Sdf.slabRound(-18, 9, 192, 18, 30, 228, 1);
        Space.build(s, hall, Space.gable(-18, 18, 22, 0.42), 9, Space.Bays.STRAIGHT);
        s.box(-4, 8, 206, 4, 8, 214, Blocks.YELLOW_TERRACOTTA);
        s.box(-3, 8, 207, 3, 8, 213, Blocks.SMOOTH_STONE);
        s.box(0, 28, 192, 0, 28, 228, Blocks.WAXED_COPPER_BLOCK);
        int[][] crates = {{-14, 200}, {14, 200}, {-14, 220}, {14, 220}, {-14, 210}, {14, 210}};
        for (int i = 0; i < crates.length; i++) Halls.crate(site, s, "p5_" + (char) ('a' + i), crates[i][0], 9, crates[i][1]);
        Halls.reset(site, s, "p5_", -18, 10, 206, Direction.EAST);
        for (int x : new int[] {-11, 11}) for (int z : new int[] {194, 226}) Props.barrels(s, x - 1, 9, z, Direction.EAST);
        site.supply("yard", 6, 9, 194, Direction.SOUTH);
        DockhandArena.build(site, s, 0, 210, 9, 28, "p5_");
    }
}
