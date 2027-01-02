package com.killclaude.rooms.content.onboarding.hidden.firework;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;
import static com.killclaude.rooms.level.Site.turret;

import com.killclaude.rooms.kit.Mix;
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
import net.minecraft.world.level.block.Blocks;

/** The rooms of The Firework Shed. Each is written on its own, from its doorway at (0, 1, 0) going north; see {@link Piece}. */
public final class FireworkShed {
    private FireworkShed() {}

    public static final Look LOOK = new ShedLook();
    private static final Mix PAPER = Mix.of(Blocks.WHITE_WOOL);

    public static final RoomSet SET = new RoomSet("firework_shed", LOOK, new BlockPos(1536, 112, 0),
            new Room("fuse_room", FireworkShed::fuseRoom),
            List.of(new Room("packing_floor", FireworkShed::packingFloor), new Room("drying_loft", FireworkShed::dryingLoft), new Room("mixing_bowl", FireworkShed::mixingBowl),
                    new Room("test_range", FireworkShed::testRange), new Room("chimney_hall", FireworkShed::chimneyHall), new Room("rocket_rack", FireworkShed::rocketRack)),
            List.of(new Room("paper_store", FireworkShed::paperStore), new Room("fuse_gallery", FireworkShed::fuseGallery)),
            new Room("last_shelf", FireworkShed::lastShelf),
            List.of(new Room("proving_ground", ProvingGround::build), new Room("round_yard", RoundYard::build)),
            List.of(new Strength(7, 2), new Strength(12, 2), new Strength(17, 3)),
            "A workshop full of powder kegs. Hit one and it goes off a second later, and sets off the next. In its fights you may have a keg delivered beside somebody, or damp the fuses for a while.");

    /** The first room: a paper wall in the way, a keg in front of it, and nothing that can hurt you but the keg. */
    private static void fuseRoom(Piece p) {
        Sculpt s = p.s;
        Space.build(s, Sdf.box(-8, 1, -21, 8, 8, -5), null, 1, Space.Bays.STRAIGHT);
        p.enter(false);
        p.exit(0, 1, -21, Direction.NORTH);
        p.plug("paper", -2, 1, -24, 2, 4, -24, PAPER);
        p.keg(0, 1, -20);
        p.keg(-5, 1, -14);
        p.keg(5, 1, -12);
        s.text(4, 1, -19, "killclaude.sign.fuse_room", 4);
        shelf(s, -8, -10, 3);
        shelf(s, 8, -18, 3);
        p.site.camera("", 6, 6, -6, -3, 1, -22);
    }

    /** One wide floor with packing tables across it: kegs on both sides of every table. */
    private static void packingFloor(Piece p) {
        Sculpt s = p.s;
        Space.build(s, Sdf.slabRound(-17, 1, -37, 17, 11, -5, 5), null, 1, Space.Bays.STRAIGHT);
        p.enter(true);
        p.exit(0, 1, -37, Direction.NORTH);
        for (int[] t : new int[][] {{-11, -14}, {5, -14}, {-4, -21}, {-12, -28}, {6, -28}}) table(s, t[0], t[1], 7);
        p.keg(-8, 1, -17);
        p.keg(8, 1, -17);
        p.keg(-9, 1, -24);
        p.keg(0, 1, -25);
        p.keg(9, 1, -24);
        p.keg(-3, 1, -32);
        p.keg(12, 1, -31);
        p.fight(box(-15, 1, -35, 15, 6, -9), ground(-9, 1, -20), ground(9, 1, -20), ground(-8, 1, -32), ground(8, 1, -33), ground(0, 1, -29), ground(-13, 1, -24), ground(13, 1, -24),
                air(-10, 6, -30), air(10, 6, -30), turret(0, 1, -34));
        p.site.supply("packing_floor", -16, 1, -21, Direction.EAST);
        p.site.camera("", 14, 8, -8, -4, 1, -26);
    }

