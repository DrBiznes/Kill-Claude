package com.killclaude.rooms.content.frontier.built.derby;

import com.killclaude.rooms.content.frontier.Rocks;
import java.util.ArrayList;
import java.util.List;

/**
 * The line a heat is ridden along, on the ground: how far along it somebody is, and what Odds-On does where. Pure geometry, so
 * that a course can be measured and checked without a game.
 */
public final class Course {
    /** What Odds-On does on a stretch of it. */
    public enum Stretch { PLAIN, SLOW, ROCKET, BALES }

    /** How far to either side of the line still counts as riding it. A fence is wider than this, so nobody goes round one. */
    static final double HALF = 4.5, SLACK = 2;

    private final List<double[]> points = new ArrayList<>();
    private final List<Stretch> kinds = new ArrayList<>();
    private double[] lengths;
    private Stretch now = Stretch.PLAIN;
    /** Where the line crosses itself, if it does: {x, z, how far along the first time, how far along the second}. */
    private double[] crossing;

    public double[] crossing() {
        return crossing;
    }

    /** How far along the line is nearest to (x, z), looking only between {@code from} and {@code to} along it. */
    private double nearest(double x, double z, double from, double to) {
        double best = Double.MAX_VALUE, found = from;
        for (double s = from; s <= to; s += 0.25) {
            double[] at = at(s);
            double d = Math.hypot(at[0] - x, at[1] - z);
            if (d < best) {
                best = d;
                found = s;
            }
        }
        return found;
    }

    /** From here on, this is what he does. */
    Course on(Stretch kind) {
        now = kind;
        return this;
    }

    Course to(double x, double z) {
        if (!points.isEmpty()) {
            double[] last = points.getLast();
            if (Math.hypot(x - last[0], z - last[1]) < 0.01) return this;
            kinds.add(now);
        }
        points.add(new double[] {x, z});
        lengths = null;
        return this;
    }

    /** Half a turn round (cx, cz) at radius r, from this angle, clockwise seen from above when {@code turn} is positive. */
    Course bend(double cx, double cz, double r, double from, double turn) {
        int steps = (int) Math.ceil(Math.abs(turn) / (Math.PI / 24));
        for (int i = 0; i <= steps; i++) {
            double a = from + turn * i / steps;
            to(cx + Math.cos(a) * r, cz + Math.sin(a) * r);
        }
        return this;
    }

    private double[] lengths() {
        if (lengths == null) {
            lengths = new double[points.size()];
            for (int i = 1; i < lengths.length; i++) lengths[i] = lengths[i - 1] + Math.hypot(points.get(i)[0] - points.get(i - 1)[0], points.get(i)[1] - points.get(i - 1)[1]);
        }
        return lengths;
    }

    public double length() {
        return lengths()[points.size() - 1];
    }

