package com.killclaude.rooms.sculpt;

import net.minecraft.world.phys.Vec3;

/**
 * A solid described by distance: negative inside, positive outside, in blocks. {@link #bounds} is a
 * box that holds everything inside, so filling does not have to look further. Coordinates are
 * continuous: block (x, y, z) is sampled at its centre.
 */
public abstract class Sdf {
    /** x0, y0, z0, x1, y1, z1. */
    protected final double[] bounds;

    protected Sdf(double... bounds) {
        this.bounds = bounds;
    }

    public abstract double at(double x, double y, double z);

    public double[] bounds() {
        return bounds;
    }

    @FunctionalInterface
    public interface Fn {
        double at(double x, double y, double z);
    }

    public static Sdf of(double[] bounds, Fn fn) {
        return new Sdf(bounds) {
            @Override
            public double at(double x, double y, double z) {
                return fn.at(x, y, z);
            }
        };
    }

    // ---- Shapes -----------------------------------------------------------------------------

    /** Corners are block coordinates; the far corner is included. */
    public static Sdf box(double x0, double y0, double z0, double x1, double y1, double z1) {
        return rounded(x0, y0, z0, x1, y1, z1, 0);
    }

    /** A box with its edges rounded by r. */
    public static Sdf rounded(double x0, double y0, double z0, double x1, double y1, double z1, double r) {
        double cx = (x0 + x1 + 1) / 2, cy = (y0 + y1 + 1) / 2, cz = (z0 + z1 + 1) / 2;
        double hx = (x1 + 1 - x0) / 2 - r, hy = (y1 + 1 - y0) / 2 - r, hz = (z1 + 1 - z0) / 2 - r;
        return of(new double[] {x0, y0, z0, x1 + 1, y1 + 1, z1 + 1}, (x, y, z) -> {
            double dx = Math.abs(x - cx) - hx, dy = Math.abs(y - cy) - hy, dz = Math.abs(z - cz) - hz;
            double ox = Math.max(dx, 0), oy = Math.max(dy, 0), oz = Math.max(dz, 0);
            return Math.sqrt(ox * ox + oy * oy + oz * oz) + Math.min(Math.max(dx, Math.max(dy, dz)), 0) - r;
        });
    }

    /** A box whose vertical edges only are rounded: a building plan with soft corners. */
    public static Sdf slabRound(double x0, double y0, double z0, double x1, double y1, double z1, double r) {
        double cx = (x0 + x1 + 1) / 2, cz = (z0 + z1 + 1) / 2, hx = (x1 + 1 - x0) / 2 - r, hz = (z1 + 1 - z0) / 2 - r;
        return of(new double[] {x0, y0, z0, x1 + 1, y1 + 1, z1 + 1}, (x, y, z) -> {
            double dx = Math.abs(x - cx) - hx, dz = Math.abs(z - cz) - hz;
            double flat = Math.hypot(Math.max(dx, 0), Math.max(dz, 0)) + Math.min(Math.max(dx, dz), 0) - r;
            return Math.max(flat, Math.max(y0 - y, y - y1 - 1));
        });
    }

    public static Sdf sphere(double cx, double cy, double cz, double r) {
        return ellipsoid(cx, cy, cz, r, r, r);
    }

    public static Sdf ellipsoid(double cx, double cy, double cz, double rx, double ry, double rz) {
        double min = Math.min(rx, Math.min(ry, rz));
        return of(new double[] {cx - rx, cy - ry, cz - rz, cx + rx, cy + ry, cz + rz}, (x, y, z) -> {
            double a = (x - cx) / rx, b = (y - cy) / ry, c = (z - cz) / rz;
            return (Math.sqrt(a * a + b * b + c * c) - 1) * min;
        });
    }

    /** Upright, from block y0 to block y1. */
    public static Sdf cylinder(double cx, double cz, double r, double y0, double y1) {
        return cone(cx, cz, r, r, y0, y1);
    }

    /** Upright, r0 wide at the bottom and r1 at the top. */
    public static Sdf cone(double cx, double cz, double r0, double r1, double y0, double y1) {
        double r = Math.max(r0, r1);
        return of(new double[] {cx - r, y0, cz - r, cx + r, y1 + 1, cz + r}, (x, y, z) -> {
            double t = Math.max(0, Math.min(1, (y - y0) / (y1 + 1 - y0)));
            return Math.max(Math.hypot(x - cx, z - cz) - (r0 + (r1 - r0) * t), Math.max(y0 - y, y - y1 - 1));
        });
    }