    /** Two floors, open in the middle. Kegs stand along the edge above, and the way out is up there. */
    private static void dryingLoft(Piece p) {
        Sculpt s = p.s;
        Sdf hall = Sdf.box(-14, 1, -35, 14, 16, -5);
        Space.build(s, hall, null, 1, Space.Bays.STRAIGHT);
        Sdf upper = Sdf.box(-20, 6, -40, 20, 6, -15).cut(Sdf.box(-7, 5, -27, 7, 7, -10));
        Halls.platform(s, hall, upper, 7);
        for (int x : new int[] {-8, 8}) for (int z : new int[] {-28, -20}) s.box(x, 1, z, x, 4, z, LOOK.shaft);
        s.flight(-12, 1, -9, Direction.NORTH, 3, 6, LOOK.step, LOOK.fill);
        s.flight(10, 1, -9, Direction.NORTH, 3, 6, LOOK.step, LOOK.fill);
        p.enter(true);
        p.exit(0, 7, -35, Direction.NORTH);
        // Rockets hung up to dry over the gap.
        for (int z : new int[] {-24, -18}) {
            for (int x : new int[] {-4, 0, 4}) {
                s.box(x, 13, z, x, 16, z, Blocks.CHAIN);
                s.box(x, 11, z, x, 12, z, Blocks.WHITE_TERRACOTTA);
                s.set(x, 10, z, Blocks.LIME_TERRACOTTA);
            }
        }
        table(s, -3, -16, 7);
        table(s, -3, -30, 7);
        p.keg(-5, 1, -12);
        p.keg(5, 1, -21);
        p.keg(-4, 1, -25);
        p.keg(-9, 7, -18);
        p.keg(9, 7, -23);
        p.keg(-5, 7, -29);
        p.keg(5, 7, -29);
        p.fight(box(-12, 1, -33, 12, 12, -9), ground(0, 1, -22), ground(-5, 1, -20), ground(5, 1, -26), ground(0, 1, -33), ground(-12, 7, -24), ground(12, 7, -28), ground(8, 7, -32),
                air(-6, 9, -22), air(6, 9, -20), turret(-8, 7, -32));
        p.site.supply("drying_loft", 13, 1, -30, Direction.WEST);
        p.site.camera("", 12, 13, -7, -4, 4, -28);
    }

    /** A round room round a sunken floor. What rolls in goes off among whatever is down there. */
    private static void mixingBowl(Piece p) {
        Sculpt s = p.s;
        double cx = 0.5, cz = -20.5;
        Space.build(s, Sdf.cylinder(cx, cz, 16.3, 1, 12), null, 1, Space.Bays.round(cx, cz, 12));
        Sdf bowl = Sdf.cylinder(cx, cz, 9.5, -3, 0);
        s.fill(Sdf.cylinder(cx, cz, 11.2, -5, 0), LOOK.dark);
        s.fill(Sdf.cylinder(cx, cz, 9.5, -4, -4), LOOK.floor);
        s.carve(bowl);
        s.fill(Sdf.cylinder(cx, cz, 10.7, 0, 0).cut(Sdf.cylinder(cx, cz, 9.5, 0, 0)), LOOK.rim);
        s.flight(1, -3, -14, Direction.SOUTH, 3, 4, LOOK.step, LOOK.fill);
        s.flight(-7, -3, -20, Direction.WEST, 3, 4, LOOK.step, LOOK.fill);
        p.enter(true);
        p.exit(-16, 1, -21, Direction.WEST);
        // The bowl's own drain, where the powder went.
        s.fill(Sdf.cylinder(cx, cz, 2.3, -4, -4), LOOK.dark);
        s.set(0, -4, -21, LOOK.light);
        p.keg(5, -3, -24);
        p.keg(-3, -3, -26);
        p.keg(6, -3, -17);
        p.keg(12, 1, -16);
        p.keg(9, 1, -31);
        p.keg(-7, 1, -32);
        p.keg(-10, 1, -12);
        p.fight(box(-14, -3, -34, 14, 6, -8), ground(0, -3, -24), ground(3, -3, -20), ground(-5, -3, -23), ground(5, -3, -27), ground(13, 1, -22), ground(2, 1, -34), ground(-12, 1, -28),
                air(-8, 6, -26), air(9, 6, -24), turret(0, -3, -21));
        p.site.supply("mixing_bowl", 15, 1, -21, Direction.WEST);
        p.site.camera("", 11, 8, -9, -4, -2, -24);
    }

