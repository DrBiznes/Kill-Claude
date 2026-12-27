package com.killclaude.rooms.content.sandbox;

import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.sculpt.Land;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Beach;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Stand-ins, at the right size and in the right place, for what will be built in The Sandbox. Each goes when the real one comes. */
final class Massing {
    private Massing() {}

    static void build(Sculpt s, Land land) {
        frame(s);
        castle(s);
        bridge(s);
        bucket(s);
        spade(s);
        hourglass(s);
        boat(s);
        yacht(s);
        falls(s, land);
        for (String id : new String[] {"door_south", "door_west", "door_east", "door_north"}) door(s, Sandbox.plot(id));
        works(s);
    }

    /** Four boards round the world, open where the canyon runs out. */
    private static void frame(Sculpt s) {
        int in = Sandbox.FRAME, out = in + 7;
        for (int x = -Sandbox.HALF; x <= Sandbox.HALF; x++) for (int z = -Sandbox.HALF; z <= Sandbox.HALF; z++) {
            int far = Math.max(Math.abs(x), Math.abs(z));
            if (far <= in) continue;
            for (int y = 0; y <= 110; y++) if (!s.v.isAir(x, y, z)) s.set(x, y, z, Sculpt.AIR);
            if (far > out) continue;
            boolean corner = Math.abs(x) > in - 2 && Math.abs(z) > in - 2;
            for (int y = 14; y <= 82 + (corner ? 3 : 0); y++) if (y > 56 || Sandbox.toGorge(x, z) > 24) s.set(x, y, z, Beach.BOARD);
            s.set(x, 82 + (corner ? 3 : 0), z, far == in + 1 || far == out ? Blocks.STRIPPED_ACACIA_WOOD : Blocks.ACACIA_PLANKS);
        }
        // A seat across each corner, as every sandbox has.
        for (int x = -in; x <= in; x++) for (int z = -in; z <= in; z++) {
            double cut = Math.abs(x) + Math.abs(z);
            if (cut > in * 2 - 34) s.box(x, 80, z, x, 82, z, cut < in * 2 - 32 ? Mix.of(Blocks.STRIPPED_ACACIA_WOOD) : Beach.BOARD);
        }
    }

    /** Sand as it comes out of a bucket: wider at the foot, with a crown of battlements. */
    static void turnedOut(Sculpt s, double cx, double cz, int y, int high, double foot, double head, double wall) {
        Sdf shape = Sdf.cone(cx, cz, foot, head, y, y + high - 1);
        s.fill(shape, Beach.CASTLE);
        s.fill(Sdf.cylinder(cx, cz, head + 1.3, y + high - 2, y + high - 1), Beach.CROWN);
        if (wall > 0) s.carve(Sdf.cone(cx, cz, foot - wall, head - wall, y, y + high - 3));
        for (int x = (int) (cx - head - 3); x <= cx + head + 3; x++) for (int z = (int) (cz - head - 3); z <= cz + head + 3; z++) {
            double d = Math.hypot(x + 0.5 - cx, z + 0.5 - cz);
            if (d > head + 1.3 || d < head - 0.6) continue;
            double along = Math.atan2(z + 0.5 - cz, x + 0.5 - cx) * head / 2.4;
            if (Math.floorMod((int) Math.floor(along), 2) == 0) s.box(x, y + high, z, x, y + high + 2, z, Beach.CROWN);
        }
    }

    private static void flag(Sculpt s, int x, int y, int z, int high, int long_, Block cloth) {
        s.box(x, y, z, x, y + high, z, Blocks.STRIPPED_BIRCH_LOG);
        for (int k = 1; k <= long_; k++) {
            int half = Math.max(0, (long_ - k) * high / 5 / long_);
            int wave = (int) Math.round(Math.sin(k * 0.7) * 1.2);
            s.box(x + k, y + high - high / 5 - half + wave, z, x + k, y + high - high / 5 + half + wave, z, cloth);
        }
    }

