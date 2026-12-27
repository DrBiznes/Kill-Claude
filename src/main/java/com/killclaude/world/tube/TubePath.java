package com.killclaude.world.tube;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The middle of the pipe along one way through a {@link TubeNet}, and how far along it a rider is after some ticks. Both
 * sides work this out for themselves. Immutable.
 */
public final class TubePath {
    /** Blocks a tick: at a station, through a glass ball, in the open. */
    public static final double SLOW = 0.12, TURN = 0.75, FAST = 1.5;
    /** How fast the speed changes, in blocks a tick, a tick. */
    private static final double GAIN = 0.06;
    /** Above a station's floor, where a ride starts and ends: the middle of somebody standing there. */
    static final double START = 1.2;
    /** How early a bend in the open begins, at most. */
    private static final double SWING = 14;
    private static final double STEP = 0.4;

    private final Vec3[] points;
    private final double[] way;
    public final double length;
    /** How far along each ball on the way is, the first and the last included. */
    private final double[] balls;
    /** Way after each tick. Empty for a pipe nobody rides. */
    private final double[] table;

    private TubePath(List<Vec3> corners, List<Double> cuts, List<Integer> ballAt, boolean ridden) {
        List<Vec3> out = new ArrayList<>();
        out.add(corners.get(0));
        int[] middle = new int[corners.size()];
        for (int i = 1; i + 1 < corners.size(); i++) {
            Vec3 v = corners.get(i);
            double cut = cuts.get(i);
            Vec3 in = v.add(corners.get(i - 1).subtract(v).normalize().scale(cut)), on = v.add(corners.get(i + 1).subtract(v).normalize().scale(cut));
            straight(out, in);
            int n = Math.max(4, (int) Math.ceil(cut * 2 / STEP));
            for (int k = 1; k <= n; k++) {
                double t = (double) k / n;
                out.add(in.lerp(v, t).lerp(v.lerp(on, t), t));
                if (k == n / 2) middle[i] = out.size() - 1;
            }
        }
        straight(out, corners.get(corners.size() - 1));
        points = out.toArray(Vec3[]::new);
        way = new double[points.length];
        for (int i = 1; i < points.length; i++) way[i] = way[i - 1] + points[i].distanceTo(points[i - 1]);
        length = way[points.length - 1];
        balls = ballAt.stream().mapToDouble(i -> way[middle[i]]).toArray();
        table = ridden ? timetable() : new double[0];
    }

    private static void straight(List<Vec3> out, Vec3 to) {
        Vec3 from = out.get(out.size() - 1);
        double far = from.distanceTo(to);
        int n = (int) Math.ceil(far / STEP);
        for (int k = 1; k <= n; k++) out.add(from.lerp(to, (double) k / n));
    }

    /** A ride past these stops, from the floor of the first to the floor of the last. */
    public static TubePath ride(TubeNet net, List<Integer> stops) {
        List<Vec3> corners = new ArrayList<>();
        List<Double> cuts = new ArrayList<>();
        List<Integer> balls = new ArrayList<>();
        TubeNet.Stop first = net.stops().get(stops.get(0)), last = net.stops().get(stops.get(stops.size() - 1));
        corners.add(first.feet().add(0, START, 0));
        cuts.add(0.0);
        for (int i = 0; i < stops.size(); i++) {
            if (i > 0) bends(corners, cuts, net, stops.get(i - 1), stops.get(i));
            balls.add(corners.size());
            corners.add(net.stops().get(stops.get(i)).junction());
            cuts.add(TubeNet.BALL);
        }
        corners.add(last.feet().add(0, START, 0));
        cuts.add(0.0);
        return new TubePath(corners, cuts, balls, true);
    }

    /** The pipe of one line, from ball to ball. */
    public static TubePath pipe(TubeNet net, TubeNet.Line line) {
        List<Vec3> corners = new ArrayList<>(List.of(net.stops().get(line.from()).junction()));
        List<Double> cuts = new ArrayList<>(List.of(0.0));
        bends(corners, cuts, net, line.from(), line.to());
        corners.add(net.stops().get(line.to()).junction());
        cuts.add(0.0);
        return new TubePath(corners, cuts, List.of(), false);
    }

    /** The pipe of a chute, from the ball to its open end. */
    public static TubePath chute(TubeNet net, TubeNet.Chute chute) {
        List<Vec3> corners = new ArrayList<>(List.of(net.stops().get(chute.from()).junction()));
        corners.addAll(chute.bends());
        corners.add(chute.end());
        List<Double> cuts = new ArrayList<>(List.of(0.0));
        for (int i = 1; i + 1 < corners.size(); i++) cuts.add(0.45 * Math.min(corners.get(i).distanceTo(corners.get(i - 1)), corners.get(i).distanceTo(corners.get(i + 1))));
        cuts.add(0.0);
        return new TubePath(corners, cuts, List.of(), false);
    }

    private static void bends(List<Vec3> corners, List<Double> cuts, TubeNet net, int from, int to) {
        List<Vec3> bends = net.bends(from, to);
        for (int i = 0; i < bends.size(); i++) {
            Vec3 at = bends.get(i), before = i == 0 ? net.stops().get(from).junction() : bends.get(i - 1),
                    after = i + 1 == bends.size() ? net.stops().get(to).junction() : bends.get(i + 1);
            corners.add(at);
            cuts.add(Math.min(SWING, 0.45 * Math.min(at.distanceTo(before), at.distanceTo(after))));
        }
    }

    private double speed(double at) {
        double v = Math.min(FAST, brake(SLOW, Math.min(at, length - at)));
        for (double ball : balls) v = Math.min(v, brake(TURN, Math.max(0, Math.abs(at - ball) - TubeNet.BALL)));
        return v;
    }

    private static double brake(double to, double far) {
        return Math.sqrt(to * to + 2 * GAIN * far);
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

    // ---- In time --------------------------------------------------------------------------------

    /** Ticks for the whole ride. */
    public int ticks() {
        return table.length - 1;
    }

    /** How far a rider is, {@code time} ticks after the start. */
    public double after(double time) {
        double t = Mth.clamp(time, 0, ticks());
        int i = Math.min((int) t, table.length - 2);
        return Mth.lerp(t - i, table[i], table[i + 1]);
    }

    /** The other way round: when a rider is there. */
    public double when(double at) {
        int i = Arrays.binarySearch(table, at);
        if (i >= 0) return i;
        i = Mth.clamp(-i - 2, 0, table.length - 2);
        return i + (at - table[i]) / (table[i + 1] - table[i]);
    }

    /** Which stop of the route a rider can still get out at, as its place in the route. The last if it is too late for any other. */
    public int nextStop(double at) {
        for (int i = 1; i < balls.length; i++) if (at < balls[i] - TubeNet.BALL - 1) return i;
        return balls.length - 1;
    }

    // ---- Places ---------------------------------------------------------------------------------

    public Vec3 at(double along) {
        double s = Mth.clamp(along, 0, length);
        int i = Arrays.binarySearch(way, s);
        i = Mth.clamp(i < 0 ? -i - 2 : i, 0, points.length - 2);
        return points[i].lerp(points[i + 1], (s - way[i]) / (way[i + 1] - way[i]));
    }

    public Vec3 direction(double along) {
        return at(along + 0.3).subtract(at(along - 0.3)).normalize();
    }
}
