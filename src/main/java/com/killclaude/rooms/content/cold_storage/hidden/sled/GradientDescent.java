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
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Gradient Descent (docs/layers/cold_storage/README.md §4d): everything is coloured by how high it is, red at the top and violet at the
 * bottom. The first ride ends in a dip that isn't the lowest one, with a fight in it, and the second in ten pins.
 */
public final class GradientDescent {
    private GradientDescent() {}

    public static final String ID = "gradient_descent";
    public static final BlockPos ORIGIN = new BlockPos(-1024, 32, -2176);

    /** Where feet are at the start, in the dip, on its rim, and at the end. */
    static final int PEAK = 191, DIP = 97, RIM = 102, LOWEST = 8;
    private static final Vec3 START = new Vec3(-136, PEAK, -84), LOCAL = new Vec3(-118, DIP, -14), GLOBAL = new Vec3(30, LOWEST, -92);
    /** So many pins open the chest at the end. */
    public static final int STRIKE = 7;

    private static final Block[] HEAT = {Blocks.PURPLE_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.LIME_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.RED_CONCRETE};

    static final Chute FIRST = new Chute(List.of(
            new Point(-138, 190.6, -90, 5.5), new Point(-124, 190.4, -91, 5.5), new Point(-106, 184.5, -90, 6), new Point(-86, 177, -85, 6),
            new Point(-68, 171, -80, 5.5, Kind.BOOST), new Point(-57, 169.6, -78, 5.5), new Point(-47, 171.4, -76, 5.5, Kind.GAP), new Point(-34, 166.5, -74, 7),
            new Point(-10, 157, -72, 7), new Point(14, 150, -72, 6, Kind.OPEN), new Point(38, 145, -66, 6), new Point(56, 140, -48, 6, Kind.OPEN_LEFT), new Point(62, 135.5, -26, 6),
            new Point(54, 131, -5, 6), new Point(36, 127, 9, 6, Kind.OPEN_LEFT), new Point(14, 122.5, 13, 5.5, Kind.BOOST), new Point(3, 121.4, 13, 5.5), new Point(-7, 123.2, 12, 5.5, Kind.GAP),
            new Point(-20, 118.5, 9, 7), new Point(-44, 110, 1, 7), new Point(-64, 105.5, -9, 6, Kind.OPEN), new Point(-84, 101, -15, 5.5), new Point(-100, 97.6, -16, 5.5), new Point(-116, 96.5, -15, 5.5), new Point(-128, 96.4, -14, 5.5)));

    static final Chute SECOND = new Chute(List.of(
            new Point(-126, 101.4, 12, 5.5), new Point(-120, 101.2, 24, 5.5), new Point(-110, 96.5, 40, 6), new Point(-94, 91, 52, 6), new Point(-74, 86, 57, 6, Kind.OPEN_RIGHT), new Point(-52, 81, 56, 5.5),
            // Once round and under itself.
            helix(-90, 77), helix(-45, 73.6), helix(0, 70.2), helix(45, 66.8), helix(90, 63.4), helix(135, 60), helix(180, 56.6), helix(225, 53.2), helix(270, 50),
            new Point(-10, 46, 58, 6.5), new Point(12, 41.5, 60, 9), new Point(36, 36.5, 56, 9), new Point(58, 32, 44, 9), new Point(76, 27.5, 27, 7),
            new Point(89, 24, 9, 5.5, Kind.BOOST), new Point(95, 23, -1, 5.5), new Point(101, 24.6, -10, 5.5, Kind.GAP), new Point(109, 20.5, -21, 7), new Point(117, 14.5, -42, 6.5, Kind.OPEN),
            new Point(115, 11, -64, 6), new Point(101, 9, -82, 6), new Point(80, 7.7, -91, 6), new Point(58, 7.3, -92, 6), new Point(44, 7.3, -92, 6)));

    private static Point helix(double degrees, double y) {
        double a = Math.toRadians(degrees);
        return new Point(-34 + 19 * Math.cos(a), y, 76 + 19 * Math.sin(a), 5.5);
    }

