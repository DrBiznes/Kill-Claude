package com.killclaude.rooms.content.cold_storage.hidden.sled;

import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;

import com.killclaude.director.LootRolls;
import com.killclaude.physics.slide.Chute;
import com.killclaude.physics.slide.Chute.Kind;
import com.killclaude.physics.slide.Chute.Point;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.WoolStand;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Slippery Slope (docs/layers/cold_storage/README.md §4c): from the top of a snowman's hat round his head, through his chest, round
 * his belly and into it. Each turn is worse than the one before.
 */
public final class SlipperySlope {
    private SlipperySlope() {}

    public static final String ID = "slippery_slope";
    public static final BlockPos ORIGIN = new BlockPos(-1024, 16, -1216);

    /** Where feet are on the hat and in the belly. */
    static final int HAT = 173, BELLY = 25;
    private static final double BASE_Y = 47, BASE_R = 40, CHEST_Y = 99, CHEST_R = 28, HEAD_Y = 135, HEAD_R = 20;
    /** Which way he looks, in degrees from the east, with the clock. */
    private static final double LOOKS = 108;
    /** Faster than this and the chest beside the wool opens, in ticks. */
    public static final int PAR = 1100;

    static final Chute CHUTE = new Chute(List.of(
            new Point(-8, HAT - 0.4, -5, 5.5), new Point(4, HAT - 0.6, -5, 5.5), new Point(18, HAT - 2.5, -4, 5.5), at(4, 33, 164, 6), at(38, 36, 157, 6),
            // Past his nose.
            at(66, 36, 150.5, 5.5, Kind.BOOST), at(82, 36, 149, 5.5), at(96, 36, 150.4, 5.5, Kind.GAP), new Point(-16, 148, 36, 7.5), new Point(-31, 143.5, 31, 7.5), new Point(-42, 138.5, 18, 6.5),
            at(188, 41, 133, 6), at(220, 38, 127, 5.5, Kind.OPEN_LEFT), at(255, 40, 121.5, 5.5), at(290, 42, 116, 6), at(325, 43, 110.5, 5.5, Kind.OPEN_LEFT), at(358, 43, 106, 5.5),
            // Through his chest.
            new Point(38, 103.5, 15, 5), new Point(25, 101.5, 18, 5), new Point(10, 99, 11, 5), new Point(-4, 96.5, 1, 5), new Point(-19, 94, -9, 5), new Point(-32, 91.5, -18, 5), new Point(-40, 88.5, -31, 5.5),
            // Round his belly, with less and less to hold on to.
            new Point(-37, 85, -45, 5.5, Kind.OPEN_LEFT), new Point(-23, 81, -54, 5.5), at(266, 58, 77, 5.5, Kind.BOOST), at(277, 58, 76, 5.5), at(288, 58, 77.4, 5.5, Kind.GAP),
            at(302, 58, 73.5, 7), at(325, 57, 67.5, 7), at(350, 57, 61.5, 7), at(375, 57, 56.5, 7, Kind.OPEN_LEFT), at(400, 57, 51.5, 7), at(425, 57, 47, 7), at(450, 57, 42.5, 6.5, Kind.OPEN_LEFT),
            at(475, 57, 38.5, 6), at(500, 56, 34.5, 5.5, Kind.OPEN), at(525, 55, 31, 5), at(545, 54, 28.5, 5),
            new Point(-49, 27, -24, 5), new Point(-37, 25.6, -30, 5), new Point(-25, 24.8, -25, 5), new Point(-15, 24.4, -14, 5), new Point(-8, 24.3, -4, 5), new Point(-2, 24.3, 5, 5)));

    private static Point at(double degrees, double r, double y, double half) {
        return at(degrees, r, y, half, Kind.WALLED);
    }

    private static Point at(double degrees, double r, double y, double half, Kind kind) {
        double a = Math.toRadians(degrees);
        return new Point(Math.cos(a) * r, y, Math.sin(a) * r, half, kind);
    }

    private static double along(double degrees, double r, double y) {
        Point p = at(degrees, r, y, 1);
        return CHUTE.nearest(new Vec3(p.x(), p.y(), p.z()), -1);
    }

