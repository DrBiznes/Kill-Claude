package com.killclaude.rooms.content.sandbox.built.hourglass;

import static com.killclaude.rooms.level.Site.air;
import static com.killclaude.rooms.level.Site.box;
import static com.killclaude.rooms.level.Site.ground;
import static com.killclaude.rooms.level.Site.turret;

import com.killclaude.enemy.Asks;
import com.killclaude.enemy.Tag;
import com.killclaude.rooms.building.BuildingBlocks;
import com.killclaude.rooms.content.sandbox.Sandbox;
import com.killclaude.rooms.content.sandbox.ToyLooks;
import com.killclaude.rooms.kit.Mix;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.level.Site.SupplyKind;
import com.killclaude.rooms.sand.SandGlass;
import com.killclaude.rooms.sand.SandGlass.Wheel;
import com.killclaude.rooms.sand.SandModule;
import com.killclaude.rooms.sand.SinkSandBlock;
import com.killclaude.rooms.sculpt.Sculpt;
import com.killclaude.rooms.sculpt.Sdf;
import com.killclaude.rooms.style.Halls;
import com.killclaude.rooms.style.Look;
import com.killclaude.rooms.style.Onb;
import com.killclaude.rooms.style.Props;
import com.killclaude.rooms.style.WoolStand;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The Hourglass, a branch that stands on The Sandbox's tall spot (docs/layers/sandbox/BRANCHES.md §1): the floor runs out. Everything is
 * round one axis, bottom to top: a well in the foot where the sand carries you, the lower glass where it runs out in the middle of a
 * fight, a stair round the outside past the waist, and the upper glass with the boss. What happens in it is {@link HourglassSand}'s.
 */
public final class Hourglass {
    public static final String ID = "hourglass", LOWER = "hourglass_low", STAIR = "hourglass_stair", UPPER = "hourglass_top";

    /** Feet: the bottom of the well, its gallery, the lower glass empty and full, the landing at the waist, the upper glass empty and full. */
    static final int WELL = 50, GALLERY = 67, LOW = 75, LOW_FULL = 84, WAIST = 98, TOP = 102, TOP_FULL = 112;
    private static final int CEILING = 125;
    private static final double WELL_WIDE = 9, STAIR_IN = 17.3, STAIR_OUT = 20.6;

    /** Inside of the lower and of the upper glass, by height. */
    private static final double[] LOWER_GLASS = {14.6, 15, 15, 15, 15, 15, 15, 15, 15, 15, 15, 14.6, 14, 13, 11.6, 9.8, 7.6, 5.4, 3.8, 3, 2.6, 2.6, 2.6};
    private static final double[] UPPER_GLASS = {3.2, 5.6, 8.4, 10.8, 12.3, 13.3, 14.2, 14.9, 15.5, 16, 16.3};
    private static final int NECK = LOW + LOWER_GLASS.length;

    private final Site site;
    private final Sculpt s;
    private final int x, z;
    private final double cx, cz;

    private Hourglass(Site site, Sculpt s, Plot plot) {
        this.site = site;
        this.s = s;
        this.x = plot.x();
        this.z = plot.z();
        this.cx = x + 0.5;
        this.cz = z + 0.5;
    }

    public static void build(Site site, Sculpt s) {
        Look before = s.look;
        float depth = s.depth;
        s.look = ToyLooks.HOURGLASS;
        s.depth = 0;
        Hourglass glass = new Hourglass(site, s, Sandbox.plot("tall_spot"));
        glass.frame();
        glass.well();
        glass.entrance();
        glass.lower();
        glass.upper();
        glass.stair();
        glass.wool();
        glass.rules();
        s.look = before;
        s.depth = depth;
    }

    /** Inside of the glass at a height, or 0 where there is none. */
    private static double inside(double y) {
        int i = (int) Math.floor(y) - LOW, j = (int) Math.floor(y) - NECK;
        if (i < 0 || y >= CEILING) return 0;
        return i < LOWER_GLASS.length ? LOWER_GLASS[i] : UPPER_GLASS[Math.min(j, UPPER_GLASS.length - 1)];
    }

    // ---- What it looks like from outside ---------------------------------------------------------------