    /** A solid of revolution: radius as a function of height. */
    public static Sdf lathe(double cx, double cz, double maxR, double y0, double y1, java.util.function.DoubleUnaryOperator radius) {
        return of(new double[] {cx - maxR, y0, cz - maxR, cx + maxR, y1 + 1, cz + maxR},
                (x, y, z) -> Math.max(Math.hypot(x - cx, z - cz) - radius.applyAsDouble(y), Math.max(y0 - y, y - y1 - 1)));
    }

    public static Sdf capsule(Vec3 a, Vec3 b, double r) {
        return tube(r, a, b);
    }

    /** A round tube along a line of points. */
    public static Sdf tube(double r, Vec3... points) {
        double[] box = {1e9, 1e9, 1e9, -1e9, -1e9, -1e9};
        for (Vec3 p : points) {
            box[0] = Math.min(box[0], p.x - r);
            box[1] = Math.min(box[1], p.y - r);
            box[2] = Math.min(box[2], p.z - r);
            box[3] = Math.max(box[3], p.x + r);
            box[4] = Math.max(box[4], p.y + r);
            box[5] = Math.max(box[5], p.z + r);
        }
        return of(box, (x, y, z) -> {
            double best = 1e9;
            for (int i = 0; i + 1 < points.length; i++) best = Math.min(best, segment(points[i], points[i + 1], x, y, z));
            return best - r;
        });
    }

    private static double segment(Vec3 a, Vec3 b, double x, double y, double z) {
        double bx = b.x - a.x, by = b.y - a.y, bz = b.z - a.z, px = x - a.x, py = y - a.y, pz = z - a.z;
        double len = bx * bx + by * by + bz * bz;
        double t = len == 0 ? 0 : Math.max(0, Math.min(1, (px * bx + py * by + pz * bz) / len));
        double dx = px - bx * t, dy = py - by * t, dz = pz - bz * t;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    /** A ring lying flat. */
    public static Sdf torus(double cx, double cy, double cz, double big, double small) {
        return of(new double[] {cx - big - small, cy - small, cz - big - small, cx + big + small, cy + small, cz + big + small},
                (x, y, z) -> Math.hypot(Math.hypot(x - cx, z - cz) - big, y - cy) - small);
    }

    // ---- Combining ---------------------------------------------------------------------------

    public Sdf union(Sdf b) {
        return of(join(b), (x, y, z) -> Math.min(at(x, y, z), b.at(x, y, z)));
    }

    /** Union with a soft joint k blocks wide. */
    public Sdf blend(Sdf b, double k) {
        double[] box = join(b);
        for (int i = 0; i < 3; i++) {
            box[i] -= k;
            box[i + 3] += k;
        }
        return of(box, (x, y, z) -> {
            double p = at(x, y, z), q = b.at(x, y, z), h = Math.max(k - Math.abs(p - q), 0) / k;
            return Math.min(p, q) - h * h * k * 0.25;
        });
    }

    public Sdf cut(Sdf b) {
        return of(bounds, (x, y, z) -> Math.max(at(x, y, z), -b.at(x, y, z)));
    }

    public Sdf and(Sdf b) {
        double[] o = b.bounds;
        return of(new double[] {Math.max(bounds[0], o[0]), Math.max(bounds[1], o[1]), Math.max(bounds[2], o[2]), Math.min(bounds[3], o[3]),
                Math.min(bounds[4], o[4]), Math.min(bounds[5], o[5])}, (x, y, z) -> Math.max(at(x, y, z), b.at(x, y, z)));
    }

    /** Only the outer skin, t blocks thick, going inwards. */
    public Sdf shell(double t) {
        return of(bounds, (x, y, z) -> {
            double d = at(x, y, z);
            return Math.max(d, -d - t);
        });
    }

    public Sdf grow(double r) {
        return of(new double[] {bounds[0] - r, bounds[1] - r, bounds[2] - r, bounds[3] + r, bounds[4] + r, bounds[5] + r}, (x, y, z) -> at(x, y, z) - r);
    }

    /** Pushes the surface in and out with smooth noise: what makes a cave wall or a cliff. */
    public Sdf rough(long seed, double scale, double amount) {
        return of(grow(amount).bounds, (x, y, z) -> {
            double d = at(x, y, z);
            // Far from the surface the noise cannot matter.
            return Math.abs(d) > amount * 1.01 ? d : d + (Noise.at(seed, x / scale, y / scale, z / scale) * 2 - 1) * amount;
        });
    }

    private double[] join(Sdf b) {
        double[] o = b.bounds;
        return new double[] {Math.min(bounds[0], o[0]), Math.min(bounds[1], o[1]), Math.min(bounds[2], o[2]), Math.max(bounds[3], o[3]),
                Math.max(bounds[4], o[4]), Math.max(bounds[5], o[5])};
    }
}