    private static Block heat(double y) {
        return HEAT[Mth.clamp((int) ((y - 6) / 23), 0, HEAT.length - 1)];
    }

    private static double along(Chute chute, double x, double y, double z) {
        return chute.nearest(new Vec3(x, y, z), -1);
    }

    private static List<VoidCourse.Leg> legs() {
        List<double[]> one = new ArrayList<>(), two = new ArrayList<>();
        one.addAll(VoidCourse.coins(along(FIRST, -104, 184, -90), 0, 5));
        one.addAll(VoidCourse.coins(along(FIRST, -10, 157, -72), 3, 6));
        one.addAll(VoidCourse.coins(along(FIRST, 54, 142, -51), -3.5, 7));
        one.addAll(VoidCourse.coins(along(FIRST, 36, 127, 9), -3.5, 5));
        one.addAll(VoidCourse.coins(along(FIRST, -44, 110, 1), 0, 8));
        two.addAll(VoidCourse.coins(along(SECOND, -78, 87, 56), 3.5, 6));
        for (int i = 0; i < 12; i++) two.add(new double[] {along(SECOND, -30, 76, 57) + i * 9, i % 2 == 0 ? 2 : -2});
        two.addAll(VoidCourse.coins(along(SECOND, 12, 41.5, 60), -6, 6));
        two.addAll(VoidCourse.coins(along(SECOND, 36, 36.5, 56), 6, 6));
        two.addAll(VoidCourse.coins(along(SECOND, 115, 16, -36), 0, 8));
        // Snowmen in a crowd, on the widest of it.
        List<Vec3> crowd = new ArrayList<>();
        double field = along(SECOND, 10, 42, 60);
        for (int i = 0; i < 6; i++) for (int h = 0; h < 2; h++) crowd.add(new Vec3(field + i * 9, (i % 3 - 1) * 4 + (i > 2 ? 2 : 0), h));
        return List.of(new VoidCourse.Leg("first", FIRST, null, List.of(), one, List.of(along(FIRST, -26, 163, -73), along(FIRST, 52, 131, -3)), null),
                new VoidCourse.Leg("second", SECOND, "local_minimum", crowd, two, List.of(along(SECOND, -110, 96.5, 40)), new VoidCourse.Pins(new BlockPos(36, LOWEST, -92), Direction.WEST)));
    }

    public static Site build() {
        Site site = new Site(ID, ORIGIN, 0x6EAD1E47L);
        site.biome = Biomes.SNOWY_PLAINS;
        site.mapInside = true;
        Sculpt s = site.sculpt;
        s.look = new Look() {};
        contours(s);

        VoidCourse.island(s, START.x, PEAK, START.z, 19, 26, r -> HEAT[Mth.clamp(7 - (int) (r / 5), 4, 7)], GradientDescent::heat);
        dip(site, s);
        VoidCourse.island(s, GLOBAL.x, LOWEST, GLOBAL.z, 30, 20, r -> HEAT[Mth.clamp((int) (r / 6), 0, 4)], y -> Blocks.PURPLE_CONCRETE);
        VoidCourse.lay(s, FIRST, at -> heat(FIRST.at(at).y), GradientDescent::heat);
        VoidCourse.lay(s, SECOND, at -> heat(SECOND.at(at).y), GradientDescent::heat);

        VoidCourse.lift(site, s, "start_back", -140, PEAK, -74, Direction.EAST);
        site.arrival("in", -133.5, PEAK, -75.5, 180);
        s.text(-131, PEAK, -78, "killclaude.text.sled", 4, "key.left", "key.right", "key.forward", "key.back", "key.jump", "key.sneak");
        site.supply("top", -124, PEAK, -78, Direction.WEST);

        end(site, s);
        VoidCourse.bottom(site);
        site.link(-132, PEAK, -82, -122, DIP, -8);
        site.link(-128, RIM, 6, 38, LOWEST, -82);
        List<VoidCourse.Leg> legs = legs();
        site.lying = VoidCourse.COIN * legs.stream().mapToInt(l -> l.coins().size()).sum();
        site.onSetup.add(live -> live.play(new Descent(live, legs)));
        site.hints(ID)
                .step("dip", live -> !live.isCleared("local_minimum"))
                .step("bottom", live -> !live.facts().has("progress", "down"))
                .step("wool", live -> true);
        site.camera("top", -146, PEAK + 7, -78, -100, PEAK - 8, -88)
                .camera("all", 20, 210, 170, -20, 90, -10)
                .camera("side", -190, 130, 90, -20, 90, -20)
                .camera("dip", -140, DIP + 16, 8, -112, DIP, -18)
                .camera("helix", 10, 75, 110, -34, 62, 76)
                .camera("under", 90, 20, 60, 0, 90, -30)
                .camera("end", 8, LOWEST + 9, -74, 40, LOWEST, -94);
        for (int i = 0; i < 4; i++) for (Chute chute : new Chute[] {FIRST, SECOND}) {
            double a = 30 + i * chute.length() / 4.3;
            Vec3 eye = chute.at(a).add(0, 4, 0), look = chute.at(a + 24);
            site.camera((chute == FIRST ? "one_" : "two_") + i, eye.x, eye.y, eye.z, look.x, look.y, look.z);
        }
        return site;
    }

