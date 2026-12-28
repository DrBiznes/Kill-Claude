package com.killclaude.rooms.content.cache;

import com.killclaude.physics.KinematicMover;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.CachePalette;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The deep under the grotto (docs/layers/cache/README.md §5a), which only the elevator goes to: past a reef, past wrecks and what
 * sank them, down to a city that is still lit. As dry as the rest of The Cache. Its haze is client/SeaLight's.
 */
final class CacheDeep {
    private CacheDeep() {}

    /** The city's ground, the top of the dome, and how far the walls are from the elevator. */
    static final int FLOOR = -30, ROOF = 14, WIDE = 31;
    private static final int X = CacheBell.X, Z = CacheBell.Z, WAIST = -4, PLAZA = 17;
    /** Nothing that stands still comes nearer to the elevator's middle than this. */
    private static final double FREE = 8.2;

    // ---- The squid ---------------------------------------------------------------------------------

    /** It hangs at the south wall and looks at whoever rides past. */
    private static final Vec3 EYE = new Vec3(X + 0.5, -5.5, Z + 13.5);
    private static final String EYE_ID = "squid_eye", ARM_ID = "squid_arm_";
    private static final double EYEBALL = 2.9;

    private static final Mix SKIN = (x, y, z, seed, depth) -> {
        double spots = Noise.at(951, x / 2.6, y / 2.6, z / 2.6);
        return (spots > 0.66 ? Blocks.NETHER_WART_BLOCK : spots < 0.24 ? Blocks.PINK_TERRACOTTA : Blocks.RED_TERRACOTTA).defaultBlockState();
    };
    /** An arm shows its pale side to the elevator, with a sucker every other block. */
    private static final Mix ARM = (x, y, z, seed, depth) -> SKIN.at(x, y, z, seed, depth);

    static void build(Site site, Sculpt s) {
        chamber(s);
        reef(s);
        wrecks(s);
        city(site, s);
        squid(site, s);
        site.mapInsides.add(new AABB(X - WIDE, FLOOR - 1, Z - WIDE, X + WIDE, ROOF + 2, Z + WIDE));
        site.camera("deep_reef", X - 7, 9, Z - 7, X + 20, 0, Z - 16).camera("deep_ships", X + 6, -2, Z - 6, X - 20, -10, Z + 3)
                .camera("squid", X + 0.5, -3, Z - 6, X + 0.5, -5, Z + 14).camera("deep_city", X + 13, FLOOR + 13, Z - 10, X - 14, FLOOR + 2, Z + 1)
                .camera("deep_temple", X - 2, FLOOR + 3, Z - 9, X - 22, FLOOR + 5, Z).camera("deep_up", X + 9, FLOOR + 2, Z - 9, X - 1, -5, Z + 10);
    }

    // ---- The hole itself ---------------------------------------------------------------------------

    private static double wall(double y) {
        return y < WAIST ? WIDE - 1.5 * (WAIST - y) / (WAIST - FLOOR) : WIDE * Math.sqrt(Math.max(0, 1 - Mth.square((y - WAIST) / (ROOF + 1 - WAIST))));
    }

    private static double off(int x, int z) {
        return Math.hypot(x - X, z - Z);
    }

    private static void chamber(Sculpt s) {
        for (int x = X - WIDE - 6; x <= X + WIDE + 6; x++) for (int z = Z - WIDE - 6; z <= Z + WIDE + 6; z++) {
            double r = off(x, z);
            if (r > WIDE + 5) continue;
            for (int y = FLOOR - 5; y <= ROOF + 3; y++) {
                double rough = (Noise.fbm(961, x / 9.0, y / 7.0 + z / 9.0, 2) - 0.5) * 5;
                boolean in = y > FLOOR && r < wall(y) - CachePalette.jut(x, y, z) + rough && r < WIDE + 1;
                if (in) s.set(x, y, z, Sculpt.AIR);
                else if (y <= 12 || !s.v.isFull(x, y, z)) s.set(x, y, z, CachePalette.ROCK);
            }
            if (r > WIDE - 1) continue;
            // Sand drifts up against the walls.
            int drift = r < PLAZA + 2 ? 0 : (int) Math.round(Noise.fbm(962, x / 8.0, z / 8.0, 2) * 3 * Noise.step(PLAZA + 2, WIDE - 4, r));
            for (int y = FLOOR; y <= FLOOR + drift; y++) s.set(x, y, z, Blocks.SMOOTH_SANDSTONE);
        }
    }