    private static void castle(Sculpt s) {
        int y = Sandbox.COURT + 1;
        // The wall round the court, which is the arena's wall.
        s.fill(Sdf.cylinder(0.5, 0.5, 31, y, y + 9).cut(Sdf.cylinder(0.5, 0.5, 27, y - 1, y + 12)), Beach.CASTLE);
        for (int x = -32; x <= 32; x++) for (int z = -32; z <= 32; z++) {
            double d = Math.hypot(x, z), along = Math.atan2(z, x) * 30 / 2.4;
            if (d <= 31 && d > 29.2 && Math.floorMod((int) Math.floor(along), 2) == 0) s.box(x, y + 10, z, x, y + 11, z, Beach.CROWN);
        }
        for (int k = 0; k < 4; k++) {
            double a = Math.PI / 4 + k * Math.PI / 2;
            turnedOut(s, 0.5 + Math.cos(a) * 32, 0.5 + Math.sin(a) * 32, y - 3, 25, 9.5, 7.5, 0);
        }
        // One tower is flat gray: somebody replaced it. The south-east one still wants its top.
        s.paint(Sdf.cylinder(0.5 - 22.6, 0.5 + 22.6, 11, y - 3, y + 26), Mix.of(Blocks.LIGHT_GRAY_CONCRETE));
        // Ways in: through the wall and into the hall, on all four sides.
        for (int k = 0; k < 2; k++) {
            for (int sign = -1; sign <= 1; sign += 2) {
                for (int d = 10; d <= 34; d++) for (int w = -3; w <= 3; w++) {
                    int high = d > 25 ? 7 : 9;
                    for (int h = 0; h <= high - Math.max(0, Math.abs(w) - 1); h++) s.set(k == 0 ? w : d * sign, y + h, k == 0 ? d * sign : w, Sculpt.AIR);
                }
            }
        }
        if (Sandbox.FALLEN) {
            // Slumped: a ring of rubble against the wall, bare sand in the middle.
            for (int x = -27; x <= 27; x++) for (int z = -27; z <= 27; z++) {
                double d = Math.hypot(x, z), n = com.killclaude.rooms.sculpt.Noise.fbm(77, x / 7.0, z / 7.0, 2);
                if (d < 27) for (int h = 0; h < (d - 19) * 0.7 * n * 1.4 && Math.min(Math.abs(x), Math.abs(z)) > 4; h++) s.set(x, y + h, z, Blocks.SAND);
            }
            return;
        }
        turnedOut(s, 0.5, 0.5, y, 26, 18, 15, 3);
        turnedOut(s, 0.5, 0.5, y + 26, 20, 12, 10, 3);
        turnedOut(s, 0.5, 0.5, y + 46, 17, 7.5, 6, 2);
        flag(s, 0, y + 63, 0, 22, 14, Blocks.WHITE_WOOL);
        // Ways in: through the wall and into the hall, on all four sides.
        for (int k = 0; k < 2; k++) {
            for (int sign = -1; sign <= 1; sign += 2) {
                for (int d = 10; d <= 34; d++) for (int w = -3; w <= 3; w++) {
                    int high = d > 25 ? 7 : 9;
                    for (int h = 0; h <= high - Math.max(0, Math.abs(w) - 1); h++) s.set(k == 0 ? w : d * sign, y + h, k == 0 ? d * sign : w, Sculpt.AIR);
                }
            }
        }
        // Ways in: through the wall and into the hall, on all four sides.
        for (int k = 0; k < 2; k++) {
            for (int sign = -1; sign <= 1; sign += 2) {
                for (int d = 10; d <= 34; d++) for (int w = -3; w <= 3; w++) {
                    int high = d > 25 ? 7 : 9;
                    for (int h = 0; h <= high - Math.max(0, Math.abs(w) - 1); h++) s.set(k == 0 ? w : d * sign, y + h, k == 0 ? d * sign : w, Sculpt.AIR);
                }
            }
        }
        // Windows in the keep.
        for (int k = 0; k < 8; k++) {
            double a = Math.PI / 8 + k * Math.PI / 4;
            s.carve(Sdf.capsule(new Vec3(0.5 + Math.cos(a) * 8, y + 35, 0.5 + Math.sin(a) * 8), new Vec3(0.5 + Math.cos(a) * 14, y + 35, 0.5 + Math.sin(a) * 14), 1.6));
        }
        // Where the monument stands.
        s.fill(Sdf.cylinder(0.5, 0.5, 6, y, y), Mix.of(Blocks.CUT_SANDSTONE));
        for (int k = -1; k <= 1; k++) s.box(k * 3, y + 1, 0, k * 3, y + 2, 0, Blocks.CHISELED_SANDSTONE);
    }