    /** Foot, head, four turned posts, and the glass with its brass collar. */
    private void frame() {
        Mix turned = (bx, y, bz, seed, depth) -> (Math.floorMod(y, 4) == 1 ? Blocks.STRIPPED_DARK_OAK_WOOD : Blocks.DARK_OAK_PLANKS).defaultBlockState();
        s.fill(Sdf.cylinder(cx, cz, 23.4, GALLERY - 1, GALLERY + 2), turned);
        s.fill(Sdf.cylinder(cx, cz, 22.4, GALLERY + 3, GALLERY + 4), turned);
        s.fill(Sdf.cylinder(cx, cz, 23.4, GALLERY + 5, LOW - 1), turned);
        band(23.5, GALLERY + 4, BuildingBlocks.PANEL_BRASS.get(), 22.3);
        s.fill(Sdf.cylinder(cx, cz, 23.4, CEILING, CEILING + 3), turned);
        band(23.5, CEILING + 1, BuildingBlocks.PANEL_BRASS.get(), 22.3);
        s.fill(Sdf.lathe(cx, cz, 9, CEILING + 4, CEILING + 7, y -> y < CEILING + 5 ? 8.5 : y < CEILING + 6 ? 5 : 2.5), Mix.of(Blocks.DARK_OAK_PLANKS));
        for (int k = 0; k < 4; k++) {
            double a = Math.PI / 4 + k * Math.PI / 2;
            DoubleUnaryOperator turn = y -> {
                double t = Math.floorMod((int) Math.floor(y) - LOW, 10);
                return t < 1 || t > 8 ? 1.75 : t == 4 || t == 5 ? 1.2 : 1.5;
            };
            s.fill(Sdf.lathe(cx + Math.cos(a) * 22, cz + Math.sin(a) * 22, 2, LOW, CEILING - 1, turn), (bx, y, bz, seed, depth) ->
                    (Math.floorMod(y - LOW, 10) == 0 ? BuildingBlocks.PANEL_BRASS.get() : Blocks.STRIPPED_DARK_OAK_WOOD).defaultBlockState());
        }
        // Glass all round, with hoops of pale wood where it bends, and nothing inside.
        for (int y = LOW; y < CEILING; y++) {
            double r = inside(y), out = Math.max(r, Math.max(inside(y - 1), inside(y + 1))) + 1.05;
            int far = (int) Math.ceil(out) + 1;
            for (int px = x - far; px <= x + far; px++) {
                for (int pz = z - far; pz <= z + far; pz++) {
                    double d = Math.hypot(px - x, pz - z);
                    if (d > out) continue;
                    if (d <= r) s.set(px, y, pz, Sculpt.AIR);
                    else s.set(px, y, pz, y == LOW || y == CEILING - 1 ? BuildingBlocks.PANEL_BRASS.get() : BuildingBlocks.CLEAR_GLASS.get());
                }
            }
        }
        // The waist: brass, and full of sand that never moves.
        s.fill(Sdf.cylinder(cx, cz, 4.4, NECK - 3, NECK - 1).cut(Sdf.cylinder(cx, cz, 2.6, NECK - 3, NECK - 1)), Mix.of(BuildingBlocks.PANEL_BRASS.get()));
        for (int y = NECK - 4; y < TOP; y++) disc(inside(y), y);
    }

    /** Still sand from wall to wall, with the ring in it. */
    private void disc(double r, int y) {
        BlockState sand = SandModule.SAND.get().defaultBlockState();
        for (int px = x - 17; px <= x + 17; px++) {
            for (int pz = z - 17; pz <= z + 17; pz++) {
                double d = Math.hypot(px - x, pz - z);
                if (d <= r) s.set(px, y, pz, sand.setValue(SinkSandBlock.MARK, Math.abs(d - RING) < 0.55));
            }
        }
    }

    static final double RING = 4;

    private void band(double outer, int y, Block block, double inner) {
        s.fill(Sdf.cylinder(cx, cz, outer, y, y).cut(Sdf.cylinder(cx, cz, inner, y, y)), Mix.of(block));
    }

    // ---- 1. The well: nothing to fight, only the sand ----------------------------------------------------

