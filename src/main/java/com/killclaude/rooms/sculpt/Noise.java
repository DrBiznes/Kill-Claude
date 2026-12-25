package com.killclaude.rooms.sculpt;

import com.killclaude.rooms.kit.Mix;

/** Smooth value noise in [0, 1], a pure function of seed and position. */
public final class Noise {
    private Noise() {}

    public static double at(long seed, double x, double y, double z) {
        int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y), z0 = (int) Math.floor(z);
        double tx = smooth(x - x0), ty = smooth(y - y0), tz = smooth(z - z0);
        double a = lerp(tx, node(seed, x0, y0, z0), node(seed, x0 + 1, y0, z0)), b = lerp(tx, node(seed, x0, y0 + 1, z0), node(seed, x0 + 1, y0 + 1, z0));
        double c = lerp(tx, node(seed, x0, y0, z0 + 1), node(seed, x0 + 1, y0, z0 + 1)),
                d = lerp(tx, node(seed, x0, y0 + 1, z0 + 1), node(seed, x0 + 1, y0 + 1, z0 + 1));
        return lerp(tz, lerp(ty, a, b), lerp(ty, c, d));
    }

    /** Several octaves for terrain, in [0, 1]. */
    public static double fbm(long seed, double x, double z, int octaves) {
        double sum = 0, amp = 0.5, total = 0;
        for (int i = 0; i < octaves; i++) {
            sum += amp * at(seed + i * 7919L, x, 0.5, z);
            total += amp;
            amp *= 0.5;
            x = x * 2.03 + 17.1;
            z = z * 2.03 + 5.7;
        }
        return sum / total;
    }

    /** 0 below a, 1 above b, smooth between. Works backwards too (a > b). */
    public static double step(double a, double b, double v) {
        return smooth(Math.max(0, Math.min(1, (v - a) / (b - a))));
    }

    public static double lerp(double t, double a, double b) {
        return a + (b - a) * t;
    }

    private static double node(long seed, int x, int y, int z) {
        return Mix.unit(Mix.hash(seed, x, y, z));
    }

    private static double smooth(double t) {
        return t * t * (3 - 2 * t);
    }
}