    private static VoidCourse.Leg leg() {
        List<double[]> coins = new ArrayList<>();
        coins.addAll(VoidCourse.coins(along(30, 35, 158), 0, 6));
        coins.addAll(VoidCourse.coins(CHUTE.nearest(new Vec3(-31, 143.5, 31), -1), 0, 6));
        coins.addAll(VoidCourse.coins(along(215, 38, 128), -3.5, 7));
        coins.addAll(VoidCourse.coins(along(325, 43, 110.5), -3.5, 6));
        coins.addAll(VoidCourse.coins(CHUTE.nearest(new Vec3(25, 101.5, 18), -1), 0, 10));
        coins.addAll(VoidCourse.coins(along(312, 58, 71), 4, 6));
        coins.addAll(VoidCourse.coins(along(375, 57, 56.5), -4.5, 7));
        coins.addAll(VoidCourse.coins(along(450, 57, 42.5), -4, 7));
        List<Vec3> loose = new ArrayList<>();
        for (double a : new double[] {168, 172, 176}) loose.add(new Vec3(along(a + 10, 41, 135), a == 172 ? 2.5 : 1, 0));
        for (int h = 0; h < 3; h++) loose.add(new Vec3(along(280, 42, 118), -2, h));
        return new VoidCourse.Leg("slope", CHUTE, null, loose, coins,
                List.of(along(312, 58, 70), along(355, 57, 60.5), along(398, 57, 52), along(440, 57, 44)), null);
    }

    public static Site build() {
        Site site = new Site(ID, ORIGIN, 0x51099E7L);
        site.biome = Biomes.SNOWY_PLAINS;
        site.mapInside = true;
        Sculpt s = site.sculpt;
        s.look = new Look() {};
        snowman(s);
        VoidCourse.lay(s, CHUTE, s0 -> Math.floorMod((int) (s0 / 3), 2) == 0 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE, y -> Blocks.SNOW_BLOCK);
        belly(site, s);

        VoidCourse.lift(site, s, "start_back", -10, HAT, 8, Direction.EAST);
        site.arrival("in", -3.5, HAT, 7.5, 180);
        s.text(-1, HAT, 5, "killclaude.text.sled", 4, "key.left", "key.right", "key.forward", "key.back", "key.jump", "key.sneak");
        site.supply("top", 4, HAT, 10, Direction.NORTH);

        VoidCourse.bottom(site);
        Vec3 on = CHUTE.at(14), end = CHUTE.at(CHUTE.length() - 6);
        site.link(-4, HAT, 3, (int) end.x, BELLY, (int) end.z + 5);
        VoidCourse.Leg leg = leg();
        site.lying = VoidCourse.COIN * leg.coins().size();
        site.onSetup.add(live -> live.play(new Slope(live, leg)));
        site.hints(ID)
                .step("belly", live -> !live.isCleared("belly"))
                .step("wool", live -> true);
        site.camera("top", -6, HAT + 6, 14, on.x + 12, HAT - 4, on.z - 10)
                .camera("man", 75, 120, 120, 0, 90, 0)
                .camera("back", -90, 60, -110, 0, 95, 0)
                .camera("under", 95, 20, 30, 0, 80, 0)
                .camera("chest", 24, 109, 20, -10, 97, -3)
                .camera("belly", 17, BELLY + 7, 14, -8, BELLY + 2, -8)
                .camera("wool", -6, BELLY + 5, 6, 12, BELLY + 1, 16);
        for (int i = 0; i < 6; i++) {
            double a = 30 + i * CHUTE.length() / 6.3;
            Vec3 eye = CHUTE.at(a).add(0, 4, 0), look = CHUTE.at(a + 24);
            site.camera("ride_" + i, eye.x, eye.y, eye.z, look.x, look.y, look.z);
        }
        return site;
    }