    private void well() {
        s.fill(Sdf.cylinder(cx, cz, WELL_WIDE + 2, WELL - 1, GALLERY - 2), (bx, y, bz, seed, depth) -> {
            int up = y - WELL;
            // A ring for every minute the sand has to go.
            if (up % 4 == 3) return Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState();
            double a = (Math.atan2(bz - z, bx - x) / (Math.PI * 2) + 1) * 12;
            return up % 4 == 1 && Math.abs(a - Math.round(a)) < 0.09 ? s.look.light : Blocks.SMOOTH_SANDSTONE.defaultBlockState();
        });
        s.carve(Sdf.cylinder(cx, cz, WELL_WIDE, WELL, GALLERY - 1));
        // The gallery round its top.
        s.fill(Sdf.cylinder(cx, cz, 15, GALLERY - 1, GALLERY - 1).cut(Sdf.cylinder(cx, cz, WELL_WIDE, GALLERY - 1, GALLERY - 1)), s.look.floor);
        s.carve(Sdf.cylinder(cx, cz, 15, GALLERY, LOW - 2));
        s.carve(Sdf.cylinder(cx, cz, WELL_WIDE, LOW - 1, LOW - 1));
        s.fill(ring(WELL_WIDE + 1, WELL_WIDE, GALLERY - 1), s.look.rim);
        s.fill(Sdf.cylinder(cx, cz, 16, GALLERY, LOW - 2).cut(Sdf.cylinder(cx, cz, 14.8, GALLERY, LOW - 2)), s.look.body);
        s.fill(ring(16, 14.8, GALLERY).union(ring(16, 14.8, LOW - 2)), s.look.border);
        for (int k = 0; k < 12; k++) {
            double a = Math.PI / 12 + k * Math.PI / 6;
            int px = BlockPos.containing(cx + Math.cos(a) * 14, 0, 0).getX(), pz = BlockPos.containing(0, 0, cz + Math.sin(a) * 14).getZ();
            s.box(px, GALLERY, pz, px, LOW - 2, pz, Blocks.STRIPPED_DARK_OAK_WOOD);
            s.set(px, GALLERY + 3, pz, s.look.light);
        }
        // Within a sword's reach of whoever stands on the sand.
        wheelPlate(x, GALLERY + 2, z - 11, Direction.SOUTH);
        for (int side : new int[] {-1, 1}) s.box(x + side, GALLERY, z - 11, x + side, GALLERY, z - 11, Blocks.STRIPPED_DARK_OAK_WOOD);
        s.text(x - 4, GALLERY, z - 10, "killclaude.sign.sand_wheel", 2);

        // At the bottom: a bay in the wall, with the wheel that fills it.
        s.box(x - 4, WELL - 1, z + 8, x + 4, WELL + 5, z + 13, s.look.body);
        s.box(x - 3, WELL - 1, z + 9, x + 3, WELL - 1, z + 11, s.look.floor);
        s.clear(x - 3, WELL, z + 8, x + 3, WELL + 4, z + 11);
        for (int side : new int[] {-4, 4}) s.box(x + side, WELL, z + 9, x + side, WELL + 4, z + 9, Blocks.STRIPPED_DARK_OAK_WOOD);
        s.set(x - 3, WELL + 5, z + 10, s.look.light);
        s.set(x + 3, WELL + 5, z + 10, s.look.light);
        wheelPlate(x, WELL + 2, z + 12, Direction.NORTH);
        s.text(x + 3, WELL, z + 10, "killclaude.sign.sand_fill", 2);
        site.supply("hourglass_well", x - 3, WELL, z + 11, Direction.EAST, SupplyKind.MONEY);

        SandGlass.author(site, s, new SandGlass.Shape("well", cx, cz, WELL, LOW, y -> WELL_WIDE, GALLERY - WELL, RING, null, 3.2, List.of(
                new Wheel(new Vec3(cx, GALLERY + 2.5, z - 10 + 0.6), Direction.SOUTH, GALLERY - WELL, 0),
                new Wheel(new Vec3(cx, WELL + 2.5, z + 11 + 0.4), Direction.NORTH, 0, LOW - WELL))));
        site.link(x - 11, GALLERY, z, x, WELL, z + 11).link(x, WELL, z + 11, x + 11, LOW, z);
    }

    private Sdf ring(double outer, double inner, int y) {
        return Sdf.cylinder(cx, cz, outer, y, y).cut(Sdf.cylinder(cx, cz, inner, y, y));
    }

