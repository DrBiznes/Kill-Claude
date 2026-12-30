package com.killclaude.rooms.content.onboarding.hidden.moving_parts;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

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
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

/**
 * Moving Parts, the parkour wing (FIRST_PLAYABLE §3): one shuttle over a drop, a turntable with bites
 * out of it, three lifts out of step, a shaft you climb with all of them, then the engine shed. It looks like
 * a garden railway (STORY §5e): the lesson was getting around.
 */
public final class MovingParts {
    private MovingParts() {}

    /** The engine shed's middle and floor. */
    private static final int SHED = -45, SHED_Z = 192, SHED_FEET = 58;

    public static Site build() {
        Site site = new Site("moving_parts", new BlockPos(1024, 112, 0), 0x30F1A9L);
        site.mapInside = true;
        Sculpt s = site.sculpt;
        s.look = Looks.RAILWAY;
        Halls.lobby(site, s, 0, 0, 1, Direction.SOUTH, "killclaude.sign.moving_parts");
        // The fights on the way shut no doors, so a later one that has begun puts an earlier one behind them.
        site.hints(site.id)
                .step("disc", live -> Stream.of("disc", "lifts", "shaft", "shed").noneMatch(id -> live.isCleared(id) || !id.equals("disc") && live.fighting(id)))
                .step("lifts", live -> Stream.of("lifts", "shaft", "shed").noneMatch(id -> live.isCleared(id) || !id.equals("lifts") && live.fighting(id)))
                .step("shaft", live -> !live.isCleared("shaft") && !live.isCleared("shed") && !live.fighting("shed"))
                .step("boss", live -> !live.isCleared("shed"))
                .step("wool", live -> true);
        gap(site, s);
        disc(site, s);
        lifts(site, s);
        shaft(site, s);
        shed(site, s);
        Halls.corridor(s, 0, 9, 0, 21, 1);
        Halls.corridor(s, 0, 67, 0, 80, 1);
        Halls.corridor(s, 0, 116, 0, 129, 1);
        Halls.corridor(s, 0, 163, 0, 176, 28);
        Halls.corridor(s, -17, 192, -29, 192, 58);
        s.depth = 0.6f;
        Halls.woolRoom(site, s, "moving_parts", -82, 192, 58, Direction.EAST);
        Halls.corridor(s, -61, 192, -73, 192, 58);
        s.clear(-29, 58, 190, -26, 61, 194);
        Halls.gate(site, s, "shed_in", -23, 58, 192, Direction.EAST, false);
        Halls.gate(site, s, "shed_out", -66, 58, 192, Direction.EAST, true);
        Halls.mouth(s, 0, 1, 20, Direction.SOUTH);
        Halls.mouth(s, 0, 1, 68, Direction.NORTH);
        Halls.mouth(s, 0, 1, 128, Direction.SOUTH);
        Halls.mouth(s, 0, 28, 164, Direction.NORTH);
        site.camera("lobby", 0, 4, 8, 0, 3, -8).camera("gap", -2, 6, 21, 1, 1, 60).camera("gap_low", 10, 5, 42, -10, -9, 40).camera("disc", -6, 8, 80, 2, 0, 102).camera("lifts", -13, 5, 131, 4, 16, 158)
                .camera("shaft", 10, 34, 178, -6, 48, 204).camera("shaft_top", -8, 61, 200, 4, 40, 186).camera("shed", -32, 63, 199, -54, 66, 186).camera("shed_up", -40, 60, 206, -48, 82, 186).camera("wool", -74, 61, 197, -84, 59, 190);
        return site;
    }