    /** Lolly sticks and rope, over the canyon to the castle's gate. */
    private static void bridge(Sculpt s) {
        for (int z = 46; z <= 100; z++) {
            double t = (z - 46) / 54.0;
            int y = (int) Math.round(Sandbox.BEACH + 5 - t * 4 - Math.sin(t * Math.PI) * 2.5);
            s.box(-3, y, z, 3, y, z, z % 4 == 0 ? Blocks.BIRCH_PLANKS : Blocks.STRIPPED_BIRCH_WOOD);
            s.clear(-3, y + 1, z, 3, y + 4, z);
            for (int side = -4; side <= 4; side += 8) {
                if (z % 9 == 1) s.box(side, y - 1, z, side, y + 3, z, Blocks.STRIPPED_ACACIA_LOG);
                else s.set(side, y + 2, z, Blocks.ACACIA_FENCE);
            }
        }
        for (int x : new int[] {-4, 4}) for (int z : new int[] {64, 84}) s.box(x, Sandbox.CANYON, z, x, Sandbox.BEACH + 2, z, Blocks.STRIPPED_ACACIA_LOG);
    }

    /** A cone or a pipe along any axis: how far along, how far out. */
    private static Sdf along(Vec3 from, Vec3 dir, double length, double r0, double r1) {
        double r = Math.max(r0, r1) + 1;
        Vec3 to = from.add(dir.scale(length));
        return Sdf.of(new double[] {Math.min(from.x, to.x) - r, Math.min(from.y, to.y) - r, Math.min(from.z, to.z) - r, Math.max(from.x, to.x) + r, Math.max(from.y, to.y) + r, Math.max(from.z, to.z) + r}, (x, y, z) -> {
            Vec3 p = new Vec3(x, y, z).subtract(from);
            double t = p.dot(dir), out = p.subtract(dir.scale(t)).length();
            return Math.max(out - (r0 + (r1 - r0) * t / length), Math.max(-t, t - length));
        });
    }

    /** The bucket, on its side at the rim, pouring into the canyon. */
    private static void bucket(Sculpt s) {
        Vec3 dir = new Vec3(0.1, -0.12, 1).normalize(), from = new Vec3(53, Sandbox.BEACH + 16, 14);
        s.fill(along(from, dir, 27, 9, 13), Mix.of(Blocks.LIGHT_BLUE_CONCRETE));
        s.fill(along(from.add(dir.scale(24)), dir, 3, 14, 14.4), Mix.of(Blocks.WHITE_CONCRETE));
        s.carve(along(from.add(dir.scale(1.6)), dir, 28, 7.4, 11.6));
        Vec3 mouth = from.add(dir.scale(27));
        // Sand lying in it, running out over the lip and down.
        s.fillAir(along(from.add(dir.scale(1.6)), dir, 27, 7.4, 11.6).and(Sdf.box(30, 50, 10, 80, Sandbox.BEACH + 8, 46)), Beach.SAND);
        for (int x = 47; x <= 63; x++) {
            int z = (int) mouth.z + 1;
            for (int k = 0; k < 4 - (x - 55) * (x - 55) / 18; k++) {
                int floor = Sandbox.CANYON + 1, top = Sandbox.BEACH + 7 - k * 2 - Math.abs(x - 55) / 3;
                for (int y = top; y > floor && (s.v.isAir(x, y, z + k) || k < 2); y--) s.set(x, y, z + k, Blocks.SAND);
            }
        }
        s.fill(Sdf.cone(55, mouth.z + 6, 15, 3, Sandbox.CANYON, Sandbox.CANYON + 9), Beach.SAND);
        // The handle, fallen to one side.
        Vec3[] arc = new Vec3[13];
        for (int i = 0; i <= 12; i++) {
            double a = Math.PI * i / 12;
            arc[i] = from.add(dir.scale(24)).add(-Math.cos(a) * 14.5, Math.sin(a) * 9 + 1, -Math.sin(a) * 13);
        }
        s.fill(Sdf.tube(0.9, arc), Mix.of(Blocks.WHITE_CONCRETE));
        // The shop's door, in its west side.
        s.box(36, Sandbox.BEACH + 5, 24, 46, Sandbox.BEACH + 5, 28, Blocks.ACACIA_PLANKS);
        s.clear(38, Sandbox.BEACH + 9, 23, 47, Sandbox.BEACH + 13, 27);
    }