    /** Thin lines that hang in the air round the lowest place, one for each height, as on a map of a valley. */
    private static void contours(Sculpt s) {
        for (int line = 0; line < 7; line++) {
            double y = 20 + line * 26, big = 52 + line * 15;
            for (double a = 0; a < Math.PI * 2; a += 0.6 / big) {
                double r = big * (1 + 0.13 * Math.sin(3 * a + line * 0.5) + 0.07 * Math.sin(5 * a - line));
                // Broken where something else has to pass.
                Vec3 p = new Vec3(-10 + Math.cos(a) * r * 1.15, y, -12 + Math.sin(a) * r);
                if (near(FIRST, p) || near(SECOND, p) || p.distanceTo(LOCAL) < 44 || p.distanceTo(START) < 34 || p.distanceTo(GLOBAL) < 46) continue;
                s.set(Mth.floor(p.x), (int) y, Mth.floor(p.z), heat(y));
            }
        }
    }

    private static boolean near(Chute chute, Vec3 p) {
        Vec3 on = chute.at(chute.nearest(p, -1));
        return on.distanceTo(p) < 16 || Math.hypot(on.x - p.x, on.z - p.z) < 12 && Math.abs(on.y - p.y) < 24;
    }

    /** A bowl: the bottom, rings of steps up to a rim, and a gap in it for the slide that comes in. */
    private static void dip(Site site, Sculpt s) {
        int cx = (int) LOCAL.x, cz = (int) LOCAL.z;
        VoidCourse.island(s, cx, DIP, cz, 32, 24, r -> HEAT[r < 8 ? 3 : 4], GradientDescent::heat);
        for (int ring = 0; ring < RIM - DIP; ring++) {
            int h = DIP + ring;
            s.fill(Sdf.cylinder(cx, cz, 32.3, h, h).cut(Sdf.cylinder(cx, cz, 20 + ring * 1.6, h, h)), Mix.of(HEAT[4 + ring / 2]));
        }
        // Whoever comes in fast rides up the side, and not over it.
        s.fill(Sdf.cylinder(cx, cz, 32.3, RIM, RIM + 2).cut(Sdf.cylinder(cx, cz, 30.3, RIM, RIM + 2)), Mix.of(Blocks.RED_CONCRETE));
        Vec3 at = FIRST.at(FIRST.length() - 6);
        site.fights.add(new Site.Fight("local_minimum", box(cx - 20, DIP, cz - 20, cx + 20, DIP + 6, cz + 20), List.of(), List.of(),
                List.of(ground(cx - 12, DIP, cz + 10), ground(cx + 2, DIP, cz + 15), ground(cx + 13, DIP, cz + 8), ground(cx - 14, DIP, cz - 8), ground(cx + 4, DIP, cz - 15)), 10, 2, true, null, null));
        site.supply("dip", cx + 2, DIP, cz - 16, Direction.SOUTH);
        site.arrival("dip", at.x, DIP, at.z + 8, 0);
    }