    private static void gap(Site site, Sculpt s) {
        s.depth = 0.12f;
        Sdf hall = Sdf.slabRound(-14, -27, 20, 14, 18, 68, 2);
        Space.build(s, hall, Space.barrel(-14, 14, 9, 9.5, true), 1, Space.Bays.STRAIGHT);
        Halls.pool(s, hall, -27);
        // The line that used to go where the shuttle goes now.
        Props.viaduct(s, -8, -9, 28, 59, -26, 45);
        Halls.platform(s, hall, Sdf.box(-20, 0, 18, 20, 0, 27), 1);
        Halls.platform(s, hall, Sdf.box(-20, 0, 60, 20, 0, 70), 1);
        Halls.platform(s, hall, Sdf.slabRound(6, 0, 41, 20, 0, 47, 2), 1);
        Halls.shuttle(site, s, "gap", -2, 28, 2, 32, 1, Direction.SOUTH, 27, 3.2, 1.6);
        site.link(0, 1, 44, 8, 1, 44).route(0, 1, 30, 0, 1, 44).route(0, 1, 44, 0, 1, 57);
        site.supply("gap", 12, 1, 44, Direction.WEST, SupplyKind.MONEY);
        Props.signal(s, -7, 1, 26, Direction.EAST, 5);
        Props.signal(s, 7, 1, 61, Direction.WEST, 5);
        Props.bench(s, 9, 1, 21, Direction.SOUTH, 3);
        Props.luggage(s, 12, 1, 22);
        Props.flowerBed(s, -12, 1, 21, -8, 23, Blocks.WHITE_TULIP, Blocks.OXEYE_DAISY);
        Props.flowerBed(s, 8, 1, 65, 12, 67, Blocks.DANDELION, Blocks.OXEYE_DAISY);
        for (int z : new int[] {28, 44, 60}) Props.lantern(s, 0, 13, z);
        Props.renovation(s, -13, 1, 67, Direction.NORTH, "killclaude.sign.order_moving");
        Props.clock(s, 0, 12, 69, Direction.NORTH, 3);
        site.pits.add(box(-20, -32, 16, 20, -4, 72));
    }

    private static void disc(Site site, Sculpt s) {
        s.depth = 0.3f;
        Sdf hall = Sdf.cylinder(0.5, 98.5, 20, -27, 19);
        Space.build(s, hall, Space.dome(0.5, 98.5, 20, 10, 10), 1, Space.Bays.round(0.5, 98.5, 16));
        Halls.pool(s, hall, -27);
        Halls.platform(s, hall, Sdf.box(-22, 0, 76, 22, 0, 86), 1);
        Halls.platform(s, hall, Sdf.box(-22, 0, 111, 22, 0, 120), 1);
        Halls.platform(s, hall, Sdf.box(-22, 0, 95, -14, 0, 102), 1);
        Halls.turntable(site, s, "disc", 0, 98, 1, 0.25);
        // What turns it: a brick pier with a copper bearing.
        s.fill(Sdf.lathe(0.5, 98.5, 7, -27, -4, y -> 2.4 + 3.5 * Math.pow(Math.min(1, (y + 27) / 24.0), 6)), Mix.of(Blocks.BRICKS));
        s.fill(Sdf.cylinder(0.5, 98.5, 6.2, -5, -5), Mix.of(Blocks.STRIPPED_SPRUCE_WOOD));
        s.fill(Sdf.cylinder(0.5, 98.5, 1, -3, -2), Mix.of(Blocks.WAXED_COPPER_BLOCK));
        site.supply("disc", -18, 1, 98, Direction.EAST, SupplyKind.MONEY);
        Props.signal(s, -12, 1, 84, Direction.EAST, 5);
        Props.signal(s, 12, 1, 113, Direction.WEST, 5);
        Props.lampPost(s, 10, 1, 83, 4);
        Props.lampPost(s, -10, 1, 114, 4);
        site.pits.add(box(-22, -32, 76, 22, -2, 120));
        site.fights.add(new Site.Fight("disc", box(-10, 1, 88, 10, 5, 108), List.of(), List.of(), List.of(air(-14, 6, 108), air(14, 6, 104), air(14, 5, 92)), 6, 1, false, null, null));
        Onb.plants(s, -20, 0, 78, 20, 0, 119, 0.5);
    }