    /** What a wheel hangs on: three by three of planks, with brass corners. */
    private void wheelPlate(int px, int y, int pz, Direction faces) {
        Direction side = faces.getClockWise();
        for (int a = -1; a <= 1; a++) {
            for (int h = -1; h <= 1; h++) s.set(px + side.getStepX() * a, y + h, pz + side.getStepZ() * a, a != 0 && h != 0 ? Blocks.GOLD_BLOCK : Blocks.DARK_OAK_PLANKS);
        }
    }

    private void entrance() {
        int door = x + 21;
        s.box(door - 5, GALLERY - 1, z - 5, door + 1, LOW - 1, z + 5, Blocks.DARK_OAK_PLANKS);
        s.box(x + 13, GALLERY - 1, z - 2, x + 25, GALLERY - 1, z + 2, s.look.floor);
        s.clear(x + 13, GALLERY, z - 2, x + 25, GALLERY + 4, z + 2);
        for (int side : new int[] {-3, 3}) {
            s.set(door - 3, GALLERY + 2, z + side, s.look.light);
            Props.lampPost(s, x + 25, GALLERY, z + side, 3);
        }
        Halls.gate(site, s, "gate_" + ID, door, GALLERY, z, Direction.EAST, true);
        Halls.gate(site, s, "glass_low", x + 16, GALLERY, z, Direction.EAST, false);
        site.slots.add(ID);
        site.arrival("gate_" + ID, x + 26.5, GALLERY, cz, -90);
        site.arrival("in_" + ID, x + 18.5, GALLERY, cz, 90);
        site.buildings.put(ID, new Site.Building(ID, List.of(box(x - 25, WELL - 2, z - 25, x + 20, CEILING + 10, z + 25), box(x + 21, LOW, z - 25, x + 25, CEILING + 10, z + 25)),
                box(x + 22, GALLERY, z - 2, x + 25, GALLERY + 2, z + 2)));
        site.labels.put("gate_" + ID, new Vec3(x + 23.5, GALLERY + 6, cz));
    }

    // ---- 2. The lower glass: a fight on sand that runs out ------------------------------------------------