    // ---- First the reef ----------------------------------------------------------------------------

    /** Shelves round the upper wall, everywhere but behind the squid. */
    private static void reef(Sculpt s) {
        for (int x = X - WIDE; x <= X + WIDE; x++) for (int z = Z - WIDE; z <= Z + WIDE; z++) {
            double r = off(x, z), a = Math.atan2(z - Z, x - X);
            if (r < 15 || r > WIDE + 1 || south(a) < 0.62) continue;
            double in = 18.5 + (Noise.fbm(963, Math.cos(a) * 3 + 9, Math.sin(a) * 3 + 9, 2) - 0.5) * 9;
            int top = 2 + (int) Math.round(Math.sin(a * 3 + 1) * 2.4);
            if (r < in) continue;
            int thick = 1 + (int) ((r - in) * 0.9);
            for (int y = top - Math.min(thick, 8); y <= top; y++) if (s.v.isAir(x, y, z)) s.set(x, y, z, CachePalette.ROCK);
        }
        Block[] lamps = {Blocks.PEARLESCENT_FROGLIGHT, Blocks.VERDANT_FROGLIGHT, Blocks.SHROOMLIGHT, Blocks.SEA_LANTERN};
        for (int i = 0; i < 44; i++) {
            double a = i * Math.PI * 2 / 44, r = 19 + s.roll(i, 1, 0, 81) * 7;
            if (south(a) < 0.72) continue;
            int x = X + (int) Math.round(Math.cos(a) * r), z = Z + (int) Math.round(Math.sin(a) * r), top = s.top(x, z, 7, -6);
            if (!s.v.isAir(x, top + 1, z) || !s.v.isAir(x, top + 5, z)) continue;
            if (i % 3 == 2) {
                s.set(x, top + 1, z, lamps[i / 3 % lamps.length]);
                s.set(x, top, z, lamps[i / 3 % lamps.length]);
            } else CachePalette.coralCluster(s, x, top + 1, z, i * 7 / 3);
            // Weed hangs from the shelf's edge.
            int wx = X + (int) Math.round(Math.cos(a + 0.05) * (r - 2)), wz = Z + (int) Math.round(Math.sin(a + 0.05) * (r - 2));
            int under = -9;
            while (under < 6 && s.v.isAir(wx, under, wz)) under++;
            if (under < 6 && under > -8) for (int d = 1, len = 3 + (int) (s.roll(i, 2, 0, 82) * 7); d <= len; d++) s.set(wx, under - d, wz, d > len - 2 ? Blocks.GREEN_STAINED_GLASS_PANE : Blocks.PRISMARINE_WALL);
        }
    }

    /** 0 where the squid hangs, up to pi on the other side. */
    private static double south(double angle) {
        return Math.abs(Mth.wrapDegrees(Math.toDegrees(angle) - 90)) * Math.PI / 180;
    }

    // ---- Then the wrecks ---------------------------------------------------------------------------

    private static void wrecks(Sculpt s) {
        // One on a crag with its bow out over the city, one that has slid down on its stern, and one that lies on its side below.
        crag(s, X - 24, -15, Z + 8, 9);
        hull(s, new Vec3(X - 19, -8, Z + 7), 200, 8, 25, 5.2, 7);
        crag(s, X + 23, -14, Z - 9, 8);
        hull(s, new Vec3(X + 20, -8, Z - 7), 28, 34, 22, 4.6, 6);
        hull(s, new Vec3(X - 9, -9, Z - 24), 95, -20, 19, 4, 5.5);
        crag(s, X - 10, -14, Z - 27, 7);
    }

