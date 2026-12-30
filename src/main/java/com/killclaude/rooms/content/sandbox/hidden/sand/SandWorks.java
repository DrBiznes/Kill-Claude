package com.killclaude.rooms.content.sandbox.hidden.sand;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;
import static com.killclaude.rooms.level.Site.turret;

import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.Site.SupplyKind;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.sets.Piece;
import com.killclaude.rooms.sets.Piece.Strength;
import com.killclaude.rooms.sets.RoomSet;
import com.killclaude.rooms.sets.RoomSet.Room;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Space;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/** The rooms of The Sand Works. Each is written on its own, from its doorway at (0, 1, 0) going north; see {@link Piece}. */
public final class SandWorks {
    private SandWorks() {}

    public static final Look LOOK = new SandLook();

    public static final RoomSet SET = new RoomSet("sand_works", LOOK, new BlockPos(1536, 112, 512),
            new Room("first_belt", SandWorks::firstBelt),
            List.of(new Room("sorting_floor", SandWorks::sortingFloor), new Room("roundabout", SandWorks::roundabout), new Room("loading_dock", SandWorks::loadingDock),
                    new Room("press_line", SandWorks::pressLine), new Room("hopper", SandWorks::hopper), new Room("wash_trench", SandWorks::washTrench)),
            List.of(new Room("back_store", SandWorks::backStore), new Room("run_up", SandWorks::runUp)),
            new Room("tool_shed", SandWorks::toolShed),
            List.of(new Room("unloading_bay", UnloadingBay::build), new Room("sand_pit", SandPit::build)),
            List.of(new Strength(7, 2), new Strength(12, 2), new Strength(17, 3)),
            "A toy quarry of moving belts. They carry players and enemies alike, into chutes and under presses, and hitting a switch turns a room's belts round.");

    /** The first room: a belt that runs against you from wall to wall, and the switch that turns it. */
    private static void firstBelt(Piece p) {
        Sculpt s = p.s;
        Space.build(s, Sdf.box(-6, 1, -32, 6, 8, -5), null, 1, Space.Bays.STRAIGHT);
        p.enter(false);
        p.exit(0, 1, -32, Direction.NORTH);
        p.belt(-6, -27, 6, -12, 1, Direction.SOUTH);
        p.turner(4, 1, -9);
        s.text(-3, 1, -9, "killclaude.sign.first_belt", 4);
        p.site.camera("", 2, 6, -7, -1, 1, -24);
    }

    /** Three belts across the floor, every other one the other way, each between two chutes. */
    private static void sortingFloor(Piece p) {
        Sculpt s = p.s;
        Space.build(s, Sdf.slabRound(-17, 1, -39, 17, 11, -5, 5), null, 1, Space.Bays.STRAIGHT);
        for (int i = 0; i < 3; i++) {
            int z = -16 - i * 8;
            p.chute(11, z, 14, z + 4, 1);
            p.chute(-14, z, -11, z + 4, 1);
            p.belt(-10, z, 10, z + 4, 1, i % 2 == 0 ? Direction.EAST : Direction.WEST);
        }
        p.enter(true);
        p.exit(0, 1, -39, Direction.NORTH);
        p.turner(-4, 1, -18);
        p.turner(4, 1, -26);
        p.fight(box(-15, 1, -37, 15, 6, -9), ground(-6, 1, -22), ground(6, 1, -22), ground(0, 1, -30), ground(-7, 1, -30), ground(7, 1, -30), ground(-3, 1, -35), ground(9, 1, -35),
                air(-10, 6, -26), air(10, 6, -26), turret(-8, 1, -36));
        p.site.supply("sorting_floor", 16, 1, -30, Direction.WEST);
        p.site.camera("", 13, 9, -8, -4, 1, -27);
    }

    /** A belt that runs round and round, under two presses. */
    private static void roundabout(Piece p) {
        Sculpt s = p.s;
        double cx = 0.5, cz = -21.5;
        Space.build(s, Sdf.cylinder(cx, cz, 17.3, 1, 12), null, 1, Space.Bays.round(cx, cz, 12));
        for (int x = -10; x <= 10; x++) {
            for (int z = -10; z <= 10; z++) {
                if (Math.max(Math.abs(x), Math.abs(z)) < 7) continue;
                // Round the corners the outer side takes over, so nobody is carried off the ring.
                Direction way = -z > Math.abs(x) || -z == x ? x >= -z ? Direction.SOUTH : Direction.EAST : x > Math.abs(z) || x == z ? z >= x ? Direction.WEST : Direction.SOUTH
                        : z > Math.abs(x) || z == -x ? -x >= z ? Direction.NORTH : Direction.WEST : Direction.NORTH;
                if (x == z && x < 0) way = Direction.EAST;
                p.belt(x, z - 22, 1, way);
            }
        }
        p.press(7, -24, 10, -20, 1, 12, 0, false);
        p.press(-10, -24, -7, -20, 1, 12, 30, false);
        p.enter(true);
        p.exit(0, 1, -39, Direction.NORTH);
        s.box(-1, 1, -23, 1, 12, -21, LOOK.cover);
        s.box(-1, 5, -23, 1, 5, -21, LOOK.light);
        p.turner(0, 1, -17);
        p.turner(0, 1, -27);
        p.fight(box(-14, 1, -36, 14, 6, -8), ground(-4, 1, -22), ground(4, 1, -22), ground(-8, 1, -28), ground(8, 1, -28), ground(3, 1, -30), ground(-3, 1, -30), ground(-13, 1, -22),
                air(-7, 6, -26), air(7, 6, -26), turret(4, 1, -36));
        p.site.supply("roundabout", 16, 1, -22, Direction.WEST);
        p.site.camera("", 11, 8, -10, -4, 1, -25);
    }