    /** North and south, for the wheels; the diagonals have the bays. */
    private void lower() {
        double r = 14.6;
        s.fill(Sdf.cylinder(cx, cz, 15, LOW - 1, LOW - 1).cut(Sdf.cylinder(cx, cz, WELL_WIDE, LOW - 1, LOW - 1)), s.look.floor);
        s.fill(ring(WELL_WIDE + 1, WELL_WIDE, LOW - 1), s.look.border);
        List<Wheel> wheels = new ArrayList<>();
        for (int y : new int[] {LOW + 2, LOW_FULL + 2}) {
            for (int side : new int[] {-1, 1}) {
                Direction in = side < 0 ? Direction.SOUTH : Direction.NORTH;
                wheelPlate(x, y, z + side * 15, in);
                boolean low = y < LOW_FULL;
                wheels.add(new Wheel(new Vec3(cx, y + 0.5, cz + side * (r - 0.75)), in, low ? 0 : LOW_FULL - LOW, low ? LOW_FULL - LOW : 0));
            }
        }
        // Bays in the glass that the full sand leads into.
        List<Site.Spawn> spawns = new ArrayList<>();
        for (int[] d : new int[][] {{-1, -1}, {-1, 1}, {1, 1}, {1, -1}}) {
            int bx = x + d[0] * 11, bz = z + d[1] * 11;
            // Walls only outside the glass: towards the middle a bay is open, or whoever spawns in it is shut in a box.
            s.box(bx - 2, LOW_FULL - 1, bz - 2, bx + 2, LOW_FULL + 3, bz + 2, (px, y, pz, seed, depth) -> {
                boolean slab = y == LOW_FULL - 1 || y == LOW_FULL + 3;
                if (Math.hypot(px - x, pz - z) <= (slab ? 13.39 : inside(y))) return s.v.at(px, y, pz);
                return (slab ? Blocks.DARK_OAK_PLANKS : Blocks.STRIPPED_DARK_OAK_WOOD).defaultBlockState();
            });
            for (int px = bx - 1; px <= bx + 1; px++) for (int pz = bz - 1; pz <= bz + 1; pz++) {
                if (Math.hypot(px - x, pz - z) >= 13.4) s.set(px, LOW_FULL - 1, pz, s.look.deck);
                s.clear(px, LOW_FULL, pz, px, LOW_FULL + 2, pz);
            }
            s.set(bx, LOW_FULL + 3, bz, s.look.light);
            spawns.add(turret(bx, LOW_FULL, bz));
            spawns.add(ground(x + d[0] * 8, LOW, z + d[1] * 8));
            spawns.add(air(x + d[0] * 5, LOW_FULL + 3, z + d[1] * 5));
        }
        spawns.add(ground(x - 12, LOW, z));
        spawns.add(ground(x + 12, LOW, z));
        SandGlass.author(site, s, new SandGlass.Shape("low", cx, cz, LOW, LOW_FULL, y -> Math.min(15, inside(y)), 0, RING, NECK - 5, 3, wheels));
        site.fights.add(new Site.Fight(LOWER, box(x - 12, LOW, z - 12, x + 12, LOW + 3, z + 12), List.of("glass_low"), List.of(), spawns, 15, 3, false, null, live -> HourglassSand.of(live).won())
                .wave(Asks.many(Tag.GROUND, Tag.FODDER)).wave(Asks.one(Tag.FIXED), Asks.many(Tag.GROUND, Tag.FODDER)).wave(Asks.one(Tag.FLYING), Asks.one(Tag.FIXED), Asks.many(Tag.GROUND)));

        // The way on, as high as the full sand: over the way in, to the east.
        s.box(x + 13, LOW_FULL - 1, z - 3, x + 18, LOW_FULL + 4, z + 3, Blocks.DARK_OAK_PLANKS);
        s.box(x + 13, LOW_FULL - 1, z - 2, x + 20, LOW_FULL - 1, z + 2, s.look.floor);
        s.clear(x + 12, LOW_FULL, z - 2, x + 20, LOW_FULL + 3, z + 2);
        s.set(x + 14, LOW_FULL + 4, z, s.look.light);
        Halls.gate(site, s, "glass_out", x + 16, LOW_FULL, z, Direction.EAST, true);
        site.link(x + 11, LOW, z, x + 14, LOW_FULL, z);
    }

    // ---- 3. Outside, up and round the waist -------------------------------------------------------------