    private static void snowman(Sculpt s) {
        ball(s, BASE_Y, BASE_R);
        ball(s, CHEST_Y, CHEST_R);
        ball(s, HEAD_Y, HEAD_R);
        // The hat, with a red band, flat on top.
        s.fill(Sdf.cylinder(0.5, 0.5, 27, 151, 152), Mix.of(Blocks.BLACK_CONCRETE));
        s.fill(Sdf.cylinder(0.5, 0.5, 19, 153, HAT - 1).cut(Sdf.cylinder(0.5, 0.5, 16, 153, HAT - 3)), (x, y, z, seed, depth) -> (y < 158 ? Blocks.RED_WOOL : Blocks.BLACK_CONCRETE).defaultBlockState());
        s.fill(Sdf.cylinder(0.5, 0.5, 17, HAT - 1, HAT - 1), Mix.of(Blocks.GRAY_WOOL));

        // Eyes, a smile and buttons of coal, and a carrot.
        double a = Math.toRadians(LOOKS);
        Vec3 way = new Vec3(Math.cos(a), 0, Math.sin(a)), side = new Vec3(-way.z, 0, way.x);
        for (int e = -1; e <= 1; e += 2) s.fill(Sdf.sphere(0.5 + way.x * 17.5 + side.x * 7 * e, 141, 0.5 + way.z * 17.5 + side.z * 7 * e, 2.7), Mix.of(Blocks.COAL_BLOCK));
        for (int i = -4; i <= 4; i++) {
            Vec3 p = way.scale(18).add(side.scale(i * 2.4));
            s.fill(Sdf.sphere(p.x, 125.5 + i * i * 0.35, p.z, 1.5), Mix.of(Blocks.COAL_BLOCK));
        }
        for (int i = 0; i <= 44; i++) {
            Vec3 p = way.scale(18 + i * 0.5);
            s.fill(Sdf.sphere(p.x, 135.5 + i * 0.05, p.z, 3.4 * (1 - i / 48.0) + 0.3), Mix.of(Blocks.ORANGE_CONCRETE));
        }
        for (int i = 0; i < 3; i++) {
            double h = 88 + i * 9, r = Math.sqrt(CHEST_R * CHEST_R - (h - CHEST_Y) * (h - CHEST_Y));
            s.fill(Sdf.sphere(way.x * r, h, way.z * r, 2.4), Mix.of(Blocks.COAL_BLOCK));
        }
        // His scarf, one end of it in the wind.
        s.fill(Sdf.torus(0.5, 119, 0.5, 18, 3.4), (x, y, z, seed, depth) -> stripe(Math.toDegrees(Math.atan2(z, x)) / 12));
        Vec3 knot = way.scale(20).add(side.scale(9)).add(0, 118, 0);
        for (int i = 0; i < 46; i++) {
            Vec3 p = knot.add(way.scale(-3 + i * 0.1)).add(side.scale(i * 0.35)).add(0, -i * 0.45 + 2 * Math.sin(i / 6.0), 0);
            int n = i;
            s.fill(Sdf.box(p.x - 2, p.y, p.z - 2, p.x + 2, p.y + 1, p.z + 2), (x, y, z, seed, depth) -> stripe(n / 5.0));
        }
        // Arms of branches. One of them waves.
        arm(s, 14, new Vec3(0, 111, 0), new double[][] {{24, 0}, {42, 13}, {58, 32}, {66, 48}});
        arm(s, 196, new Vec3(0, 101, 0), new double[][] {{24, 0}, {46, 5}, {62, 3}, {74, 12}});
    }

    private static net.minecraft.world.level.block.state.BlockState stripe(double at) {
        return (Math.floorMod((int) Math.floor(at), 2) == 0 ? Blocks.RED_WOOL : Blocks.GREEN_WOOL).defaultBlockState();
    }

    /** Hollow, so that what goes through it has room. */
    private static void ball(Sculpt s, double y, double r) {
        s.fill(Sdf.sphere(0.5, y, 0.5, r).cut(Sdf.sphere(0.5, y, 0.5, r - 3)), (x, by, z, seed, depth) -> (s.roll(x, by, z, 3) < 0.12 ? Blocks.CALCITE : Blocks.SNOW_BLOCK).defaultBlockState());
    }

    private static void arm(Sculpt s, double degrees, Vec3 from, double[][] points) {
        double a = Math.toRadians(degrees);
        Vec3[] line = new Vec3[points.length];
        for (int i = 0; i < line.length; i++) line[i] = from.add(Math.cos(a) * points[i][0], points[i][1], Math.sin(a) * points[i][0]);
        s.fill(Sdf.tube(1.6, line), Mix.of(Blocks.DARK_OAK_WOOD));
        Vec3 hand = line[line.length - 1];
        for (int finger = -1; finger <= 1; finger++) {
            Vec3 tip = hand.add(new Vec3(-Math.sin(a), 0, Math.cos(a)).scale(finger * 9)).add(Math.cos(a) * 4, 9 - Math.abs(finger) * 4, Math.sin(a) * 4);
            s.fill(Sdf.capsule(hand, tip, 1), Mix.of(Blocks.DARK_OAK_WOOD));
        }
    }