    private static void crag(Sculpt s, int x, int y, int z, double r) {
        s.fillAir(Sdf.of(new double[] {x - r, y - 8, z - r, x + r, y + 1, z + r},
                (px, py, pz) -> Math.max(Math.hypot(px - x, pz - z) - r * (0.45 + 0.07 * (py - y + 8)), py - y - 1)).rough(83, 4, 1.4), CachePalette.ROCK);
    }

    /**
     * An old wooden ship, holed and open: {@code at} is the middle of its deck, the bow points along {@code yaw} (0 is east, 90 south) and
     * up by {@code pitch}, in degrees.
     */
    private static void hull(Sculpt s, Vec3 at, double yaw, double pitch, double length, double beam, double deep) {
        double a = Math.toRadians(yaw), p = Math.toRadians(pitch);
        Vec3 along = new Vec3(Math.cos(a) * Math.cos(p), Math.sin(p), Math.sin(a) * Math.cos(p)), side = new Vec3(-Math.sin(a), 0, Math.cos(a)), up = side.cross(along).scale(side.cross(along).y < 0 ? -1 : 1);
        int reach = (int) (length / 2 + 4);
        for (int x = (int) at.x - reach; x <= at.x + reach; x++) for (int y = (int) at.y - reach; y <= at.y + reach; y++) for (int z = (int) at.z - reach; z <= at.z + reach; z++) {
            if (off(x, z) < FREE || y <= FLOOR || felt(x, y, z) || !s.v.isAir(x, y, z)) continue;
            Vec3 d = new Vec3(x + 0.5, y + 0.5, z + 0.5).subtract(at);
            double u = d.dot(along) / (length / 2), v = d.dot(up), w = d.dot(side);
            if (Math.abs(u) > 1 || v > 1.4 || v < -deep) continue;
            // Full amidships, square at the stern, sharp at the bow.
            double plan = u > 0 ? 1 - u * u * u : 1 - 0.3 * u * u, round = Math.sqrt(Math.max(0, 1 - Mth.square(Math.min(0, v) / deep)));
            double half = beam * plan * (0.25 + 0.75 * round), skin = half - Math.abs(w);
            if (skin < 0) continue;
            double rot = Noise.at(971, x / 3.4, y / 3.4, z / 3.4);
            int frame = Math.floorMod((int) Math.floor(d.dot(along)), 4);
            boolean shell = skin < 1.25 || v < -deep + 1.3 || u < -0.93;
            if (shell && (rot < 0.66 || frame == 0)) s.set(x, y, z, frame == 0 || v > 0.2 ? Blocks.DARK_OAK_LOG : rot < 0.2 ? Blocks.SPRUCE_PLANKS : Blocks.DARK_OAK_PLANKS);
            else if (!shell && v > -1.2 && v <= -0.1 && rot < 0.5) s.set(x, y, z, Blocks.DARK_OAK_PLANKS);
        }
        for (double m : new double[] {-0.35, 0.3}) {
            Vec3 foot = at.add(along.scale(m * length / 2)).add(up.scale(-deep + 1.5));
            double tall = deep + (m > 0 ? 8 : 5);
            for (double h = 0; h <= tall; h += 0.5) mast(s, foot.add(up.scale(h)));
            for (double w = -beam * 0.8; w <= beam * 0.8; w += 0.5) mast(s, foot.add(up.scale(tall - 2)).add(side.scale(w)));
        }
        // Somebody left a light on.
        Vec3 lamp = at.add(along.scale(length * 0.2)).add(up.scale(-2.5));
        BlockPos b = BlockPos.containing(lamp);
        if (off(b.getX(), b.getZ()) > FREE) s.set(b.getX(), b.getY(), b.getZ(), Blocks.VERDANT_FROGLIGHT);
    }

    /** Where the squid's free arms sway. */
    private static boolean felt(int x, int y, int z) {
        double side = Math.abs(x + 0.5 - EYE.x);
        return side > 5 && side < 15 && y > EYE.y - 9 && y < EYE.y + 4 && z > EYE.z - 16 && z < EYE.z + 3;
    }