    private static void spade(Sculpt s) {
        Vec3 foot = new Vec3(-52, Sandbox.BEACH - 4, 98), up = new Vec3(-0.22, 1, 0.16).normalize(), neck = foot.add(up.scale(24)), top = foot.add(up.scale(52));
        Vec3 wide = new Vec3(1, 0.22, 0).normalize();
        Vec3 thick = up.cross(wide).normalize();
        s.fill(Sdf.of(new double[] {-80, 50, 80, -30, 96, 116}, (x, y, z) -> {
            Vec3 p = new Vec3(x, y, z).subtract(foot);
            double t = p.dot(up), w = Math.abs(p.dot(wide)), d = Math.abs(p.dot(thick) - Math.pow(w / 9, 2) * 2);
            double half = t > 19 ? 9.5 - (t - 19) * 1.4 : 9.5;
            return Math.max(Math.max(w - half, d - 1.1), Math.max(-t, t - 24));
        }), Mix.of(Blocks.YELLOW_CONCRETE));
        s.fill(Sdf.capsule(neck.subtract(up.scale(5)), top, 1.7), Mix.of(Blocks.STRIPPED_BIRCH_WOOD));
        Vec3 a = top.add(wide.scale(-5)), b = top.add(wide.scale(5)), lift = up.scale(8);
        s.fill(Sdf.tube(1.4, top, a, a.add(lift), b.add(lift), b, top), Mix.of(Blocks.YELLOW_CONCRETE));
    }

    /** The tall spot. */
    private static void hourglass(Sculpt s) {
        Plot p = Sandbox.plot("tall_spot");
        double cx = p.x() + 0.5, cz = p.z() + 0.5;
        int y = p.y() + 1, high = 58;
        for (int end = 0; end < 2; end++) {
            int at = end == 0 ? y : y + high - 4;
            s.fill(Sdf.cylinder(cx, cz, 17.5, at, at + 3), Mix.of(Blocks.STRIPPED_ACACIA_WOOD));
            s.fill(Sdf.cylinder(cx, cz, 18.6, at + 1, at + 2), Mix.of(Blocks.ACACIA_PLANKS));
        }
        for (int k = 0; k < 4; k++) {
            double a = Math.PI / 4 + k * Math.PI / 2;
            s.fill(Sdf.cylinder(cx + Math.cos(a) * 15.5, cz + Math.sin(a) * 15.5, 1.4, y + 4, y + high - 5), Mix.of(Blocks.ACACIA_LOG));
        }
        double mid = y + high / 2.0;
        java.util.function.DoubleUnaryOperator glass = h -> 2.4 + 11 * Math.pow(Math.sin(Math.min(1, Math.abs(h - mid) / (high / 2.0 - 4)) * Math.PI * 0.62), 0.8);
        Sdf bulb = Sdf.lathe(cx, cz, 14, y + 4, y + high - 5, glass);
        s.fill(bulb.shell(1.1), Mix.of(Blocks.GLASS));
        Sdf inside = Sdf.lathe(cx, cz, 14, y + 4, y + high - 5, h -> glass.applyAsDouble(h) - 1.1);
        s.fillAir(inside.and(Sdf.box(cx - 15, mid, cz - 15, cx + 15, mid + 13, cz + 15)), Beach.SAND);
        s.fillAir(inside.and(Sdf.cone(cx, cz, 15, 1, y + 4, y + 17)), Beach.SAND);
        s.fill(Sdf.cylinder(cx, cz, 0.8, y + 17, (int) mid), Beach.SAND);
    }