    /** Belts on two galleries push you over the edge, and the belts below feed a chute in the middle. */
    private static void loadingDock(Piece p) {
        Sculpt s = p.s;
        Sdf hall = Sdf.box(-15, 1, -41, 15, 16, -5);
        Space.build(s, hall, null, 1, Space.Bays.STRAIGHT);
        Halls.platform(s, hall, Sdf.box(-20, 6, -46, 20, 6, -15).cut(Sdf.box(-7, 5, -34, 7, 7, -10)), 7);
        for (int x : new int[] {-8, 8}) for (int z : new int[] {-34, -25, -16}) s.box(x, 1, z, x, 4, z, LOOK.shaft);
        s.flight(-13, 1, -9, Direction.NORTH, 3, 6, LOOK.step, LOOK.fill);
        s.flight(11, 1, -9, Direction.NORTH, 3, 6, LOOK.step, LOOK.fill);
        p.belt(-12, -32, -8, -20, 7, Direction.EAST);
        p.belt(8, -32, 12, -20, 7, Direction.WEST);
        p.chute(-3, -26, 3, -22, 1);
        p.belt(-3, -34, 3, -27, 1, Direction.SOUTH);
        p.belt(-3, -21, 3, -14, 1, Direction.NORTH);
        p.enter(true);
        p.exit(0, 7, -41, Direction.NORTH);
        p.turner(5, 1, -18);
        p.turner(0, 7, -37);
        p.fight(box(-13, 1, -39, 13, 12, -9), ground(-5, 1, -24), ground(5, 1, -29), ground(0, 1, -31), ground(-5, 1, -33), ground(-11, 7, -30), ground(11, 7, -26), ground(6, 7, -38),
                air(-6, 9, -24), air(6, 9, -22), turret(-7, 7, -38));
        p.site.supply("loading_dock", 14, 1, -30, Direction.WEST);
        p.site.camera("", 12, 13, -7, -4, 4, -28);
    }

    /** One long belt down the middle, and three presses over it that never come down together. */
    private static void pressLine(Piece p) {
        Sculpt s = p.s;
        Space.build(s, Sdf.box(-11, 1, -47, 11, 11, -5), null, 1, Space.Bays.STRAIGHT);
        p.belt(-3, -43, 3, -11, 1, Direction.SOUTH);
        for (int i = 0; i < 3; i++) p.press(-3, -19 - i * 10, 3, -15 - i * 10, 1, 11, i * 20, false);
        p.enter(true);
        p.exit(11, 1, -41, Direction.EAST);
        for (int[] w : new int[][] {{-9, -16}, {6, -20}, {-9, -26}, {6, -30}, {-9, -36}}) {
            s.box(w[0], 1, w[1], w[0] + 3, 2, w[1], LOOK.cover);
        }
        p.turner(-6, 1, -21);
        p.turner(6, 1, -35);
        p.fight(box(-10, 1, -45, 10, 6, -9), ground(0, 1, -23), ground(0, 1, -32), ground(-7, 1, -29), ground(7, 1, -25), ground(-7, 1, -40), ground(0, 1, -41), ground(6, 1, -44),
                air(-6, 6, -30), air(6, 6, -36), turret(-6, 1, -45));
        p.site.supply("press_line", -10, 1, -34, Direction.EAST);
        p.site.camera("", -9, 7, -7, 2, 2, -28);
    }

    /** A round room with a hole in the middle. All four belts lead into it, until somebody turns them. */
    private static void hopper(Piece p) {
        Sculpt s = p.s;
        double cx = 0.5, cz = -21.5;
        Space.build(s, Sdf.cylinder(cx, cz, 17.3, 1, 13), null, 1, Space.Bays.round(cx, cz, 12));
        p.chute(-3, -25, 3, -19, 1);
        p.belt(-2, -34, 2, -26, 1, Direction.SOUTH);
        p.belt(-2, -18, 2, -10, 1, Direction.NORTH);
        p.belt(4, -24, 12, -20, 1, Direction.WEST);
        p.belt(-12, -24, -4, -20, 1, Direction.EAST);
        p.enter(true);
        p.exit(-17, 1, -22, Direction.WEST);
        p.turner(7, 1, -29);
        p.turner(-7, 1, -15);
        p.fight(box(-14, 1, -36, 14, 6, -8), ground(0, 1, -30), ground(8, 1, -22), ground(-8, 1, -22), ground(-6, 1, -28), ground(6, 1, -16), ground(9, 1, -32), ground(-10, 1, -31),
                air(-7, 6, -27), air(7, 6, -27), turret(0, 1, -36));
        p.site.supply("hopper", 16, 1, -22, Direction.WEST);
        p.site.camera("", 11, 9, -10, -4, 0, -25);
    }