    private static void mast(Sculpt s, Vec3 p) {
        BlockPos b = BlockPos.containing(p);
        if (off(b.getX(), b.getZ()) > FREE && s.v.isAir(b.getX(), b.getY(), b.getZ())) s.set(b.getX(), b.getY(), b.getZ(), Blocks.STRIPPED_DARK_OAK_WOOD);
    }

    // ---- What sank them ----------------------------------------------------------------------------

    private static void squid(Site site, Sculpt s) {
        double x = EYE.x, z = EYE.z;
        // Head, mantle up along the wall, and the two fins at its tip.
        Sdf head = Sdf.ellipsoid(x, EYE.y, z + 5.5, 7.6, 6.6, 7);
        Sdf mantle = Sdf.tube(6.2, new Vec3(x, EYE.y + 2, z + 7), new Vec3(x, EYE.y + 9, z + 7.5)).blend(Sdf.tube(3.4, new Vec3(x, EYE.y + 10, z + 6.5), new Vec3(x, EYE.y + 15, z + 3)), 4);
        Sdf body = head.blend(mantle, 3);
        s.fill(body, SKIN);
        for (int side = -1; side <= 1; side += 2) {
            Vec3 root = new Vec3(x + side * 3, EYE.y + 13, z + 5);
            s.fillAir(Sdf.of(new double[] {root.x - 9, root.y - 7, root.z - 2, root.x + 9, root.y + 5, root.z + 2}, (px, py, pz) ->
                    Math.max(Math.abs(px - root.x) + Math.abs(py - root.y + 1) * 1.2 - 7.5, Math.abs(pz - root.z) - 0.9)), SKIN);
        }
        // The eye rolls in a socket, and has lids.
        s.fill(Sdf.ellipsoid(x, EYE.y, z + 0.6, 5.2, 4.8, 3.2), SKIN);
        s.carve(Sdf.sphere(x, EYE.y, z, EYEBALL + 1.05));
        s.carve(Sdf.ellipsoid(x, EYE.y, z - 2.5, 4.3, 3.1, 3));
        s.paint(Sdf.ellipsoid(x, EYE.y, z - 1, 5.4, 4.4, 3.4), Mix.of(Blocks.CRIMSON_HYPHAE));

        s.fill(Sdf.sphere(x, EYE.y, z, EYEBALL), (px, py, pz, seed, depth) -> {
            double dx = Math.abs(px + 0.5 - x), dy = Math.abs(py + 0.5 - EYE.y);
            // The slit runs right through, so its weight stays in the middle.
            return (dx < 0.6 && dy < 2.2 ? Blocks.BLACK_CONCRETE : Math.hypot(dx, dy) < 2.1 ? Blocks.OCHRE_FROGLIGHT : Blocks.YELLOW_TERRACOTTA).defaultBlockState();
        });
        int e = (int) EYEBALL;
        BlockPos middle = BlockPos.containing(EYE);
        site.body(new Site.Body(EYE_ID, middle.offset(-e, -e, -e), middle.offset(e, e, e), 60, look(t -> Math.sin(t) * 40), null, null));
        site.onSetup.add(live -> live.drive(EYE_ID, look(t -> CacheBell.ride(live).height() + CacheBell.DECK + 3)));

        // Arms that hold on to what is there, half a turn round the elevator each. Each is a line of points: turn from south, radius, height.
        arm(s, 2.1, 0.5, new double[][] {{0.30, 13, -10}, {0.75, 11.5, -13}, {1.35, 10.5, -13}, {2.0, 10, -10}, {2.6, 11, -6}, {3.0, 13, -4}});
        arm(s, 2.1, 0.5, new double[][] {{-0.30, 13, -10}, {-0.8, 12, -16}, {-1.4, 10.5, -18}, {-2.1, 10.2, -16}, {-2.7, 11.5, -13}});
        arm(s, 2.0, 0.5, new double[][] {{0.5, 14, -4}, {0.9, 12.5, 1}, {1.35, 13, 4}, {1.8, 15.5, 2}});
        arm(s, 1.9, 0.5, new double[][] {{-0.5, 14, -4}, {-0.95, 13, -2}, {-1.45, 14, -4}, {-1.9, 17, -6}, {-2.2, 19, -3}});
        // Two that hang down over the city.
        arm(s, 1.9, 0.6, new double[][] {{0.12, 15, -11}, {0.25, 14, -17}, {0.45, 16, -22}, {0.8, 17, -23}});
        arm(s, 1.9, 0.6, new double[][] {{-0.12, 15.5, -11}, {-0.3, 16, -16}, {-0.2, 18, -22}, {0, 17, -25}});
        // And two whose ends feel about.
        for (int side = -1; side <= 1; side += 2) feeler(site, s, side);
    }