    private static void belly(Site site, Sculpt s) {
        // A floor from wall to wall, with room over it, and his heart above.
        double r = Math.sqrt((BASE_R - 2) * (BASE_R - 2) - (BASE_Y - BELLY) * (BASE_Y - BELLY));
        s.fillAir(Sdf.cylinder(0.5, 0.5, r, BELLY - 1, BELLY - 1), (x, y, z, seed, depth) -> (Math.hypot(x, z) > r - 3 ? Blocks.RED_CONCRETE : Math.floorMod(x + z, 2) == 0 ? Blocks.SPRUCE_PLANKS : Blocks.STRIPPED_SPRUCE_WOOD).defaultBlockState());
        s.fillAir(Sdf.cylinder(0.5, 0.5, r, BELLY - 2, BELLY - 2), Mix.of(Blocks.SNOW_BLOCK));
        s.fill(Sdf.of(new double[] {-9, 50, -4, 9, 68, 4}, (x, y, z) -> {
            double u = Math.abs(x) / 8, v = (y - 58) / 8;
            return Math.max(Math.pow(u * u + v * v - 0.6, 3) - u * u * v * v * v, Math.abs(z) - 2.5) * 4;
        }), Mix.of(Blocks.SHROOMLIGHT));
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + 0.4;
            Vec3 p = new Vec3(Math.cos(a) * (r - 2.5), BELLY, Math.sin(a) * (r - 2.5));
            if (CHUTE.at(CHUTE.nearest(p, -1)).distanceTo(p) < 9) continue;
            s.box((int) p.x, BELLY, (int) p.z, (int) p.x, BELLY + 2, (int) p.z, Blocks.STRIPPED_SPRUCE_LOG);
            s.set((int) p.x, BELLY + 3, (int) p.z, Blocks.SHROOMLIGHT);
        }
        int wx = 21, wz = 9;
        WoolStand.build(site, s, ID, wx, BELLY, wz, Direction.WEST);
        s.box(wx - 5, BELLY, wz - 4, wx + 4, BELLY + 5, wz - 4, Blocks.GLASS);
        s.box(wx - 5, BELLY, wz + 4, wx + 4, BELLY + 5, wz + 4, Blocks.GLASS);
        s.box(wx - 5, BELLY, wz - 3, wx - 5, BELLY + 5, wz + 3, Blocks.GLASS);
        s.box(wx - 5, BELLY + 5, wz - 4, wx + 4, BELLY + 5, wz + 4, Blocks.GLASS);
        s.box(wx + 5, BELLY, wz - 4, wx + 5, BELLY + 5, wz + 4, Blocks.GLASS);
        Halls.gate(site, s, "cage", wx - 5, BELLY, wz, Direction.WEST, true);

        // Who was quick gets more.
        int px = 14, pz = -16;
        s.box(px - 2, BELLY, pz - 5, px + 2, BELLY + 4, pz, Blocks.PACKED_ICE);
        s.clear(px - 1, BELLY, pz - 4, px + 1, BELLY + 2, pz);
        site.chest("prize", px, BELLY, pz - 4, Direction.SOUTH, LootRolls.Source.HIDDEN_CHEST, 2, null);
        site.door("prize", px - 1, BELLY, pz, px + 1, BELLY + 2, pz, Blocks.BLUE_ICE.defaultBlockState(), true);
        s.wallSign(px + 2, BELLY + 1, pz + 1, Direction.SOUTH, "killclaude.sign.slope_par", 4);

        VoidCourse.lift(site, s, "end_back", 0, BELLY, 22, Direction.NORTH);
        VoidCourse.pipe(site, s, -20, BELLY, 13, Direction.EAST);
        AABB room = box(-24, BELLY, -24, 24, BELLY + 8, 24);
        site.fights.add(new Site.Fight("belly", room, List.of(), List.of("cage"),
                List.of(ground(10, BELLY, 0), ground(-8, BELLY, 18), ground(8, BELLY, -10), ground(9, BELLY, 17), ground(20, BELLY, -8)), 10, 2, true, null, null));
    }

    private static final class Slope extends VoidCourse.Ride {
        Slope(LiveSite live, VoidCourse.Leg leg) {
            super(live, List.of(leg));
            if (live.facts().has("progress", "par")) live.openDoor("prize");
        }

        @Override
        void down(VoidCourse.Leg leg, List<ServerPlayer> crew, int ticks) {
            crew.forEach(p -> p.displayClientMessage(time(ticks), true));
            if (ticks > PAR || !site.facts().mark("progress", "par")) return;
            site.openDoor("prize");
            site.sound(new BlockPos(14, BELLY, -16), SoundEvents.BELL_BLOCK, 2, 1.3f);
        }
    }
}