    /** A long lane with low walls to go between, and something at the far end that shoots down it. */
    private static void testRange(Piece p) {
        Sculpt s = p.s;
        Space.build(s, Sdf.box(-9, 1, -47, 9, 9, -5), Space.barrel(-9, 9, 5, 5, true), 1, Space.Bays.STRAIGHT);
        p.enter(true);
        p.exit(9, 1, -41, Direction.EAST);
        for (int[] w : new int[][] {{-6, -13}, {1, -13}, {-3, -20}, {5, -20}, {-7, -27}, {1, -27}, {-3, -34}, {5, -34}}) {
            s.box(w[0], 1, w[1], w[0] + 3, 2, w[1], LOOK.cover);
            s.box(w[0], 3, w[1], w[0] + 3, 3, w[1], Sculpt.slab(LOOK.slab, false));
        }
        // The target he tested on: rings on the end wall.
        for (int r = 3; r >= 0; r--) {
            for (int x = -r; x <= r; x++) {
                for (int y = -r; y <= r; y++) if (Math.hypot(x, y) < r + 0.5) s.set(x, 5 + y, -48, r % 2 == 1 ? LOOK.rim : LOOK.base);
            }
        }
        s.box(-1, 1, -46, 1, 1, -44, LOOK.base);
        p.keg(-3, 1, -16);
        p.keg(4, 1, -17);
        p.keg(1, 1, -23);
        p.keg(-6, 1, -24);
        p.keg(4, 1, -30);
        p.keg(-4, 1, -31);
        p.keg(-3, 1, -40);
        p.keg(4, 1, -43);
        p.fight(box(-8, 1, -45, 8, 6, -9), ground(-5, 1, -30), ground(6, 1, -31), ground(0, 1, -30), ground(-6, 1, -38), ground(0, 1, -38), ground(6, 1, -37), ground(-6, 1, -43),
                air(-4, 6, -36), air(4, 6, -32), turret(0, 2, -45));
        p.site.supply("test_range", -8, 1, -24, Direction.EAST);
        p.site.camera("", -7, 7, -7, 2, 2, -30);
    }