    /** Looks at the height the function gives, straight ahead of it across the elevator. */
    private static KinematicMover.Path look(DoubleUnaryOperator height) {
        return new KinematicMover.Path() {
            @Override
            public Vec3 offset(double seconds) {
                return Vec3.ZERO;
            }

            @Override
            public double pitch(double seconds) {
                return -Mth.clamp(Math.atan2(height.applyAsDouble(seconds) - EYE.y, EYE.z - Z), -0.75, 0.75);
            }

            @Override
            public double topSpeed() {
                return 1;
            }

            @Override
            public double topSpin() {
                return 2;
            }
        };
    }

    private static Vec3 round(double turn, double r, double y) {
        return new Vec3(X + 0.5 + Math.sin(turn) * r, y, Z + 0.5 + Math.cos(turn) * r);
    }

    private static void arm(Sculpt s, double thick, double thin, double[][] line) {
        int steps = 80, parts = line.length - 1;
        for (int i = 0; i <= steps; i++) {
            double t = i / (double) steps * parts;
            int k = Math.min(parts - 1, (int) t);
            double f = t - k;
            double[] p = new double[3];
            for (int c = 0; c < 3; c++) p[c] = Mth.catmullrom((float) f, (float) line[Math.max(0, k - 1)][c], (float) line[k][c], (float) line[k + 1][c], (float) line[Math.min(parts, k + 2)][c]);
            double girth = Mth.lerp(i / (double) steps, thick, thin);
            Vec3 at = round(p[0], Math.max(p[1], FREE + girth), p[2]);
            boolean sucker = i % 4 == 0;
            s.fillAir(Sdf.sphere(at.x, at.y, at.z, Math.max(0.87, girth)), (x, y, z, seed, depth) ->
                    off(x, z) < Math.hypot(at.x - X - 0.5, at.z - Z - 0.5) - girth * 0.55 ? (sucker ? Blocks.WHITE_TERRACOTTA : Blocks.PINK_TERRACOTTA).defaultBlockState() : ARM.at(x, y, z, seed, depth));
        }
    }

