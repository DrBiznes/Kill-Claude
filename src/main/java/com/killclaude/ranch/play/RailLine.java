package com.killclaude.ranch.play;

import com.killclaude.rooms.content.hub.HubRanch;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Where the little railway's rails lie and where its cars are (docs/RANCH.md §4), in level coordinates. All of it follows from the level that
 * stands there and the game's time alone, so the server and every client work out the same train and nothing has to be sent. The train goes
 * clockwise, seen from above, and stops once a round.
 */
public final class RailLine {
    /**
     * One car of a train.
     *
     * @param feet  the middle of its wheels, on the rails
     * @param yaw   where its nose points, as an entity's
     * @param speed in blocks a tick
     */
    public record Car(Vec3 feet, float yaw, double speed) {}

    /** How long the train stands at the platform, and how long it takes to be at its full speed, in ticks. */
    public static final int STANDS = 120, GATHERS = 50;
    /** How high a rail is over the ground, and from the middle of one car to the next. */
    public static final double RAIL = 0.125, CAR = 1.75;

    private static final int CX = (int) Math.floor(HubRanch.MIDDLE.x), CZ = (int) Math.floor(HubRanch.MIDDLE.z), F = (int) HubRanch.MIDDLE.y;
    /** The oval of level 1, and the ring round the meadow of levels 2 and 3. */
    private static final RailLine OVAL = new RailLine(oval(), 0.16, 1, new Vec3(CX - 4.5, F, CZ + 15.5)), RING = new RailLine(ring(), 0.24, 3, new Vec3(CX - 1.5, F, CZ + 20.5)),
            LONG = new RailLine(ring(), 0.26, 4, new Vec3(CX - 2.5, F, CZ + 20.5));

    private final List<BlockPos> cells;
    /** The corners of the way: the middle of the edge between each two cells. */
    private final List<Vec3> bends = new ArrayList<>();
    /** How far along the way each of them is. */
    private final double[] far;
    private final double length, speed, start;
    private final int cars, round;

    private RailLine(List<BlockPos> cells, double speed, int cars, Vec3 stop) {
        this.cells = List.copyOf(cells);
        this.speed = speed;
        this.cars = cars;
        for (int i = 0; i < cells.size(); i++) bends.add(Vec3.atBottomCenterOf(cells.get(i)).lerp(Vec3.atBottomCenterOf(cells.get((i + 1) % cells.size())), 0.5).add(0, RAIL, 0));
        far = new double[cells.size() + 1];
        for (int i = 0; i < cells.size(); i++) far[i + 1] = far[i] + bends.get(i).distanceTo(bends.get((i + 1) % cells.size()));
        length = far[cells.size()];
        double best = 0, near = Double.MAX_VALUE;
        for (double s = 0; s < length; s += 0.05) {
            double d = raw(s).distanceToSqr(stop);
            if (d >= near) continue;
            near = d;
            best = s;
        }
        start = best;
        // It gathers way and slows down over the same distance.
        round = STANDS + 2 * GATHERS + (int) Math.ceil((length - speed * GATHERS) / speed);
    }

    /** The one at that level, or null while there is none. */
    public static @org.jetbrains.annotations.Nullable RailLine of(int level) {
        return level <= 0 ? null : level == 1 ? OVAL : level == 2 ? RING : LONG;
    }

    /** Every block with a rail on it, one after the other the way the train goes. The last one joins the first. */
    public List<BlockPos> cells() {
        return cells;
    }

    public int cars() {
        return cars;
    }

    /** Ticks for one round, with the stop. */
    public int round() {
        return round;
    }

    public double length() {
        return length;
    }

    /**
     * @param number 0 is the first
     * @param time   {@code Level.getGameTime}, with the partial tick on a client
     */
    public Car car(int number, double time) {
        double t = ((time % round) + round) % round;
        double s = start + gone(t) - number * CAR;
        Vec3 nose = smooth(s + 0.45), tail = smooth(s - 0.45), way = nose.subtract(tail);
        return new Car(nose.lerp(tail, 0.5), (float) Math.toDegrees(Math.atan2(-way.x, way.z)), gone(t + 0.5) - gone(t - 0.5));
    }

    /** Whether it stands at the platform then. */
    public boolean stands(double time) {
        return ((time % round) + round) % round <= STANDS;
    }

    /** That far along the way from where the first car stops. */
    public Vec3 at(double along) {
        return smooth(start + along);
    }

    /** How far the first car has come this round, at this many ticks into it. */
    private double gone(double t) {
        double runs = round - STANDS, gather = GATHERS, top = length / (runs - gather);
        t = Mth.clamp(t - STANDS, 0, runs);
        if (t < gather) return top * t * t / (2 * gather);
        if (t > runs - gather) return length - top * (runs - t) * (runs - t) / (2 * gather);
        return top * (t - gather / 2);
    }

    /** Its corners rounded off. */
    private Vec3 smooth(double s) {
        Vec3 sum = Vec3.ZERO;
        for (int i = -2; i <= 2; i++) sum = sum.add(raw(s + i * 0.35));
        return sum.scale(0.2);
    }

    private Vec3 raw(double s) {
        s = ((s % length) + length) % length;
        int from = 0, to = cells.size();
        while (to - from > 1) {
            int half = (from + to) / 2;
            if (far[half] <= s) from = half;
            else to = half;
        }
        return bends.get(from).lerp(bends.get((from + 1) % cells.size()), (s - far[from]) / (far[from + 1] - far[from]));
    }

    private static BlockPos cell(int dx, int dz) {
        return new BlockPos(CX + dx, F, CZ + dz);
    }

    private static List<BlockPos> oval() {
        List<BlockPos> out = new ArrayList<>();
        for (int x = -9; x <= 9; x++) out.add(cell(x, 15));
        for (int z = 16; z <= 19; z++) out.add(cell(9, z));
        for (int x = 8; x >= -9; x--) out.add(cell(x, 19));
        for (int z = 18; z >= 16; z--) out.add(cell(-9, z));
        return out;
    }

    /** Eight sides. The slanted ones are stairs of curved rails, which the train takes in a straight line. */
    private static List<BlockPos> ring() {
        List<BlockPos> out = new ArrayList<>();
        for (int x = -7; x <= 7; x++) out.add(cell(x, -20));
        for (int x = 8, z = -20; x < 16; x++, z++) {
            out.add(cell(x, z));
            out.add(cell(x, z + 1));
        }
        for (int z = -12; z <= 12; z++) out.add(cell(16, z));
        for (int x = 15, z = 12; x >= 8; x--, z++) {
            out.add(cell(x, z));
            out.add(cell(x, z + 1));
        }
        for (int x = 7; x >= -7; x--) out.add(cell(x, 20));
        for (int x = -8, z = 20; x > -20; x--, z--) {
            out.add(cell(x, z));
            out.add(cell(x, z - 1));
        }
        for (int z = 8; z >= -8; z--) out.add(cell(-20, z));
        for (int x = -19, z = -8; x <= -8; x++, z--) {
            out.add(cell(x, z));
            out.add(cell(x, z - 1));
        }
        return out;
    }
}
