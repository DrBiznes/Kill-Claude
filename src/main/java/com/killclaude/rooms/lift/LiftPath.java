package com.killclaude.rooms.lift;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The loop a {@link Lift}'s rope makes, and where on it every chair is at a given time. Both sides work this out for
 * themselves from the game time, so moving chairs cost no network traffic. Immutable.
 *
 * <p>Chairs let go of the rope in a station, as on a real lift: they crawl round the wheel and catch the fast rope again
 * on the way out. That is only a speed that depends on the place, turned into a table of place by tick.
 */
public final class LiftPath {
    /** Blocks a tick on the line, in a station, and how fast it changes between them. */
    public static final double FAST = 0.85, SLOW = 0.15, GAIN = 0.055;
    /** Ticks between two chairs, about. */
    private static final int INTERVAL = 40;
    private static final double STEP = 0.5;
    /** How much a span hangs through, as a share of its length. */
    private static final double SAG = 0.022;
    /** Where people get on and off, measured along the rope from the middle of the wheel. */
    private static final double BOARD = 1, LEAVE = 1.5;

    public final Lift lift;
    private final Vec3[] points;
    /** Way along the loop at each point. One longer than {@link #points}: the last entry closes the loop. */
    private final double[] way;
    /** Way along the loop after each tick of a chair's round. The last entry is the whole loop. */
    private final double[] table;
    private final double highIn, highOut, lowIn;
    public final double length;
    public final int chairs;
    public final AABB bounds;

    public LiftPath(Lift lift) {
        this.lift = lift;
        Vec3 along = lift.along(), right = lift.right().scale(Lift.GAUGE);
        List<Vec3> up = new ArrayList<>();
        up.add(lift.low());
        up.add(lift.low().add(along.scale(Lift.STATION)));
        up.addAll(lift.supports());
        up.add(lift.high().subtract(along.scale(Lift.STATION)));
        up.add(lift.high());

        List<Vec3> loop = new ArrayList<>(line(up, right));
        int highInAt = loop.size() - 1;
        arc(loop, lift.high(), right, along.scale(Lift.GAUGE));
        int highOutAt = loop.size();
        List<Vec3> down = new ArrayList<>(up);
        java.util.Collections.reverse(down);
        loop.addAll(line(down, right.reverse()));
        int lowInAt = loop.size() - 1;
        arc(loop, lift.low(), right.reverse(), along.scale(-Lift.GAUGE));

        this.points = loop.toArray(Vec3[]::new);
        this.way = new double[points.length + 1];
        for (int i = 0; i < points.length; i++) way[i + 1] = way[i] + points[i].distanceTo(points[(i + 1) % points.length]);
        this.length = way[points.length];
        this.highIn = way[highInAt];
        this.highOut = way[highOutAt];
        this.lowIn = way[lowInAt];
        this.table = timetable();
        this.chairs = Math.max(2, Math.round((float) period() / INTERVAL));

        AABB box = new AABB(points[0], points[0]);
        for (Vec3 p : points) box = box.minmax(new AABB(p, p));
        this.bounds = box.inflate(1.5, 0, 1.5).expandTowards(0, 1.5, 0).expandTowards(0, -Lift.HANG - 1, 0);
    }

    /** One side of the line: straight past the stations, hanging through between the towers, with the bends taken off. */
    private static List<Vec3> line(List<Vec3> through, Vec3 side) {
        List<Vec3> out = new ArrayList<>();
        for (int i = 0; i + 1 < through.size(); i++) {
            Vec3 a = through.get(i).add(side), b = through.get(i + 1).add(side);
            boolean station = i == 0 || i == through.size() - 2;
            double far = a.distanceTo(b);
            int n = Math.max(1, (int) Math.round(far / STEP));
            for (int k = 0; k < n; k++) {
                double t = (double) k / n;
                out.add(a.lerp(b, t).subtract(0, station ? 0 : far * SAG * 4 * t * (1 - t), 0));
            }
        }
        out.add(through.get(through.size() - 1).add(side));
        for (int pass = 0; pass < 4; pass++) {
            List<Vec3> last = List.copyOf(out);
            for (int i = 1; i + 1 < out.size(); i++) out.set(i, last.get(i - 1).add(last.get(i).scale(2)).add(last.get(i + 1)).scale(0.25));
        }
        return out;
    }