    /** The end of an arm as a body of its own, that sways round where it joins the stump. */
    private static void feeler(Site site, Sculpt s, int side) {
        Vec3 joint = new Vec3(EYE.x + side * 9, EYE.y - 4, EYE.z - 1);
        s.fillAir(Sdf.tube(1.6, new Vec3(EYE.x + side * 5, EYE.y - 3, EYE.z + 4), new Vec3(EYE.x + side * 8, EYE.y - 5, EYE.z + 2), joint.add(0, 0, 1.6)), SKIN);
        int x0 = BlockPos.containing(joint).getX(), y0 = BlockPos.containing(joint).getY(), z0 = BlockPos.containing(joint).getZ() - 2;
        Vec3 sum = Vec3.ZERO;
        int n = 0;
        BlockPos from = new BlockPos(Math.min(x0, x0 + side * 2), y0 - 2, z0 - 11), to = new BlockPos(Math.max(x0, x0 + side * 2), y0 + 4, z0);
        // Nothing else may lie in its box: it would go with the arm.
        s.clear(from.getX(), from.getY(), from.getZ(), to.getX(), to.getY(), to.getZ());
        for (int i = 0; i <= 11; i++) {
            int bend = (int) Math.round(Math.sin(i / 3.2) * 1.2), up = (int) Math.round(i * i / 36.0);
            for (int dx = 0; dx <= (i < 7 ? 1 : 0); dx++) for (int dy = 0; dy <= (i < 9 ? 1 : 0); dy++) {
                BlockPos at = new BlockPos(x0 + side * Math.max(0, dx + (bend > 0 ? 1 : 0)), y0 + up + dy, z0 - i);
                if (at.getX() < from.getX() || at.getX() > to.getX() || !s.v.isAir(at.getX(), at.getY(), at.getZ())) continue;
                s.set(at.getX(), at.getY(), at.getZ(), dy == 0 && i % 2 == 0 ? Blocks.PINK_TERRACOTTA.defaultBlockState() : SKIN.at(at.getX(), at.getY(), at.getZ(), 0, 0));
                sum = sum.add(Vec3.atCenterOf(at));
                n++;
            }
        }
        Vec3 arm = sum.scale(1.0 / n).subtract(x0 + 0.5, y0 + 0.5, z0 + 0.5);
        site.body(new Site.Body(ARM_ID + (side < 0 ? "west" : "east"), from, to, 40, new KinematicMover.Path() {
            /** The body turns round its own middle: this puts the joint back where it was. */
            @Override
            public Vec3 offset(double t) {
                double yaw = yaw(t), pitch = pitch(t), flat = arm.z * Math.cos(pitch) - arm.y * Math.sin(pitch), high = arm.y * Math.cos(pitch) + arm.z * Math.sin(pitch);
                return new Vec3(arm.x * Math.cos(yaw) + flat * Math.sin(yaw), high, -arm.x * Math.sin(yaw) + flat * Math.cos(yaw)).subtract(arm);
            }

            @Override
            public double yaw(double t) {
                return Math.sin(t * 0.55 + side) * 0.16 * side;
            }

            @Override
            public double pitch(double t) {
                return Math.sin(t * 0.8 + side * 2) * 0.14;
            }

            @Override
            public double topSpeed() {
                return 2;
            }

            @Override
            public double topSpin() {
                return 0.5;
            }
        }, null, null));
    }

    // ---- And the city ------------------------------------------------------------------------------

    private static final Mix PAVING = (x, y, z, seed, depth) -> {
        double r = Math.hypot(x - X, z - Z), a = Math.atan2(z - Z, x - X);
        int ring = (int) r;
        if (ring == 7 || ring == 12 || ring == PLAZA) return Blocks.DARK_PRISMARINE.defaultBlockState();
        boolean ray = Math.abs(Math.sin(a * 6)) < 1.6 / r;
        return (ray ? Blocks.PRISMARINE_BRICKS : Noise.at(981, x / 3.0, 0, z / 3.0) > 0.7 ? Blocks.POLISHED_DIORITE : Blocks.CALCITE).defaultBlockState();
    };
    private static final Mix STONE = Mix.patches(Blocks.CALCITE, 5, Blocks.POLISHED_DIORITE, 3, Blocks.DIORITE, 1);