    private void stair() {
        // East is 0 and the stair climbs clockwise as seen from above: south, west, and in from the north.
        Mix tread = Mix.of(Blocks.DARK_OAK_PLANKS), edge = Mix.of(Blocks.STRIPPED_DARK_OAK_WOOD);
        double landing = Math.toRadians(40), each = (Math.toRadians(262) - landing) / 2, mid = (STAIR_IN + STAIR_OUT) / 2, start = Math.toRadians(4);
        double run = each * mid / (WAIST - LOW_FULL);
        double at = s.spiral(cx, cz, STAIR_IN, STAIR_OUT, LOW_FULL - 1, WAIST - 1, start, true, run, tread, edge);
        slice(at, at + landing, WAIST - 1, STAIR_IN - 3, STAIR_OUT);
        double end = s.spiral(cx, cz, STAIR_IN, STAIR_OUT, WAIST - 1, TOP_FULL - 1, at + landing, true, each * mid / (TOP_FULL - WAIST), tread, edge);
        slice(end, end + Math.toRadians(16), TOP_FULL - 1, STAIR_IN, STAIR_OUT);
        slice(-Math.toRadians(8), start, LOW_FULL - 1, STAIR_IN, STAIR_OUT);
        for (int px = x - 21; px <= x + 21; px++) for (int pz = z - 21; pz <= z + 21; pz++) for (int y = LOW_FULL; y <= TOP_FULL; y++) {
            if (s.v.at(px, y, pz).is(Blocks.SMOOTH_QUARTZ_SLAB)) s.set(px, y, pz, Sculpt.slab(Blocks.DARK_OAK_SLAB, false));
        }
        // A rail outside, and lamps on it.
        int far = (int) STAIR_OUT + 1;
        for (int px = x - far; px <= x + far; px++) {
            for (int pz = z - far; pz <= z + far; pz++) {
                double d = Math.hypot(px - x, pz - z), a = Math.atan2(pz - z, px - x);
                if (d <= STAIR_OUT - 1.05 || d > STAIR_OUT) continue;
                for (int y = LOW_FULL - 1; y < TOP_FULL; y++) {
                    if (s.v.isAir(px, y, pz) || !s.v.isAir(px, y + 1, pz) || !s.v.isAir(px, y + 2, pz) || Math.abs(d - 22) < 1.8 && Math.abs(Math.abs(Math.cos(2 * a))) < 0.02) continue;
                    s.set(px, y + 1, pz, Blocks.DARK_OAK_FENCE);
                    if (Math.floorMod(px * 5 + pz * 3, 17) == 0) s.set(px, y + 2, pz, Blocks.LANTERN);
                    y += 3;
                }
            }
        }
        double middle = at + landing / 2;
        BlockPos rest = around(middle, 15.6, WAIST);
        site.supply("hourglass_waist", rest.getX(), WAIST, rest.getZ(), Direction.SOUTH);
        BlockPos hint = around(middle + 0.2, 16.6, WAIST);
        s.text(hint.getX(), WAIST, hint.getZ(), "killclaude.sign.sand_ring", 3);
        List<Site.Spawn> flyers = new ArrayList<>();
        for (double deg : new double[] {30, 70, 110, 150}) {
            BlockPos p = around(Math.toRadians(deg), 28, WAIST + 2);
            flyers.add(air(p.getX(), p.getY(), p.getZ()));
        }
        BlockPos from = around(Math.toRadians(55), 19, 0);
        flyers.add(ground(from.getX(), standing(from), from.getZ()));
        site.fights.add(new Site.Fight(STAIR, box(from.getX() - 4, LOW_FULL + 2, from.getZ() - 4, from.getX() + 4, LOW_FULL + 9, from.getZ() + 4), List.of(), List.of(), flyers, 7, 2, false, null, null)
                .wave(Asks.many(Tag.FLYING)).wave(Asks.many(Tag.FLYING)));
    }

    /** The feet height of the stair at a column. */
    private int standing(BlockPos at) {
        for (int y = TOP_FULL; y >= LOW_FULL; y--) if (!s.v.isAir(at.getX(), y - 1, at.getZ()) && s.v.isAir(at.getX(), y, at.getZ())) return y;
        throw new IllegalStateException("The stair does not pass " + at);
    }

    private BlockPos around(double angle, double r, int y) {
        return BlockPos.containing(cx + Math.cos(angle) * r, y, cz + Math.sin(angle) * r);
    }

    /** A flat piece of the ring the stair runs on. */
    private void slice(double from, double to, int y, double r0, double r1) {
        int far = (int) Math.ceil(r1);
        for (int px = x - far; px <= x + far; px++) {
            for (int pz = z - far; pz <= z + far; pz++) {
                double d = Math.hypot(px - x, pz - z), a = Math.atan2(pz - z, px - x);
                while (a < from) a += Math.PI * 2;
                if (d < r0 || d > r1 || a > to) continue;
                s.set(px, y, pz, d > r1 - 1.01 ? Blocks.STRIPPED_DARK_OAK_WOOD : Blocks.DARK_OAK_PLANKS);
                if (s.v.isAir(px, y - 1, pz)) s.set(px, y - 1, pz, Blocks.STRIPPED_DARK_OAK_WOOD);
                for (int up = 1; up <= 4; up++) if (!s.v.at(px, y + up, pz).is(Blocks.GLASS)) s.set(px, y + up, pz, Sculpt.AIR);
            }
        }
    }

    // ---- 4. The upper glass ----------------------------------------------------------------------------