    private static void end(Site site, Sculpt s) {
        int wx = 24, wz = -76;
        WoolStand.build(site, s, ID, wx, LOWEST, wz, Direction.EAST);
        s.box(wx - 4, LOWEST, wz - 4, wx + 5, LOWEST + 5, wz - 4, Blocks.GLASS);
        s.box(wx - 4, LOWEST, wz + 4, wx + 5, LOWEST + 5, wz + 4, Blocks.GLASS);
        s.box(wx - 4, LOWEST, wz - 3, wx - 4, LOWEST + 5, wz + 3, Blocks.GLASS);
        s.box(wx + 5, LOWEST, wz - 3, wx + 5, LOWEST + 5, wz + 3, Blocks.GLASS);
        s.box(wx - 4, LOWEST + 5, wz - 4, wx + 5, LOWEST + 5, wz + 4, Blocks.GLASS);
        Halls.gate(site, s, "cage", wx + 5, LOWEST, wz, Direction.EAST, true);

        int px = 24, pz = -110;
        s.box(px - 2, LOWEST, pz - 4, px + 2, LOWEST + 4, pz + 1, Blocks.PURPUR_BLOCK);
        s.clear(px - 1, LOWEST, pz - 3, px + 1, LOWEST + 2, pz + 1);
        site.chest("prize", px, LOWEST, pz - 3, Direction.SOUTH, LootRolls.Source.HIDDEN_CHEST, 2, null);
        site.door("prize", px - 1, LOWEST, pz + 1, px + 1, LOWEST + 2, pz + 1, Blocks.PURPLE_STAINED_GLASS.defaultBlockState(), true);
        s.wallSign(px + 2, LOWEST + 1, pz + 2, Direction.SOUTH, "killclaude.sign.descent_pins", 4);

        VoidCourse.lift(site, s, "end_back", 42, LOWEST, -76, Direction.NORTH);
        VoidCourse.pipe(site, s, 42, LOWEST, -110, Direction.SOUTH);
        for (int[] lamp : new int[][] {{8, -84}, {8, -100}, {32, -66}, {34, -117}}) {
            s.box(lamp[0], LOWEST, lamp[1], lamp[0], LOWEST + 3, lamp[1], Blocks.PURPUR_PILLAR);
            s.set(lamp[0], LOWEST + 4, lamp[1], VoidCourse.LIGHT);
        }
    }

    private static final class Descent extends VoidCourse.Ride {
        Descent(LiveSite live, List<VoidCourse.Leg> legs) {
            super(live, legs);
            if (live.facts().has("progress", "down")) live.openDoor("cage");
            if (live.facts().has("progress", "strike")) live.openDoor("prize");
        }

        @Override
        void down(VoidCourse.Leg leg, List<ServerPlayer> crew, int ticks) {
            crew.forEach(p -> p.displayClientMessage(time(ticks), true));
            if (!leg.id().equals("second") || !site.facts().mark("progress", "down")) return;
            site.openDoor("cage");
            site.sound(new BlockPos(29, LOWEST, -76), SoundEvents.BELL_BLOCK, 2, 1);
        }

        @Override
        void bowled(int count) {
            site.playersHere().forEach(p -> p.displayClientMessage(Component.translatable("killclaude.descent.pins", count), true));
            if (count < STRIKE || !site.facts().mark("progress", "strike")) return;
            site.openDoor("prize");
            site.sound(new BlockPos(24, LOWEST, -109), SoundEvents.PLAYER_LEVELUP, 2, 1);
        }
    }
}