    private static void city(Site site, Sculpt s) {
        for (int x = X - PLAZA; x <= X + PLAZA; x++) for (int z = Z - PLAZA; z <= Z + PLAZA; z++) if (off(x, z) < PLAZA + 1) s.set(x, FLOOR, z, PAVING);
        for (int i = 0; i < 24; i++) {
            double a = i * Math.PI / 12, r = i % 2 == 0 ? 12.5 : 16;
            s.set(X + (int) Math.round(Math.cos(a) * r), FLOOR, Z + (int) Math.round(Math.sin(a) * r), Blocks.SEA_LANTERN);
        }
        houses(s);
        // Pillars round the square. Some still stand, and some of those still carry something.
        int[] tall = {8, 8, 3, 7, 7, 0, 5, 8, 8, 2, 6, 6};
        for (int i = 0; i < tall.length; i++) {
            double a = (i + 0.5) * Math.PI / 6;
            // The way to the temple stays free.
            if (Math.cos(a) < -0.9 || tall[i] == 0) continue;
            int x = X + (int) Math.round(Math.cos(a) * 15), z = Z + (int) Math.round(Math.sin(a) * 15);
            pillar(s, x, z, FLOOR + 1, FLOOR + tall[i], tall[i] > 5);
            if (tall[i] > 5 && tall[(i + 1) % tall.length] == tall[i]) {
                double b = (i + 1.5) * Math.PI / 6;
                for (double t = 0; t <= 1; t += 0.04) {
                    double c = Mth.lerp(t, a, b);
                    s.box(X + (int) Math.round(Math.cos(c) * 15), FLOOR + tall[i] + 1, Z + (int) Math.round(Math.sin(c) * 15), X + (int) Math.round(Math.cos(c) * 15), FLOOR + tall[i] + 2, Z + (int) Math.round(Math.sin(c) * 15), STONE);
                }
            }
        }
        temple(site, s);
        clam(s, X + 3, Z + 13);
        s.chat(X - 4, FLOOR + 1, Z - 10, "killclaude.sign.cache.deep");
    }

    private static void pillar(Sculpt s, int x, int z, int y0, int y1, boolean whole) {
        s.box(x - 1, y0, z - 1, x + 1, y0, z + 1, Blocks.POLISHED_DIORITE);
        s.box(x, y0, z, x, y1, z, Blocks.QUARTZ_PILLAR);
        if (whole) s.box(x - 1, y1, z - 1, x + 1, y1, z + 1, Blocks.POLISHED_DIORITE);
    }

    /** Streets of houses that climb the wall, with the lights still on. Half as big as they look. */
    private static void houses(Sculpt s) {
        for (int tier = 2; tier >= 0; tier--) for (int i = 0; i < 20; i++) {
            double a = (i + tier * 0.5) * Math.PI * 2 / 20, r = 20.5 + tier * 3.4;
            // Not behind the temple.
            if (Math.cos(a) < -0.8) continue;
            int x = X + (int) Math.round(Math.cos(a) * r), z = Z + (int) Math.round(Math.sin(a) * r), base = FLOOR + 1;
            int half = 1 + (s.roll(i, tier, 0, 91) < 0.45 ? 1 : 0), top = base + 3 + tier * 4 + (int) (s.roll(i, tier, 1, 92) * 5);
            Block lit = s.roll(i, tier, 2, 93) < 0.6 ? Blocks.SEA_LANTERN : Blocks.OCHRE_FROGLIGHT;
            s.box(x - half, base, z - half, x + half, top, z + half, (px, py, pz, seed, depth) -> {
                boolean corner = Math.abs(px - x) == half && Math.abs(pz - z) == half;
                boolean window = !corner && Math.floorMod(py - base, 4) == 2 && (px + pz & 1) == 0 && s.roll(px, py, pz, 94) < 0.6;
                return window ? lit.defaultBlockState() : corner ? Blocks.POLISHED_DIORITE.defaultBlockState() : STONE.at(px, py, pz, seed, depth);
            });
            int roof = (int) (s.roll(i, tier, 3, 95) * 3);
            if (roof == 0) s.fill(Sdf.ellipsoid(x + 0.5, top + 1, z + 0.5, half + 0.9, half + 1.6, half + 0.9), Mix.of(Blocks.WAXED_OXIDIZED_CUT_COPPER));
            else if (roof == 1) for (int h = 0; h <= half + 1; h++) s.box(x - half + h, top + 1 + h, z - half, x + half - h, top + 1 + h, z + half, Blocks.WAXED_WEATHERED_CUT_COPPER);
            else {
                s.box(x - half, top + 1, z - half, x + half, top + 1, z + half, Blocks.DARK_PRISMARINE);
                s.box(x, top + 2, z, x, top + 4, z, Blocks.PRISMARINE_WALL);
            }
        }
    }