    /** A trench from wall to wall with two moving bridges, and a belt on each bank that runs into it. */
    private static void washTrench(Piece p) {
        Sculpt s = p.s;
        Space.build(s, Sdf.box(-15, 1, -43, 15, 12, -5), null, 1, Space.Bays.STRAIGHT);
        p.chute(-15, -28, 15, -21, 1);
        for (int x : new int[] {-12, 8}) {
            s.box(x - 1, 0, -28, x + 5, 0, -21, LOOK.rim);
            s.box(x - 1, -1, -28, x + 5, -1, -21, LOOK.fill);
        }
        p.belt(-12, -30, -8, -19, 1, Direction.NORTH);
        p.belt(8, -30, 12, -19, 1, Direction.SOUTH);
        p.belt(-4, -20, 4, -13, 1, Direction.NORTH);
        p.belt(-4, -36, 4, -29, 1, Direction.SOUTH);
        p.enter(true);
        p.exit(0, 1, -43, Direction.NORTH);
        p.turner(6, 1, -15);
        p.turner(-6, 1, -34);
        p.fight(box(-13, 1, -41, 13, 7, -8), ground(0, 1, -31), ground(-3, 1, -34), ground(3, 1, -34), ground(-9, 1, -36), ground(9, 1, -36), ground(-10, 1, -25), ground(7, 1, -39),
                air(-5, 6, -25), air(5, 6, -25), turret(-7, 1, -40), turret(12, 1, -40));
        p.site.supply("wash_trench", -14, 1, -14, Direction.EAST);
        p.site.camera("", 13, 9, -7, -4, 0, -28);
    }

    /** Nobody to fight: a store down a passage whose belt brings everything back to you. */
    private static void backStore(Piece p) {
        Sculpt s = p.s;
        Space.build(s, Sdf.box(-8, 1, -24, 8, 8, -5), null, 1, Space.Bays.STRAIGHT);
        Halls.corridor(s, -9, -15, -22, -15, 1);
        Space.build(s, Sdf.box(-30, 1, -19, -23, 6, -11), null, 1, Space.Bays.STRAIGHT);
        p.belt(-22, -17, -11, -13, 1, Direction.EAST);
        p.enter(false);
        p.exit(0, 1, -24, Direction.NORTH);
        Halls.mouth(s, -8, 1, -15, Direction.EAST);
        p.turner(-5, 1, -11);
        p.turner(-26, 1, -18);
        p.site.supply("store", -29, 1, -15, Direction.EAST, SupplyKind.MONEY);
        p.site.supply("back_store", 7, 1, -15, Direction.WEST);
        s.text(5, 1, -11, "killclaude.sign.back_store", 4);
        p.site.camera("", 6, 6, -6, -9, 2, -18);
    }

    /** Nobody to fight: a gap that is a little too wide, and a belt to take a run on. */
    private static void runUp(Piece p) {
        Sculpt s = p.s;
        Space.build(s, Sdf.box(-8, 1, -42, 8, 9, -5), null, 1, Space.Bays.STRAIGHT);
        p.chute(-8, -29, 8, -25, 1);
        // One way at first: it helps you back, and the switch helps you over.
        p.belt(-3, -24, 3, -14, 1, Direction.SOUTH);
        p.belt(-3, -38, 3, -30, 1, Direction.SOUTH);
        p.enter(false);
        p.exit(8, 1, -11, Direction.EAST);
        p.turner(-5, 1, -13);
        p.turner(5, 1, -36);
        p.site.routes.add(new Site.Route(new BlockPos(0, 1, -24), new BlockPos(0, 1, -30)));
        p.site.routes.add(new Site.Route(new BlockPos(0, 1, -30), new BlockPos(0, 1, -24)));
        p.site.supply("far_side", 0, 1, -41, Direction.SOUTH, SupplyKind.MONEY);
        p.site.supply("run_up", -7, 1, -18, Direction.EAST);
        s.text(5, 1, -17, "killclaude.sign.run_up", 4);
        p.site.camera("", 6, 7, -6, -3, 0, -28);
    }

    /** Before the boss: supplies, and room to wait for the others. */
    private static void toolShed(Piece p) {
        Sculpt s = p.s;
        Space.build(s, Sdf.box(-8, 1, -20, 8, 8, -5), null, 1, Space.Bays.STRAIGHT);
        p.enter(false);
        p.exit(0, 1, -20, Direction.NORTH);
        p.site.arrival("boss", 0.5, 1, -8.5, 180);
        p.site.supply("tool_shed", -7, 1, -13, Direction.EAST);
        p.site.supply("tool_shed_money", 7, 1, -13, Direction.WEST, SupplyKind.MONEY);
        s.text(4, 1, -18, "killclaude.sign.tool_shed", 4);
        p.site.camera("", 6, 6, -6, -3, 1, -20);
    }
}