    /** Half way round a wheel, without its two ends. */
    private static void arc(List<Vec3> out, Vec3 middle, Vec3 from, Vec3 over) {
        int n = (int) Math.round(Math.PI * Lift.GAUGE / (STEP / 2));
        for (int i = 1; i < n; i++) {
            double a = Math.PI * i / n;
            out.add(middle.add(from.scale(Math.cos(a))).add(over.scale(Math.sin(a))));
        }
    }

    private double[] timetable() {
        double[] out = new double[256];
        int n = 0;
        double at = 0;
        while (at < length) {
            if (n + 2 > out.length) out = Arrays.copyOf(out, out.length * 2);
            out[n++] = at;
            at += speed(at);
        }
        out[n] = length;
        return Arrays.copyOf(out, n + 1);
    }

    private double speed(double at) {
        double outside = Math.min(gap(at, highIn - 3, highOut + 2.5), gap(at, lowIn - 3, length + 2.5));
        return Math.min(FAST, Math.sqrt(SLOW * SLOW + 2 * GAIN * outside));
    }

    /** How far {@code at} is from the stretch, either way round the loop. */
    private double gap(double at, double from, double to) {
        double in = Mth.positiveModulo(at - from, length), size = to - from;
        return in <= size ? 0 : Math.min(in - size, length - in);
    }

    // ---- Chairs in time -------------------------------------------------------------------------

    /** Ticks a chair takes for one round. */
    public int period() {
        return table.length - 1;
    }

    /** How far round the loop a chair is. */
    public double chairAt(int chair, double time) {
        double t = Mth.positiveModulo(time + (double) chair * period() / chairs, period());
        int i = Math.min((int) t, table.length - 2);
        return Mth.lerp(t - i, table[i], table[i + 1]);
    }

    /** Whether a chair that went from one place to the next came past a spot where riders get off. */
    public boolean leaves(double from, double to) {
        return from < highIn - LEAVE && to >= highIn - LEAVE || from < lowIn - LEAVE && to >= lowIn - LEAVE;
    }

    // ---- Places ---------------------------------------------------------------------------------

    /** A point of the rope. */
    public Vec3 at(double along) {
        double s = Mth.positiveModulo(along, length);
        int i = index(s);
        return points[i].lerp(points[(i + 1) % points.length], (s - way[i]) / (way[i + 1] - way[i]));
    }

    /** Which way the rope runs there. */
    public Vec3 direction(double along) {
        return at(along + 0.3).subtract(at(along - 0.3)).normalize();
    }

    /** The middle of the seat of a chair that hangs there. */
    public Vec3 seat(double along) {
        return at(along).subtract(0, Lift.HANG, 0);
    }

    private int index(double s) {
        int i = Arrays.binarySearch(way, s);
        return Math.min(i < 0 ? -i - 2 : i, points.length - 1);
    }

    /** The rope's points, in order; the loop closes from the last to the first. */
    public List<Vec3> points() {
        return Arrays.asList(points);
    }

    /** Where to stand to be picked up: feet, on the floor. */
    public Vec3 boarding(boolean high) {
        return at(high ? highOut + BOARD : BOARD).subtract(0, Lift.ROPE, 0);
    }

    /** Where a rider is put down: feet, on the floor, beside the chair's way. */
    public Vec3 landing(boolean high) {
        Vec3 out = lift.right().scale(high ? 1.6 : -1.6);
        return at((high ? highIn : lowIn) - LEAVE).add(out).subtract(0, Lift.ROPE, 0);
    }

    /** Whether the station a chair comes to next is the upper one. */
    public boolean goesUp(double along) {
        return Mth.positiveModulo(along, length) < highIn;
    }
}