    private void upper() {
        s.fill(Sdf.cylinder(cx, cz, 10, CEILING, CEILING).cut(Sdf.cylinder(cx, cz, 9, CEILING, CEILING)), Mix.of(s.look.light));
        s.fill(Sdf.cylinder(cx, cz, 2.5, CEILING, CEILING), Mix.of(s.look.light));
        List<Wheel> wheels = new ArrayList<>();
        for (int side : new int[] {1, -1}) {
            Direction in = side > 0 ? Direction.WEST : Direction.EAST;
            wheelPlate(x + side * 17, TOP_FULL + 2, z, in);
            wheels.add(new Wheel(new Vec3(cx + side * 15.7, TOP_FULL + 2.5, cz), in, TOP_FULL - TOP, 0));
        }
        SandGlass.author(site, s, new SandGlass.Shape("top", cx, cz, TOP, TOP_FULL, y -> inside(y), TOP_FULL - TOP, RING, CEILING - 1, 3.3, wheels));

        // In from the north.
        s.box(x - 3, TOP_FULL - 1, z - 20, x + 3, TOP_FULL + 4, z - 15, (px, y, pz, seed, depth) -> Math.hypot(px - x, pz - z) <= 16.3 ? s.v.at(px, y, pz)
                : Blocks.DARK_OAK_PLANKS.defaultBlockState());
        for (int pz = z - 20; pz <= z - 14; pz++) for (int px = x - 2; px <= x + 2; px++) {
            if (Math.hypot(px - x, pz - z) > 16.3) s.set(px, TOP_FULL - 1, pz, s.look.floor);
            s.clear(px, TOP_FULL, pz, px, TOP_FULL + 3, pz);
        }
        Halls.gate(site, s, "glass_top", x, TOP_FULL, z - 18, Direction.NORTH, false);
        site.arrival("boss_" + ID, cx, TOP_FULL, z - 18.5, 0);
    }

    private void wool() {
        // Outside the glass to the south, where it can be seen from the first moment of the fight.
        s.box(x - 5, TOP_FULL - 2, z + 16, x + 5, TOP_FULL - 1, z + 24, (px, y, pz, seed, depth) -> {
            double d = Math.hypot(px - x, pz - z);
            if (d <= 17.4) return s.v.at(px, y, pz);
            return (Math.abs(px - x) == 5 || pz == z + 24 ? Blocks.STRIPPED_DARK_OAK_WOOD : Blocks.DARK_OAK_PLANKS).defaultBlockState();
        });
        s.clear(x - 5, TOP_FULL, z + 18, x + 5, TOP_FULL + 7, z + 24);
        s.box(x - 3, TOP_FULL - 1, z + 15, x + 3, TOP_FULL + 4, z + 17, (px, y, pz, seed, depth) -> Math.hypot(px - x, pz - z) <= 16.3 ? s.v.at(px, y, pz)
                : Blocks.DARK_OAK_PLANKS.defaultBlockState());
        for (int pz = z + 15; pz <= z + 18; pz++) for (int px = x - 2; px <= x + 2; px++) {
            if (Math.hypot(px - x, pz - z) > 16.3) s.set(px, TOP_FULL - 1, pz, s.look.floor);
            s.clear(px, TOP_FULL, pz, px, TOP_FULL + 3, pz);
        }
        Halls.gate(site, s, "cage_" + ID, x, TOP_FULL, z + 17, Direction.SOUTH, true);
        WoolStand.build(site, s, ID, x - 1, TOP_FULL, z + 22, Direction.NORTH);
        // Under glass: no move gets anybody to a wool before a door opens.
        for (int px = x - 6; px <= x + 6; px++) for (int pz = z + 14; pz <= z + 25; pz++) for (int y = TOP_FULL - 1; y <= TOP_FULL + 8; y++) {
            boolean shell = Math.abs(px - x) == 6 || pz == z + 25 || y == TOP_FULL + 8;
            if (shell && s.v.isAir(px, y, pz) && Math.hypot(px - x, pz - z) > 16.3) s.set(px, y, pz, y == TOP_FULL - 1 || y == TOP_FULL + 8 && (Math.abs(px - x) == 6 || pz == z + 25) ? Blocks.STRIPPED_DARK_OAK_WOOD : Blocks.GLASS);
        }
        s.box(x + 7, TOP_FULL - 1, z + 18, x + 9, TOP_FULL - 1, z + 22, Blocks.DARK_OAK_PLANKS);
        s.clear(x + 6, TOP_FULL, z + 19, x + 9, TOP_FULL + 3, z + 21);
        s.box(x + 6, TOP_FULL - 1, z + 19, x + 6, TOP_FULL - 1, z + 21, Blocks.DARK_OAK_PLANKS);
        site.door("off_" + ID, x + 6, TOP_FULL, z + 19, x + 6, TOP_FULL + 3, z + 21, Onb.DOOR, true);
        // And down again on a line, to the way back to the castle.
        BlockPos post = new BlockPos(x + 9, TOP_FULL, z + 20);
        // Steep, or somebody fast jumps up the line, and far enough out to pass the band that catches people off the stair.
        int ex = -55, ez = -35, ey = s.top(ex, ez, 80, 40) + 1;
        com.killclaude.rooms.zip.ZipLine.build(site, s, post, new BlockPos(ex + 1, ey, ez), Blocks.STRIPPED_DARK_OAK_WOOD);
        site.route(post.getX() - 1, TOP_FULL, post.getZ(), ex, ey, ez);
    }