    /** Six pillars and a gable, west of the square. What it was built for is inside. */
    private static void temple(Site site, Sculpt s) {
        int front = X - 18, back = X - 29, g = FLOOR + 2, top = g + 9;
        s.clear(back, FLOOR + 1, Z - 7, front + 2, top + 9, Z + 7);
        s.box(back - 1, FLOOR, Z - 7, front + 1, FLOOR + 1, Z + 7, STONE);
        s.box(front + 1, FLOOR + 1, Z - 7, front + 1, FLOOR + 1, Z + 7, Sculpt.stairs(Blocks.QUARTZ_STAIRS, Direction.WEST, false));
        s.box(back - 1, g, Z - 7, front, g, Z + 7, STONE);
        s.box(front, g, Z - 7, front, g, Z + 7, Sculpt.stairs(Blocks.QUARTZ_STAIRS, Direction.WEST, false));
        for (int dz = -6; dz <= 6; dz += 3) if (dz != 0) pillar(s, front - 2, Z + dz, g + 1, top, true);
        // Walls, with a doorway three wide.
        s.box(back - 1, g + 1, Z - 6, back - 1, top, Z + 6, STONE);
        for (int side = -1; side <= 1; side += 2) s.box(back, g + 1, Z + side * 6, front - 5, top, Z + side * 6, STONE);
        s.box(front - 5, g + 1, Z - 6, front - 5, top, Z + 6, STONE);
        s.clear(front - 5, g + 1, Z - 1, front - 5, g + 5, Z + 1);
        for (int side = -1; side <= 1; side += 2) for (int y = g + 3; y <= g + 6; y++) s.set(front - 5, y, Z + side * 4, Blocks.CYAN_STAINED_GLASS);
        // The gable, with a sun in it that went out.
        for (int h = 0; h <= 8; h++) {
            s.box(back - 1, top + 1 + h, Z - 8 + h, front - 1, top + 1 + h, Z + 8 - h, h == 0 ? STONE : Mix.of(Blocks.WAXED_OXIDIZED_CUT_COPPER));
            if (h > 0 && h < 8) s.box(front - 1, top + 1 + h, Z - 7 + h, front - 1, top + 1 + h, Z + 7 - h, STONE);
        }
        s.box(front - 1, top + 3, Z - 1, front - 1, top + 5, Z + 1, Blocks.PEARLESCENT_FROGLIGHT);
        for (int side = -1; side <= 1; side += 2) {
            s.set(back + 1, g, Z + side * 3, Blocks.SEA_LANTERN);
            s.set(front - 7, g, Z + side * 3, Blocks.SEA_LANTERN);
            s.set(front - 3, g, Z + side * 2, Blocks.SEA_LANTERN);
        }
        s.box(back, g + 1, Z - 1, back, g + 1, Z + 1, Blocks.DARK_PRISMARINE);
        site.lootChest("deep_temple", back + 2, g + 1, Z, Direction.EAST, Site.Reach.HIDDEN);
    }

    /** A clam as big as a cart, open, with its pearl. */
    private static void clam(Sculpt s, int x, int z) {
        int g = FLOOR;
        s.fill(Sdf.ellipsoid(x + 0.5, g + 1, z + 0.5, 3.6, 1.7, 2.8), Mix.of(Blocks.PURPLE_TERRACOTTA));
        s.carve(Sdf.ellipsoid(x + 0.5, g + 2.6, z, 2.6, 1.5, 2));
        for (int dx = -3; dx <= 3; dx++) for (int h = 1; h <= 5 - Math.abs(dx) / 2; h++) s.set(x + dx, g + h, z + 2 + h / 3, (dx & 1) == 0 ? Blocks.PURPLE_TERRACOTTA : Blocks.MAGENTA_TERRACOTTA);
        s.set(x, g + 2, z, Blocks.PEARLESCENT_FROGLIGHT);
        s.box(x - 3, g, z - 2, x + 3, g, z + 3, Blocks.CALCITE);
    }
}