    /** The wide spot: a toy boat as big as a ship, on a cradle it can rock in. */
    private static void boat(Sculpt s) {
        Plot p = Sandbox.plot("wide_spot");
        double cx = p.x() + 0.5, cz = p.z() + 0.5, tilt = Math.toRadians(7);
        int y = p.y() + 1;
        Sdf hull = Sdf.of(new double[] {cx - 30, y, cz - 13, cx + 30, y + 24, cz + 13}, (x, h, z) -> {
            double u = (x - cx) * Math.cos(tilt) + (h - y - 8) * Math.sin(tilt), v = (h - y - 8) * Math.cos(tilt) - (x - cx) * Math.sin(tilt) + 6;
            double n = Math.abs(u) / 27, sheer = 12 + n * n * 3;
            double wide = 10.5 * (1 - Math.pow(Math.min(1, n), u > 0 ? 2.2 : 5)) * Math.pow(Math.max(0, Math.min(1, v / 11)), 0.45);
            return Math.max(Math.max(Math.abs(z - cz) - wide, v - sheer), Math.max(n * 27 - 27, -v));
        });
        s.fill(hull, (x, h, z, seed, depth) -> {
            double v = (h + 0.5 - y - 8) * Math.cos(tilt) - (x + 0.5 - cx) * Math.sin(tilt) + 6;
            return (v < 5 ? Blocks.RED_CONCRETE : v < 6.2 ? Blocks.STRIPPED_BIRCH_WOOD : Blocks.WHITE_CONCRETE).defaultBlockState();
        });
        // Its deck, a cabin, a funnel and a mast with a sail.
        s.carve(Sdf.of(new double[] {cx - 26, y + 8, cz - 11, cx + 26, y + 26, cz + 11}, (x, h, z) -> {
            double v = (h - y - 8) * Math.cos(tilt) - (x - cx) * Math.sin(tilt) + 6;
            return Math.max(hull.at(x, h - 0.0, z) + 1.4, 10.5 - v);
        }));
        int deck = y + 11;
        s.box((int) cx - 18, deck - 2, (int) cz - 5, (int) cx - 7, deck + 6, (int) cz + 5, Blocks.STRIPPED_BIRCH_WOOD);
        s.box((int) cx - 19, deck + 7, (int) cz - 6, (int) cx - 6, deck + 7, (int) cz + 6, Blocks.RED_CONCRETE);
        s.fill(Sdf.cylinder(cx - 12, cz, 2.6, deck + 8, deck + 14), Mix.of(Blocks.YELLOW_CONCRETE));
        s.fill(Sdf.cylinder(cx - 12, cz, 2.6, deck + 15, deck + 16), Mix.of(Blocks.RED_CONCRETE));
        int mast = (int) cx + 5;
        s.box(mast, deck, (int) cz, mast, deck + 34, (int) cz, Blocks.STRIPPED_ACACIA_LOG);
        for (int h = 4; h <= 32; h++) for (int k = 1; k <= (32 - h) * 0.62 + 1; k++) s.set(mast + k, deck + h, (int) cz + (int) Math.round(Math.sin(k / 18.0 * Math.PI) * 2.4), h / 6 % 2 == 0 ? Blocks.WHITE_WOOL : Blocks.RED_WOOL);
        for (int side = -1; side <= 1; side += 2) for (int end = -1; end <= 1; end += 2) {
            s.fill(Sdf.capsule(new Vec3(cx + end * 13, y, cz + side * 13), new Vec3(cx + end * 13, y + 7, cz + side * 7), 1.2), Mix.of(Blocks.ACACIA_LOG));
        }
    }