    // ---- What holds for all of it ------------------------------------------------------------------------

    private void rules() {
        site.hints(ID)
                .step("low", live -> !live.isCleared(LOWER))
                // A run opened again after the fight finds the figure stuck without the fact, so the boss counts too.
                .step("figure", live -> !live.facts().has("progress", "hourglass_figure") && !live.isCleared(UPPER))
                .step("boss", live -> !live.isCleared(UPPER))
                .step("wool", live -> true);
        List<Site.Spawn> spawns = new ArrayList<>();
        for (int k = 0; k < 8; k++) {
            BlockPos at = around(Math.toRadians(22.5 + k * 45), 11, TOP_FULL);
            spawns.add(k % 2 == 0 ? ground(at.getX(), at.getY(), at.getZ()) : air(at.getX(), at.getY() + 6, at.getZ()));
        }
        site.fights.add(new Site.Fight(UPPER, box(x - 11, TOP_FULL, z - 12, x + 11, TOP_FULL + 3, z + 12), List.of("glass_top"), List.of("cage_" + ID, "off_" + ID), spawns, 20, 3, true, null,
                live -> HourglassSand.of(live).free()));
        EggTimerArena.build(site, UPPER, "top", new Vec3(cx, TOP, cz), 16, new Vec3(cx + 5, TOP_FULL, cz + 9));
        site.mapInsides.add(box(x - 15, WELL - 1, z - 15, x + 20, LOW_FULL + 7, z + 15));
        site.mapInsides.add(box(x - 17, TOP, z - 20, x + 17, CEILING, z + 17));
        // Whoever falls off the stair is put back on it: a band round the glass between the foot and the first step.
        for (int px = -26; px <= 24; px += 2) {
            double half = Math.abs(px) >= 17 && Math.abs(px + 1) >= 17 ? 0 : Math.sqrt(Math.max(0, 17.2 * 17.2 - Math.pow(Math.min(Math.abs(px), Math.abs(px + 1)), 2)));
            int h = (int) Math.ceil(half);
            site.pits.add(new AABB(x + px, LOW + 2, z + h + 1, x + px + 2, LOW + 6, z + 27));
            site.pits.add(new AABB(x + px, LOW + 2, z - 26, x + px + 2, LOW + 6, z - h));
        }
        HourglassSand.add(site, new HourglassSand.Plan(new BlockPos(x, LOW, z), box(x - 25, WELL - 2, z - 25, x + 25, CEILING, z + 25)));
        site.camera("glass_door", x + 40, GALLERY + 6, z + 14, x + 4, GALLERY + 14, z).camera("glass_well", x + 12, GALLERY + 4, z + 4, x - 2, GALLERY - 2, z - 6)
                .camera("glass_bay", x - 5, WELL + 6, z - 6, x + 1, WELL + 2, z + 14).camera("glass_low", x - 12, LOW + 8, z + 6, x + 4, LOW + 2, z - 4)
                .camera("glass_stair", x + 34, LOW_FULL + 8, z + 34, x, WAIST - 2, z + 4).camera("glass_waist", x - 20, WAIST + 3, z + 14, x - 2, WAIST + 6, z + 2)
                .camera("glass_top", x + 11, TOP_FULL + 6, z - 10, x - 3, TOP_FULL + 1, z + 6).camera("glass_wool", x + 4, TOP_FULL + 3, z + 12, x - 1, TOP_FULL + 2, z + 21)
                .camera("glass_down", x + 2, TOP_FULL + 4, z + 19, -55, 66, -35);
    }
}