    private static void lifts(Site site, Sculpt s) {
        s.depth = 0.42f;
        Sdf hall = Sdf.slabRound(-16, 1, 128, 16, 47, 164, 2);
        Space.build(s, hall, Space.barrel(-16, 16, 38, 10, true), 1, Space.Bays.STRAIGHT);
        column(s, -11, 144, 1, 7);
        column(s, -5, 145, 1, 7);
        column(s, 9, 146, 1, 16);
        Halls.platform(s, hall, Sdf.box(-13, 9, 142, -3, 9, 147), 10);
        Halls.platform(s, hall, Sdf.box(5, 18, 142, 13, 18, 150), 19);
        Halls.platform(s, hall, Sdf.box(-5, 27, 158, 20, 27, 166), 28);
        Halls.lift(site, s, "lift_a", -10, 136, -6, 140, 1, 9, 2.6, 1.6);
        Halls.lift(site, s, "lift_b", -1, 142, 3, 146, 10, 9, 2.2, 1.3);
        Halls.lift(site, s, "lift_c", 7, 152, 11, 156, 19, 9, 3.0, 1.2);
        site.supply("lifts", 13, 28, 162, Direction.WEST);
        site.supply("under", -13, 1, 161, Direction.NORTH, SupplyKind.MONEY);
        // Behind the coal store.
        s.box(-15, 1, 158, -10, 3, 158, Blocks.SPRUCE_PLANKS);
        s.box(-15, 4, 158, -10, 4, 158, Sculpt.slab(Blocks.SPRUCE_SLAB, false));
        site.fights.add(new Site.Fight("lifts", box(-13, 10, 142, -3, 13, 147), List.of(), List.of(), List.of(air(0, 20, 154), air(-9, 18, 156), air(9, 14, 134), air(-2, 24, 136)), 9, 2,
                false, null, null));
        // One that never left: the engine stands on a stretch of its own track.
        for (int z = 132; z <= 142; z++) s.box(11, 0, z, 13, 0, z, z % 2 == 0 ? Blocks.SPRUCE_PLANKS : Blocks.COBBLESTONE);
        Props.engine(s, 12, 1, 137, Direction.SOUTH);
        Props.lampPost(s, 8, 1, 131, 4);
        Props.bench(s, -14, 1, 132, Direction.EAST, 3);
        Onb.tree(s, 2, 1, 153, 9, 4.2);
        s.fill(Sdf.cylinder(2.5, 153.5, 3, 0, 0), Mix.of(Blocks.MOSS_BLOCK));
        Props.clock(s, 0, 38, 165, Direction.NORTH, 4);
        for (int[] l : new int[][] {{-8, 30, 136}, {8, 34, 144}, {-8, 26, 152}}) Props.lantern(s, l[0], l[1], l[2]);
        Onb.plants(s, -16, 0, 128, 16, 0, 164, 0.8);
    }

    /** Brick, with a wooden collar under whatever it carries. */
    public static void column(Sculpt s, int x, int z, int y0, int y1) {
        s.fill(Sdf.lathe(x + 0.5, z + 0.5, 2.6, y0, y1, y -> y < y0 + 1 || y > y1 ? 2.3 : 1.6),
                (bx, y, bz, seed, depth) -> y >= y1 - 1 ? s.look.beam : y == y0 ? s.look.foot : s.look.under.at(bx, y, bz, seed, depth));
    }

    private static void shaft(Site site, Sculpt s) {
        s.depth = 0.6f;
        Sdf hall = Sdf.cylinder(0.5, 192.5, 18.3, 28, 78);
        Space.build(s, hall, Space.dome(0.5, 192.5, 18.3, 68, 11), 28, Space.Bays.round(0.5, 192.5, 12));
        s.fill(Sdf.lathe(0.5, 192.5, 5, 28, 30, y -> 4.5 - (y - 28) * 0.6), Mix.of(Blocks.BRICKS));
        // Two steps up to the turntable.
        s.box(-15, 28, 184, -12, 29, 187, s.look.cover);
        s.box(-15, 28, 190, -12, 31, 193, s.look.cover);
        for (int[] c : new int[][] {{29, 184}, {31, 190}}) s.box(-15, c[0], c[1], -12, c[0], c[1] + 3, s.look.border);
        Halls.turntable(site, s, "shaft_disc", 0, 192, 33, -0.3);
        Halls.platform(s, hall, Sdf.box(12, 33, 188, 20, 33, 196), 34);
        Halls.lift(site, s, "shaft_lift", 11, 198, 14, 201, 34, 12, 3.2, 1.5);
        Halls.platform(s, hall, Sdf.box(4, 45, 203, 20, 45, 212), 46);
        Halls.shuttle(site, s, "shaft_shuttle", 5, 198, 8, 201, 46, Direction.NORTH, 17, 3.2, 1.4);
        Halls.platform(s, hall, Sdf.box(-20, 45, 172, 20, 45, 179), 46);
        Halls.lift(site, s, "shaft_lift2", -12, 181, -9, 184, 46, 12, 3.4, 1.4);
        Halls.platform(s, hall, Sdf.box(-20, 57, 186, 4, 57, 212).cut(Sdf.cylinder(0.5, 192.5, 9, 57, 57)), 58);
        Onb.drips(s, -18, 28, 174, 18, 60, 211, 0.02);
        site.supply("shaft", 1, 46, 176, Direction.SOUTH, SupplyKind.MONEY);
        Onb.plants(s, -18, 27, 174, 18, 27, 211, 0.9);
        site.fights.add(new Site.Fight("shaft", box(4, 46, 203, 16, 50, 211), List.of(), List.of(), List.of(air(0, 52, 192), air(-9, 50, 201), air(9, 54, 185), air(-3, 56, 184)), 12, 2,
                false, null, null));
    }