    /** The sand yacht, lying at its first landing, and the three jetties. */
    private static void yacht(Sculpt s) {
        int y = Sandbox.BEACH + 5;
        s.box(-4, y, -89, 4, y, -85, Blocks.ACACIA_PLANKS);
        s.box(0, y + 1, -87, 0, y + 9, -87, Blocks.STRIPPED_BIRCH_LOG);
        for (int h = 2; h <= 9; h++) for (int k = 1; k <= 5 - h / 2; k++) s.set(k, y + h, -87, Blocks.WHITE_WOOL);
        s.box(-9, y, -82, 9, y, -78, Blocks.STRIPPED_BIRCH_WOOD);
    }

    /** Sand running off the rim, here and there. */
    private static void falls(Sculpt s, Land land) {
        int[][] at = {{-104, 48, 4}, {-30, 47, 3}, {26, 92, 4}, {118, 6, 4}, {-134, -10, 5}, {-60, 82, 3}};
        for (int[] f : at) for (int x = f[0] - 14; x <= f[0] + 14; x++) for (int z = f[1] - 14; z <= f[1] + 14; z++) {
            double gx = land.top(x + 3, z) - land.top(x - 3, z), gz = land.top(x, z + 3) - land.top(x, z - 3), g = Math.hypot(gx, gz);
            if (g < 14 || land.kept(x, z) > 0) continue;
            double side = Math.abs((x - f[0]) * gz - (z - f[1]) * gx) / g;
            if (side > f[2]) continue;
            int hi = Math.max(Math.max(land.top(x + 1, z), land.top(x - 1, z)), Math.max(land.top(x, z + 1), land.top(x, z - 1)));
            for (int h = Sandbox.CANYON; h <= hi; h++) s.set(x, h, z, Blocks.SAND);
        }
    }

    /** The front every hidden branch shares: a gate turned out of a small bucket, with a flag. */
    private static void door(Sculpt s, Plot p) {
        int y = p.y() + 1;
        turnedOut(s, p.x() + 0.5, p.z() + 0.5, y, 13, 7.5, 6, 0);
        flag(s, p.x(), y + 13, p.z(), 9, 6, Blocks.WHITE_WOOL);
        int dx = p.faces().getStepX(), dz = p.faces().getStepZ();
        for (int d = 1; d <= 9; d++) for (int w = -2; w <= 2; w++) for (int h = 0; h <= 5 - Math.abs(w) / 2; h++) s.set(p.x() + dx * d + dz * w, y + h, p.z() + dz * d + dx * w, d == 1 ? Blocks.BLACK_CONCRETE.defaultBlockState() : Sculpt.AIR);
    }

    /** What Claude is still busy with. */
    private static void works(Sculpt s) {
        // A second castle, "even bigger", pegged out with string.
        for (int k = 0; k <= 30; k++) for (int[] at : new int[][] {{60 + k, 120}, {60 + k, 138}, {60, 120 + k * 18 / 30}, {90, 120 + k * 18 / 30}}) {
            int y = s.top(at[0], at[1], 40, 78);
            if (s.v.isAir(at[0], y + 1, at[1])) s.set(at[0], y + 1, at[1], k % 10 == 0 ? Blocks.STRIPPED_BIRCH_LOG : Blocks.WHITE_CARPET);
        }
        turnedOut(s, 68, 129, s.top(68, 129, 40, 78), 7, 5, 4, 0);
        // Scaffolding on the tower he is topping up.
        int y = Sandbox.COURT + 1;
        s.box(30, y, 18, 32, y + 26, 20, Blocks.SCAFFOLDING);
    }
}
