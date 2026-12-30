package com.killclaude.rooms.content.sandbox;

import com.killclaude.physics.turtle.Stop;
import com.killclaude.physics.turtle.Turtle;
import com.killclaude.physics.yacht.Rut;
import com.killclaude.rooms.level.Plot;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Noise;
import com.killclaude.rooms.sculpt.Sculpt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Where the sand turtle crawls, and the only class that knows (docs/layers/sandbox/TURTLE.md): its way, its stops, the ground under it
 * and the hill it sleeps in. To lead it somewhere else, change {@link #line} and {@link #STOPS}: everything else follows from {@link #WAY}.
 *
 * <p>What has to stay true:
 * <ul>
 * <li>The line is closed and starts at its bed. There it is in the middle of a block, at a whole height, and goes straight south,
 * east, north or west for 4 blocks each way. It is level under the whole hill.
 * <li>Its height is that of the sand, the top of the blocks. The way is level at every stop.
 * <li>Nothing stands within 15 blocks of the line, or within 21 to the right of a stop, up to 14 blocks high.
 * </ul>
 */
public final class TurtleWay {
    private TurtleWay() {}

    /** The stop where it sleeps. It is always the first: the line begins there. */
    public static final int BED = 0;
    /** The stop at the seat in the north-east corner, which has its own bell on the board ({@link Seat}). */
    public static final int SEAT = 2;
    /** Top of the sand at its bed and on most of its round. */
    private static final double SAND = Sandbox.BEACH + 5;
    /** How much higher the sand is at the seat. */
    private static final double CLIMB = 6;
    /** Behind the castle, west of the road to the north door. */
    private static final double BED_X = -27.5, BED_Z = -81.5;

    /**
     * Its round as straights and bends, {length, curvature (positive: left)}: east past the wide spot (a left and a right round the
     * back of it, so that it keeps clear), a big left bend in the north-east, west along the boards behind the north door, a big left
     * bend well short of the hourglass, and back to the bed.
     */
    private static final double[][] PIECES = {
            {73.09, 0},
            {25 * Math.toRadians(30), 1 / 25.0},
            {3.28, 0},
            {42.14 * Math.toRadians(55.18), -1 / 42.14},
            {22.5 * Math.toRadians(205.18), 1 / 22.5},
            {161.5, 0},
            {24.75 * Math.PI, 1 / 24.75},
            {24.5, 0}};
    private static final double LENGTH = Arrays.stream(PIECES).mapToDouble(p -> p[0]).sum();
    /** How far along the way the seat is: where the north-east bend looks straight into the corner. */
    private static final double SEAT_AT = PIECES[0][0] + PIECES[1][0] + PIECES[2][0] + PIECES[3][0] + 22.5 * Math.toRadians(135 + 25.18);
    /** Where the climb begins and ends, and the same for the way down. Gentle: 0.1 at the steepest. */
    private static final double UP = 72, TOPPED = SEAT_AT - 14, DOWN = SEAT_AT + 14, LOW = DOWN + 90;
    /** Where it stops: at its bed, east of the bed before the climb, at the seat, and in the middle of the west bend. */
    private static final double[] STOPS = {0, 30 - BED_X, SEAT_AT,
            PIECES[0][0] + PIECES[1][0] + PIECES[2][0] + PIECES[3][0] + PIECES[4][0] + PIECES[5][0] + 24.75 * Math.PI / 2};
    /** How far the land beside its way is shaped by it: where it is level with the beach, and where it has climbed. */
    private static final int SHOULDER = 22, LONG_SHOULDER = 44;

    /** In the level's own coordinates. */
    public static final Rut WAY = new Rut(line(), Arrays.stream(STOPS).map(s -> s / LENGTH).toArray());
    /** How high the sand is in every column it passes over, at its bed and round its bells. */
    private static final Map<Long, Double> FLOOR = floor();
    /** The same with the land beside it: {height, how far it is from the nearest of those}. */
    private static final Map<Long, double[]> BANKS = banks();

    /** Height of the sand so far along the way. */
    private static double sand(double s) {
        return SAND + CLIMB * (Noise.step(UP, TOPPED, s) - Noise.step(DOWN, LOW, s));
    }

    private static List<Vec3> line() {
        List<Vec3> out = new ArrayList<>();
        double x = BED_X, z = BED_Z, heading = 0, from = 0;
        for (int i = 0; i < PIECES.length; i++) {
            double length = PIECES[i][0], curve = PIECES[i][1];
            int n = (int) Math.ceil(length * 2);
            double step = length / n;
            for (int k = 0; k < n; k++) {
                // The last straight goes exactly along the bed's line.
                out.add(new Vec3(x, sand(from + k * step), i == PIECES.length - 1 ? BED_Z : z));
                double next = heading + curve * step, middle = (heading + next) / 2;
                double chord = curve == 0 ? step : 2 / curve * Math.sin(curve * step / 2);
                x += chord * Math.cos(middle);
                z -= chord * Math.sin(middle);
                heading = next;
            }
            from += length;
        }
        return out;
    }

    private static Map<Long, Double> floor() {
        Map<Long, Double> out = Turtle.floor(WAY);
        for (int i = 0; i < STOPS.length; i++) if (i != SEAT) Stop.floor(WAY, i).forEach(out::putIfAbsent);
        // Under all of its hill, also where its way has turned off already.
        double s = WAY.landing(BED);
        Vec3 bed = WAY.at(s), right = WAY.right(s), ahead = new Vec3(right.z, 0, -right.x);
        for (int u = -17; u <= 21; u++) for (int w = -16; w <= 16; w++) {
            Vec3 at = bed.add(ahead.scale(u)).add(right.scale(w));
            out.put(Rut.column(Mth.floor(at.x), Mth.floor(at.z)), bed.y);
        }
        // A building spot keeps its own ground. Under the edge of the seat the sand is level too: its flippers pass there.
        out.keySet().removeIf(column -> {
            int x = (int) (column >> 32), z = (int) (long) column;
            return onSpot("tall_spot", x, z) || onSpot("wide_spot", x, z);
        });
        return out;
    }

    private static boolean onSpot(String id, int x, int z) {
        Plot spot = Sandbox.plot(id);
        return Math.hypot(x - spot.x(), z - spot.z()) <= spot.radius() + 0.5;
    }

    private static Map<Long, double[]> banks() {
        Map<Long, double[]> out = new HashMap<>();
        // Every column learns which column of the floor is nearest, straight across, from its neighbours.
        PriorityQueue<double[]> open = new PriorityQueue<>(Comparator.comparingDouble(e -> e[0]));
        FLOOR.forEach((column, y) -> open.add(new double[] {0, column >> 32, (int) (long) column, column >> 32, (int) (long) column, y}));
        while (!open.isEmpty()) {
            double[] at = open.poll();
            if (out.putIfAbsent(Rut.column((int) at[1], (int) at[2]), new double[] {at[5], at[0]}) != null) continue;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                int x = (int) at[1] + dx, z = (int) at[2] + dz;
                double far = Math.hypot(x - at[3], z - at[4]);
                if (far <= LONG_SHOULDER && !out.containsKey(Rut.column(x, z))) open.add(new double[] {far, x, z, at[3], at[4], at[5]});
            }
        }
        return out;
    }

    // ---- For the land

    /**
     * How high the ground is here with its way in it, for {@code Land.reshape}: {@code height} is what it would be. Right by the way
     * the sand stands a step or two over the track, as if the turtle had worn its way through the dunes. Where the land is lower the
     * track runs on a low bank, and where it climbs, on the back of a long dune that falls away at one in three.
     */
    static double ground(int x, int z, double height) {
        double[] bank = BANKS.get(Rut.column(x, z));
        if (bank == null) return height;
        double lane = bank[0] - 1, out = bank[1], climbed = Mth.clamp((bank[0] - SAND) / CLIMB, 0, 1);
        if (out == 0) return lane;
        if (out > SHOULDER && climbed == 0) return height;
        return Math.max(lane - Mth.lerp(climbed, 0.85, 0.3) * out, Math.min(lane + 0.8 * out, height));
    }

    /** Whether the turtle passes over this column, flippers and all. */
    static boolean over(int x, int z) {
        return FLOOR.containsKey(Rut.column(x, z));
    }

    /** Whether nothing may grow or stand here. */
    static boolean near(int x, int z) {
        double[] bank = BANKS.get(Rut.column(x, z));
        return bank != null && bank[1] <= 2;
    }

    /** Loose sand to the half block, clear above, the drag mark its belly leaves and the furrows its flippers dig. */
    static void bed(Sculpt s) {
        Map<Long, Double> middle = WAY.floor(6.0, 6.0, 0, 0), inner = WAY.floor(4.6, 4.6, 0, 0);
        Vec3 bed = WAY.at(WAY.landing(BED));
        FLOOR.forEach((column, y) -> {
            int x = (int) (column >> 32), z = (int) (long) column;
            // A hair of slope doesn't take half a block away.
            int full = Mth.floor(y + 0.09);
            s.box(x, full - 3, z, x, full - 2, z, Blocks.SMOOTH_SANDSTONE);
            s.set(x, full - 1, z, Blocks.SAND);
            s.clear(x, full, z, x, full + 14, z);
            boolean half = y + 0.09 - full >= 0.5;
            // The hill it sleeps in needs the ground level under it.
            boolean dragged = middle.containsKey(column) && Math.hypot(x + 0.5 - bed.x, z + 0.5 - bed.z) > 24;
            if (dragged) {
                // Half a block lower, packed smooth where the belly went over it, with a darker damp edge to either side.
                // In broken stretches: it is a mark in sand, not a kerb.
                boolean edge = !inner.containsKey(column) && Noise.at(441, x / 4.0, 0, z / 4.0) > 0.47;
                s.set(x, full - 1, z, half ? edge ? Blocks.BIRCH_PLANKS : Blocks.SMOOTH_SANDSTONE : edge ? Blocks.BIRCH_SLAB : Blocks.SMOOTH_SANDSTONE_SLAB);
            } else if (half) {
                s.set(x, full, z, Blocks.SMOOTH_SANDSTONE_SLAB);
            }
        });
        // A thin line in the middle, where its tail drags.
        for (double at = 24; at < WAY.length() - 24; at += 0.7) {
            if (at % 10 > 6) continue;
            Vec3 p = WAY.at(at);
            mark(s, Mth.floor(p.x), Mth.floor(p.z), Blocks.BIRCH_SLAB);
        }
        // It heaves itself on by about ten blocks at a time, and each stroke of a pair of flippers leaves a deep curved furrow, further
        // back the further out.
        for (int side = -1; side <= 1; side += 2) for (double at = side > 0 ? 5 : 0; at < WAY.length(); at += 10) {
            // No two strokes quite alike.
            double reach = 11.5 + 2 * Noise.at(442, at / 7.0, side, 0);
            for (double out = 7.5; out <= reach; out += 0.3) {
                for (double wide = 0; wide <= 1.4; wide += 0.7) {
                    Vec3 p = WAY.at(at + 2.5 - wide - (out - 7.5) * 0.75).add(WAY.right(at).scale(out * side));
                    mark(s, Mth.floor(p.x), Mth.floor(p.z), Blocks.BIRCH_SLAB);
                }
            }
        }
    }

    /** A mark on the top of the floor's sand. */
    private static void mark(Sculpt s, int x, int z, Block with) {
        Double y = FLOOR.get(Rut.column(x, z));
        if (y == null) return;
        int full = Mth.floor(y + 0.09);
        if (s.v.isAir(x, full, z)) s.set(x, full - 1, z, with);
    }

    // ---- For the level

    /** The stops, where a visit begins, and pictures of it. */
    static void build(Site site, Sculpt s) {
        for (int i = 0; i < STOPS.length; i++) if (i != SEAT) Stop.build(WAY, i, (pos, state) -> s.set(pos.getX(), pos.getY(), pos.getZ(), state));
        BlockPos bell = Seat.bell();
        s.set(bell.getX(), bell.getY(), bell.getZ(), Blocks.BELL.defaultBlockState());
        // On the boards by its bed, looking at the hill.
        Vec3 stand = Stop.beside(WAY, BED, 0, 19.5), bed = WAY.at(WAY.landing(BED));
        site.arrival("turtle", stand.x, stand.y, stand.z, (float) Math.toDegrees(Math.atan2(stand.x - bed.x, bed.z - stand.z)));
        Vec3 eye = Stop.beside(WAY, BED, -20, 24);
        site.camera("turtle_hill", eye.x, eye.y + 12, eye.z, bed.x, bed.y + 3, bed.z);
        site.camera("turtle_way", -72, SAND + 40, -140, -8, SAND, -95);
        Vec3 far = Stop.beside(WAY, 1, -12, 30), stop = WAY.at(WAY.landing(1));
        site.camera("turtle_stop", far.x, far.y + 9, far.z, stop.x, stop.y, stop.z);
        site.camera("turtle_above", 25, SAND + 185, -100, 25, SAND, -104);
        site.camera("north_above", 0, SAND + 210, -20, 0, SAND, -105);
        site.camera("climb", 20, SAND + 28, -130, 108, SAND + 4, -90);
        site.camera("turtle_west", -36, SAND + 48, -40, -70, SAND, -112);
    }

    /** Where the bell of a stop is. The seat's is on the board, the rest beside the way. */
    public static BlockPos bell(int stop) {
        return stop == SEAT ? Seat.bell() : Stop.bell(WAY, stop);
    }

    /**
     * The hill with the turtle in it, over whatever is there by now: call it last. From then on the run's big chest is the one on its
     * shell, and {@link TurtleRun} has it wake and crawl.
     */
    static void hill(Site site, Sculpt s) {
        Map<BlockPos, BlockState> under = new HashMap<>();
        BlockPos sign = Turtle.hill(WAY, at -> s.v.at(at.getX(), at.getY(), at.getZ()), (pos, state) -> {
            under.putIfAbsent(pos.immutable(), s.v.at(pos.getX(), pos.getY(), pos.getZ()));
            s.set(pos.getX(), pos.getY(), pos.getZ(), state);
        });
        int x = sign.getX(), y = sign.getY(), z = sign.getZ();
        BlockState board = s.v.at(x, y, z);
        s.sign(x, y, z, Direction.NORTH, "killclaude.sign.sandbox.hill", 3);
        CompoundTag words = s.v.blockEntities().get(sign.asLong());
        s.v.set(x, y, z, board);
        s.v.blockEntity(x, y, z, words);
        // What was asked for, and what Claude said: the only word that this hill is more than a hill.
        s.chat(x + 2, y, z, "killclaude.sign.sandbox.turtle");
        // On the cross. Until it wakes that is only where the chest will be.
        site.bigChest = BlockPos.containing(Turtle.cross(WAY));
        site.bigChestComes = true;
        TurtleRun.wire(site, at -> under.getOrDefault(at, site.authored(at)));
    }
}