    /**
     * The engine shed: a turntable one step up from the floor, three lifts that lead from one wall ledge to the next, and
     * nothing else in the way. The branch's boss lives here (docs/BOSSES.md).
     */
    private static void shed(Site site, Sculpt s) {
        s.depth = 0.5f;
        double cx = SHED + 0.5, cz = SHED_Z + 0.5;
        Sdf hall = Sdf.cylinder(cx, cz, 17, SHED_FEET, SHED_FEET + 27);
        Space.build(s, hall, Space.dome(cx, cz, 17, SHED_FEET + 20, 8.5), SHED_FEET, Space.Bays.round(cx, cz, 12));
        s.fill(Sdf.cylinder(cx, cz, 12.2, SHED_FEET - 4, SHED_FEET - 1), Mix.of(Blocks.BRICKS));
        s.carve(Sdf.cylinder(cx, cz, 11.2, SHED_FEET - 1, SHED_FEET - 1));
        s.fill(Sdf.cylinder(cx, cz, 11.2, SHED_FEET - 2, SHED_FEET - 2), Mix.of(Blocks.COBBLESTONE));
        s.fill(Sdf.torus(cx, SHED_FEET - 1.5, cz, 8.5, 0.6), Mix.of(Blocks.WAXED_COPPER_BLOCK));
        Halls.turntable(site, s, "shed_disc", SHED, SHED_Z, SHED_FEET + 1, 0.18);
        ledge(s, cx, cz, 75, 135, SHED_FEET + 8);
        ledge(s, cx, cz, 165, 225, SHED_FEET + 14);
        ledge(s, cx, cz, 255, 345, SHED_FEET + 20);
        shedLift(site, s, "shed_a", 60, SHED_FEET, 8);
        shedLift(site, s, "shed_b", 150, SHED_FEET + 8, 6);
        shedLift(site, s, "shed_c", 240, SHED_FEET + 14, 6);
        site.supply("shed", -33, SHED_FEET, 200, Direction.NORTH);
        site.supply("shed_top", SHED, SHED_FEET + 20, SHED_Z - 14, Direction.SOUTH, SupplyKind.MONEY);
        StationmasterArena.build(site, s, SHED, SHED_Z, SHED_FEET);
    }

    private static void ledge(Sculpt s, double cx, double cz, double from, double to, int feet) {
        for (int x = (int) cx - 19; x <= cx + 19; x++) {
            for (int z = (int) cz - 19; z <= cz + 19; z++) {
                double dx = x + 0.5 - cx, dz = z + 0.5 - cz, r = Math.hypot(dx, dz), a = Math.toDegrees(Math.atan2(dz, dx));
                if (a < 0) a += 360;
                if (r > 17.6 || r < 12.6 || a < from || a > to) continue;
                s.set(x, feet - 1, z, r < 13.7 ? s.look.rim : s.look.floor);
                s.set(x, feet - 2, z, s.look.fill);
                // Room to stand, whatever the wall has there.
                if (r <= 16.2) for (int h = 0; h < 3; h++) s.set(x, feet + h, z, Sculpt.AIR);
            }
        }
    }

    private static void shedLift(Site site, Sculpt s, String id, double degrees, int feet, int rise) {
        double a = Math.toRadians(degrees);
        int x = (int) Math.floor(SHED + 0.5 + Math.cos(a) * 13.8), z = (int) Math.floor(SHED_Z + 0.5 + Math.sin(a) * 13.8);
        // From the ground up, or out of the ledge it starts at.
        s.clear(x - 1, feet == SHED_FEET ? feet : feet - 1, z - 1, x + 2, feet + rise + 3, z + 2);
        Halls.lift(site, s, id, x - 1, z - 1, x + 1, z + 1, feet, rise, 2.2, 2.0);
    }
}