    private int segment(double s) {
        double[] at = lengths();
        int lo = 0, hi = at.length - 2;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (at[mid] <= s) lo = mid;
            else hi = mid - 1;
        }
        return lo;
    }

    /** {x, z, heading x, heading z} this far along. */
    public double[] at(double s) {
        s = Math.max(0, Math.min(length(), s));
        int i = segment(s);
        double[] a = points.get(i), b = points.get(i + 1);
        double len = lengths()[i + 1] - lengths()[i], t = (s - lengths()[i]) / len;
        return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, (b[0] - a[0]) / len, (b[1] - a[1]) / len};
    }

    public Stretch kind(double s) {
        return kinds.get(segment(Math.max(0, Math.min(length() - 0.001, s))));
    }

    /**
     * Where somebody at (x, z) is on the line, who was at {@code s} a moment ago. Only forwards, only a short way at a time, and only
     * from on or beside the line: a short cut gains nothing, and where a course crosses itself nobody skips to the later part.
     */
    public double follow(double s, double x, double z) {
        double[] at = lengths();
        double best = HALF + SLACK, found = s;
        for (int i = segment(Math.max(0, s - 4)); i < points.size() - 1 && at[i] <= s + 24; i++) {
            double[] a = points.get(i), b = points.get(i + 1);
            double len = at[i + 1] - at[i], t = Math.max(0, Math.min(1, ((x - a[0]) * (b[0] - a[0]) + (z - a[1]) * (b[1] - a[1])) / (len * len)));
            double d = Math.hypot(x - a[0] - (b[0] - a[0]) * t, z - a[1] - (b[1] - a[1]) * t);
            if (d < best) {
                best = d;
                found = at[i] + len * t;
            }
        }
        return Math.max(s, found);
    }

    // ---- The three heats (README §5b) ------------------------------------------------------------

    private static final double R = Ranch.BEND, MID = Ranch.MID_Z, W = Ranch.WEST, E = Ranch.EAST, SOUTH = MID + R, NORTH = MID - R;

    /** From the line east, round the east bend and along the north straight to x. */
    private static Course firstHalf(Course c, double x, Stretch straights) {
        return c.on(straights).to(Ranch.LINE_X, SOUTH).to(E, SOUTH).on(Stretch.SLOW).bend(E, MID, R, Math.PI / 2, -Math.PI).on(straights).to(x, NORTH);
    }

    /** Twice round the oval. His rocket fires on both straights. */
    public static Course twiceRound() {
        Course c = new Course();
        for (int lap = 0; lap < 2; lap++) {
            firstHalf(c, W, Stretch.ROCKET).on(Stretch.SLOW).bend(W, MID, R, -Math.PI / 2, -Math.PI).on(Stretch.ROCKET).to(Ranch.LINE_X, SOUTH);
        }
        return c;
    }

    /** Where the steeplechase leaves the track for the infield, and the infield for the gate. */
    static final int INFIELD_X = 138, GATE_X = 86, BARN_Z = 110;
    /**
     * Its fences, each across the way: {x, z, 1 if it runs east to west}. A horse at a gallop is in the air for about eleven blocks
     * and needs half a second to gather itself for the next jump, so nothing stands nearer than 16 to the thing before it (the robot
     * rode two that were 9 apart and ran into the second every time). Two stand in the infield for good. Two more go up across the
     * track itself for this heat only, where nobody can go round them.
     */
    public static final int[][] FENCES = {{INFIELD_X, 48, 1}, {122, (int) MID, 0}};
    static final int[][] TRACK_FENCES = {{152, (int) SOUTH, 0}, {150, (int) NORTH, 0}};
    static final int WATER_X = 103;
    /** Everything the steeplechase has to be jumped over, in the order it comes, the water last: {x, z, 1 if it lies east to west}. */
    public static final int[][] JUMPS = {TRACK_FENCES[0], TRACK_FENCES[1], FENCES[0], FENCES[1], {WATER_X, (int) MID, 0}};

    /** The oval's first half, then through the infield over four fences and the water (two on the track, two in the infield), out of the gate, through the barn and home. Twice. */
    static Course steeplechase() {
        Course c = new Course();
        for (int lap = 0; lap < 2; lap++) {
            firstHalf(c, INFIELD_X + 0.5, Stretch.BALES).on(Stretch.SLOW).to(INFIELD_X + 0.5, MID + 0.5).to(GATE_X - 3, MID + 0.5)
                    .on(Stretch.BALES).to(84, 96).on(Stretch.SLOW).to(90, BARN_Z + 0.5).to(116, BARN_Z + 0.5).to(121, 104).to(126.5, 96).to(131, SOUTH).on(Stretch.PLAIN).to(Ranch.LINE_X, SOUTH);
        }
        return c;
    }

    /** How far along the last heat he comes back in at the gate, and shuts it. */
    static double gateBack(Course outAndBack) {
        return outAndBack.length() - (Ranch.LINE_X - W) - R * Math.PI / 2 - 5;
    }

    /** Round the oval to the gate, out, in and out of the Windows under all five arches, back round the Hat, and home through the gate. */
    static Course outAndBack() {
        Course c = firstHalf(new Course(), W, Stretch.ROCKET).on(Stretch.SLOW).bend(W, MID, R, -Math.PI / 2, -Math.PI / 2).to(GATE_X - 4, MID + 0.5).on(Stretch.ROCKET).to(80, 92).to(84, 150);
        c.on(Stretch.SLOW);
        double[][] weave = {{113, 168}, {135, 170}, {157, 172}, {179, 175}};
        for (int i = 0; i < Rocks.WINDOWS.size(); i++) {
            double[] arch = Rocks.WINDOWS.get(i).under(0);
            c.to(arch[0] - 5, arch[1]).to(arch[0] + 5, arch[1]);
            if (i < weave.length) c.to(weave[i][0], weave[i][1]);
        }
        c.on(Stretch.ROCKET).to(199, 150).to(196, 128).to(150, 130).to(120, 138).on(Stretch.SLOW).to(104, 138).to(90, 122).on(Stretch.ROCKET).to(81, 92).to(GATE_X - 4, MID + 0.5);
        c.on(Stretch.SLOW).to(W - R, MID + 0.5).bend(W, MID, R, Math.PI, -Math.PI / 2).on(Stretch.ROCKET).to(Ranch.LINE_X, SOUTH);
        // It goes out of the oval through the gate and comes home through it, and those two passes cross there.
        double half = c.length() / 2;
        c.crossing = new double[] {GATE_X, MID + 0.5, c.nearest(GATE_X, MID + 0.5, 0, half), c.nearest(GATE_X, MID + 0.5, half, c.length())};
        return c;
    }

    public static Course heat(int heat) {
        return heat == 1 ? twiceRound() : heat == 2 ? steeplechase() : outAndBack();
    }
}