    /** A chimney fills the middle, so nobody sees what comes round it. The way out is up on the terrace behind. */
    private static void chimneyHall(Piece p) {
        Sculpt s = p.s;
        double cx = 0.5, cz = -21.5;
        Space.build(s, Sdf.box(-17, 1, -41, 17, 13, -5), null, 1, Space.Bays.STRAIGHT);
        s.fill(Sdf.cylinder(cx, cz, 5.4, 1, 14), LOOK.course);
        s.fill(Sdf.cylinder(cx, cz, 6.3, 1, 1), LOOK.base);
        s.fill(Sdf.cylinder(cx, cz, 6.3, 9, 9), LOOK.rim);
        // Four fires in it. They give the ring its light.
        for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            for (int w = -1; w <= 1; w++) {
                for (int y = 2; y <= 4; y++) s.set((int) Math.floor(cx + d[0] * 5 + d[1] * w), y, (int) Math.floor(cz + d[1] * 5 + d[0] * w), y == 4 && w != 0 ? Blocks.CHISELED_SANDSTONE.defaultBlockState() : LOOK.light);
            }
        }
        s.box(-17, 1, -41, 17, 3, -35, LOOK.fill);
        s.box(-17, 3, -41, 17, 3, -35, LOOK.floor);
        s.box(-17, 3, -35, 17, 3, -35, LOOK.rim);
        s.flight(-15, 1, -32, Direction.NORTH, 4, 3, LOOK.step, LOOK.fill);
        s.flight(12, 1, -32, Direction.NORTH, 4, 3, LOOK.step, LOOK.fill);
        p.enter(true);
        p.exit(0, 4, -41, Direction.NORTH);
        table(s, -14, -14, 4);
        table(s, 11, -14, 4);
        p.keg(-9, 1, -14);
        p.keg(9, 1, -14);
        p.keg(-11, 1, -22);
        p.keg(11, 1, -22);
        p.keg(0, 1, -31);
        p.keg(-7, 4, -36);
        p.keg(7, 4, -36);
        p.fight(box(-15, 1, -39, 15, 8, -9), ground(-13, 1, -20), ground(13, 1, -20), ground(-6, 1, -31), ground(6, 1, -31), ground(-10, 1, -28), ground(10, 1, -28), ground(0, 4, -38),
                air(-11, 6, -26), air(11, 6, -26), turret(-12, 4, -38), turret(12, 4, -38));
        p.site.supply("chimney_hall", 16, 1, -25, Direction.WEST);
        p.site.camera("", 14, 10, -7, -6, 2, -28);
    }

    /** Big rockets stand in a trench across the room. Two bridges lead over it, and a keg at the edge sends things down. */
    private static void rocketRack(Piece p) {
        Sculpt s = p.s;
        Space.build(s, Sdf.box(-15, 1, -41, 15, 12, -5), null, 1, Space.Bays.STRAIGHT);
        s.box(-18, -9, -30, 18, 0, -17, LOOK.base);
        s.box(-15, -8, -28, 15, 0, -19, Sculpt.AIR);
        s.box(-15, -9, -28, 15, -9, -19, LOOK.dark);
        for (int z : new int[] {-29, -18}) s.box(-15, 0, z, 15, 0, z, LOOK.rim);
        for (int x : new int[] {-11, 8}) {
            s.box(x, 0, -28, x + 3, 0, -19, LOOK.fill);
            s.box(x, -1, -28, x, -1, -19, LOOK.beam);
            s.box(x + 3, -1, -28, x + 3, -1, -19, LOOK.beam);
        }
        for (int x : new int[] {-4, 0, 4}) {
            Sdf body = Sdf.cylinder(x + 0.5, -23.5, 1.6, -8, 3);
            s.fill(body, Mix.of(Blocks.WHITE_TERRACOTTA));
            s.fill(Sdf.cylinder(x + 0.5, -23.5, 1.6, 1, 1), LOOK.rim);
            s.fill(Sdf.cylinder(x + 0.5, -23.5, 1.1, 4, 5), Mix.of(Blocks.ORANGE_TERRACOTTA));
            s.set(x, 6, -24, Blocks.ORANGE_TERRACOTTA);
            s.set(x, -8, -22, LOOK.light);
        }
        p.site.pits.add(box(-15, -9, -28, 15, -3, -19));
        p.enter(true);
        p.exit(0, 1, -41, Direction.NORTH);
        table(s, -3, -14, 7);
        table(s, -3, -35, 7);
        p.keg(-6, 1, -12);
        p.keg(6, 1, -12);
        p.keg(-13, 1, -16);
        p.keg(13, 1, -16);
        p.keg(-13, 1, -32);
        p.keg(13, 1, -32);
        p.keg(0, 1, -31);
        p.fight(box(-13, 1, -39, 13, 7, -8), ground(-9, 1, -34), ground(9, 1, -34), ground(-5, 1, -38), ground(5, 1, -38), ground(0, 1, -33), ground(0, 1, -17), ground(12, 1, -38),
                air(-6, 6, -28), air(6, 6, -28), turret(-7, 1, -38), turret(7, 1, -38));
        p.site.supply("rocket_rack", -14, 1, -13, Direction.EAST);
        p.site.camera("", 13, 9, -7, -4, 0, -28);
    }

    /** Nobody to fight: a row of kegs all the way to a paper wall. Light the first and watch. */
    private static void fuseGallery(Piece p) {
        Sculpt s = p.s;
        Space.build(s, Sdf.box(-8, 1, -33, 8, 8, -5), null, 1, Space.Bays.STRAIGHT);
        Halls.corridor(s, -4, -34, -4, -39, 1);
        Space.build(s, Sdf.box(-8, 1, -46, 0, 6, -40), null, 1, Space.Bays.STRAIGHT);
        p.enter(false);
        p.exit(8, 1, -27, Direction.EAST);
        Halls.mouth(s, -4, 1, -33, Direction.SOUTH);
        // The end wall's own post stands where the last keg goes. Inside it, no burst could see the keg.
        s.box(-6, 1, -32, -2, 5, -32, Sculpt.AIR);
        p.plug("store", -6, 1, -36, -2, 5, -36, PAPER);
        for (int i = 0; i < 8; i++) p.keg(-4, 1, -11 - i * 3);
        p.site.supply("gallery", -4, 1, -45, Direction.SOUTH, SupplyKind.MONEY);
        p.site.supply("fuse_gallery", 7, 1, -17, Direction.WEST);
        shelf(s, 8, -9, 3);
        shelf(s, -8, -19, 3);
        s.text(2, 1, -8, "killclaude.sign.fuse_gallery", 4);
        p.site.camera("", 6, 6, -6, -5, 1, -30);
    }

    /** Nobody to fight: supplies, and more of them behind a paper wall for whoever brings the keg over. */
    private static void paperStore(Piece p) {
        Sculpt s = p.s;
        Space.build(s, Sdf.box(-8, 1, -24, 8, 8, -5), null, 1, Space.Bays.STRAIGHT);
        // The store behind the paper, off to the side.
        Halls.corridor(s, -9, -15, -14, -15, 1);
        Space.build(s, Sdf.box(-20, 1, -18, -15, 6, -12), null, 1, Space.Bays.STRAIGHT);
        p.enter(false);
        p.exit(0, 1, -24, Direction.NORTH);
        Halls.mouth(s, -8, 1, -15, Direction.EAST);
        p.plug("store", -11, 1, -17, -11, 5, -13, PAPER);
        p.site.supply("store", -19, 1, -15, Direction.EAST, SupplyKind.MONEY);
        p.site.supply("paper_store", 7, 1, -15, Direction.WEST);
        // Nearly in line with the wall, so that a blow at it from anywhere behind sends it there.
        p.keg(1, 1, -16);
        p.keg(3, 1, -20);
        shelf(s, 8, -9, 3);
        shelf(s, -8, -21, 3);
        s.text(5, 1, -11, "killclaude.sign.paper_store", 4);
        p.site.camera("", 6, 6, -6, -9, 2, -18);
    }

    /** Before the boss: supplies, and room to wait for the others. */
    private static void lastShelf(Piece p) {
        Sculpt s = p.s;
        Space.build(s, Sdf.box(-8, 1, -20, 8, 8, -5), null, 1, Space.Bays.STRAIGHT);
        p.enter(false);
        p.exit(0, 1, -20, Direction.NORTH);
        p.site.arrival("boss", 0.5, 1, -8.5, 180);
        p.site.supply("last_shelf", -7, 1, -13, Direction.EAST);
        p.site.supply("last_shelf_money", 7, 1, -13, Direction.WEST, SupplyKind.MONEY);
        shelf(s, -8, -17, 3);
        shelf(s, 8, -17, 3);
        s.text(4, 1, -18, "killclaude.sign.last_shelf", 4);
        p.site.camera("", 6, 6, -6, -3, 1, -20);
    }

    // ---- Things in them -----------------------------------------------------------------------------

    /** A packing table from x on, low enough to shoot over and jump on. */
    private static void table(Sculpt s, int x, int z, int width) {
        for (int w = 0; w < width; w++) {
            s.set(x + w, 1, z, w == 0 || w == width - 1 ? LOOK.base : LOOK.cover);
            s.set(x + w, 1, z + 1, w == 0 || w == width - 1 ? LOOK.base : LOOK.cover);
        }
    }

    /** Rolls of paper stacked against a side wall. */
    private static void shelf(Sculpt s, int x, int z, int length) {
        for (int i = 0; i < length; i++) {
            s.set(x, 1, z - i, LOOK.base);
            s.set(x, 2, z - i, i % 2 == 0 ? Blocks.WHITE_WOOL : Blocks.LIME_WOOL);
        }
    }
}
