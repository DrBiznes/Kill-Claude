package com.killclaude.physics.rope;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/** How a rope hangs between two points. A parabola: nobody can tell it from the real curve. */
public final class RopeCurve {
    private RopeCurve() {}

    /** The point at {@code t}, 0 at one end and 1 at the other. {@code sag} is how far the middle hangs below the straight line. */
    public static Vec3 at(Vec3 a, Vec3 b, double sag, double t) {
        return a.lerp(b, t).subtract(0, sag * 4 * t * (1 - t), 0);
    }

    public static double length(Vec3 a, Vec3 b, double sag) {
        double sum = 0;
        Vec3 last = a;
        for (int i = 1; i <= 32; i++) {
            Vec3 next = at(a, b, sag, i / 32.0);
            sum += next.distanceTo(last);
            last = next;
        }
        return sum;
    }

    /** How far a rope this long hangs down between these two ends: 0 once it is tight. */
    public static double sag(Vec3 a, Vec3 b, double length) {
        if (a.distanceTo(b) >= length) return 0;
        double low = 0, high = length;
        for (int i = 0; i < 24; i++) {
            double middle = (low + high) / 2;
            if (length(a, b, middle) < length) low = middle;
            else high = middle;
        }
        return low;
    }

    /** {@code pieces + 1} points along it, all the same way apart. */
    public static List<Vec3> points(Vec3 a, Vec3 b, double sag, int pieces) {
        return points(a, b, sag, pieces, 1.0 / pieces);
    }

    /** The same with a first piece that is {@code first} of the whole length, 0 to 1. */
    static List<Vec3> points(Vec3 a, Vec3 b, double sag, int pieces, double first) {
        int fine = Math.max(32, pieces * 4);
        double[] run = new double[fine + 1];
        Vec3 last = a;
        for (int i = 1; i <= fine; i++) {
            Vec3 next = at(a, b, sag, i / (double) fine);
            run[i] = run[i - 1] + next.distanceTo(last);
            last = next;
        }
        List<Vec3> out = new ArrayList<>(pieces + 1);
        out.add(a);
        int k = 1;
        for (int p = 1; p < pieces; p++) {
            double want = run[fine] * (first + (1 - first) * (p - 1) / (pieces - 1));
            while (k < fine && run[k] < want) k++;
            double part = run[k] == run[k - 1] ? 0 : (want - run[k - 1]) / (run[k] - run[k - 1]);
            out.add(at(a, b, sag, (k - 1 + part) / fine));
        }
        out.add(b);
        return out;
    }
}
