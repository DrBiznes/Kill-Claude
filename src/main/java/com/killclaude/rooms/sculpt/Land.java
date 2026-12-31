package com.killclaude.rooms.sculpt;

import net.minecraft.core.BlockPos;
import com.killclaude.rooms.kit.Mix;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A whole landscape, shaped in the order a place forms: terraces and ridges, then roads and level
 * plots cut into them, then water, then {@link #build blocks}. Heights live on a square grid around
 * (0, 0); the cliffs between them get ledges and overhangs when they become blocks, so a height map
 * does not look like one. Knows nothing of any layer: palettes come in as {@link Mix}es.
 */
public final class Land {
    public static final int NONE = Integer.MIN_VALUE;
    /** How far a cliff may lean out over what is below it. */
    private static final double LEAN = 3.2;

    public final int half;
    private final int n;
    private final long seed;
    /** The shaped ground, before it is rounded to blocks. Below {@code floor} there is no land. */
    private final double[] raw;
    private final int floor;
    private final int[] top;
    private final int[] water;
    /** 1 on a road or a plot, fading to 0 a few blocks away: keeps cliffs and plants off them. */
    private final float[] kept;
    private final float[] road;
    private final double[] roadY;
    private final boolean[] plot;
    private final boolean[] pool;
    private final List<int[]> spills = new ArrayList<>();

    /** @param floor land lower than this does not exist */
    public Land(int half, int floor, long seed) {
        this.half = half;
        this.n = half * 2 + 1;
        this.floor = floor;
        this.seed = seed;
        raw = new double[n * n];
        Arrays.fill(raw, floor - 1000);
        top = new int[n * n];
        water = new int[n * n];
        Arrays.fill(water, NONE);
        kept = new float[n * n];
        road = new float[n * n];
        Arrays.fill(road, 99);
        roadY = new double[n * n];
        plot = new boolean[n * n];
        pool = new boolean[n * n];
    }

    private int index(int x, int z) {
        return (x + half) * n + z + half;
    }

    public boolean inside(int x, int z) {
        return Math.abs(x) <= half && Math.abs(z) <= half;
    }

    @FunctionalInterface
    private interface Cell {
        void at(int x, int z, int i);
    }

    private void each(double x0, double z0, double x1, double z1, Cell cell) {
        for (int x = Math.max(-half, (int) Math.floor(x0)); x <= Math.min(half, (int) Math.ceil(x1)); x++) {
            for (int z = Math.max(-half, (int) Math.floor(z0)); z <= Math.min(half, (int) Math.ceil(z1)); z++) cell.at(x, z, index(x, z));
        }
    }

    // ---- Topography ----------------------------------------------------------------------------

    /** Part of a terrace's outline: a thick line from a to b, or a circle where they are the same. */
    public record Lobe(double ax, double az, double bx, double bz, double r) {
        public static Lobe of(double x, double z, double r) {
            return new Lobe(x, z, x, z, r);
        }
    }

    /**
     * A level shelf of land. Shelves pile up: the highest wins.
     *
     * @param steep how fast it falls outside its edge: 4 is a cliff, 0.5 a slope to walk down
     */
    public void terrace(double y, double steep, double wander, Lobe... lobes) {
        double x0 = 1e9, z0 = 1e9, x1 = -1e9, z1 = -1e9, reach = (y - floor) / steep + wander + 2;
        for (Lobe l : lobes) {
            x0 = Math.min(x0, Math.min(l.ax, l.bx) - l.r - reach);
            z0 = Math.min(z0, Math.min(l.az, l.bz) - l.r - reach);
            x1 = Math.max(x1, Math.max(l.ax, l.bx) + l.r + reach);
            z1 = Math.max(z1, Math.max(l.az, l.bz) + l.r + reach);
        }
        long salt = seed + Math.round(y * 31);
        each(x0, z0, x1, z1, (x, z, i) -> {
            double d = 1e9;
            // Lobes melt into each other, so a shelf has bays and not notches.
            for (Lobe l : lobes) d = blend(d, segment(l.ax, l.az, l.bx, l.bz, x, z) - l.r, 14);
            d += (Noise.fbm(salt, x / 26.0, z / 26.0, 3) - 0.5) * 2 * wander;
            double h = d <= 0 ? y : y - d * steep;
            if (h > raw[i]) raw[i] = h;
        });
    }

    private static double blend(double a, double b, double k) {
        double h = Math.max(k - Math.abs(a - b), 0) / k;
        return Math.min(a, b) - h * h * k * 0.25;
    }

    /** A mountain chain through points of {x, z, height}. {@code slope} is its fall per block, {@code craggy} how rough it is. */
    public void ridge(double slope, double craggy, double[]... points) {
        for (int p = 0; p + 1 < points.length; p++) {
            double[] a = points[p], b = points[p + 1];
            double reach = (Math.max(a[2], b[2]) - floor) / slope + 4;
            int salt = p;
            each(Math.min(a[0], b[0]) - reach, Math.min(a[1], b[1]) - reach, Math.max(a[0], b[0]) + reach, Math.max(a[1], b[1]) + reach, (x, z, i) -> {
                double t = along(a[0], a[1], b[0], b[1], x, z), d = Math.hypot(x - a[0] - (b[0] - a[0]) * t, z - a[1] - (b[1] - a[1]) * t);
                double h = a[2] + (b[2] - a[2]) * t - d * slope;
                // Ribs run down from the crest; the noise folds so they are sharp.
                double fold = 1 - Math.abs(Noise.fbm(seed + 301, x / 21.0, z / 21.0, 3) * 2 - 1) * 2;
                h += fold * craggy - Math.max(0, d - 8) * 0.05 * craggy * Noise.at(seed + 302, x / 9.0, salt, z / 9.0);
                if (h > raw[i]) raw[i] = h;
            });
        }
    }

    /**
     * Turns slopes above {@code from} into steps {@code high} tall with room to stand on them: mountains made of the
     * same shelves as the land below.
     */
    public void shelve(double from, double high, double amount) {
        each(-half, -half, half, half, (x, z, i) -> {
            if (raw[i] <= from) return;
            double v = (raw[i] - from) / high + (Noise.fbm(seed + 311, x / 40.0, z / 40.0, 2) - 0.5) * 1.2, part = v - Math.floor(v);
            double stepped = from + (Math.floor(v) + Noise.step(0.62, 0.95, part)) * high;
            raw[i] = Math.max(from, Noise.lerp(amount * Noise.step(from, from + high, raw[i]), raw[i], stepped));
        });
    }

    /** Where the land ends, whatever stands there: outside the lobes it drops straight into the clouds. */
    public void coast(double wander, Lobe... lobes) {
        each(-half, -half, half, half, (x, z, i) -> {
            double d = 1e9;
            for (Lobe l : lobes) d = blend(d, segment(l.ax, l.az, l.bx, l.bz, x, z) - l.r, 24);
            d += (Noise.fbm(seed + 321, x / 30.0, z / 30.0, 3) - 0.5) * 2 * wander;
            if (d > 0) raw[i] = Math.min(raw[i], raw[i] - d * 2 - d * d * 0.9);
        });
    }

    /** Low rises and dips on ground that is already level, so no lawn is flat. */
    public void swells(double scale, double amount, double threshold) {
        each(-half, -half, half, half, (x, z, i) -> {
            if (raw[i] < floor) return;
            double v = Noise.fbm(seed + 401, x / scale, z / scale, 2);
            raw[i] += Math.max(0, v - threshold) / (1 - threshold) * amount;
        });
    }

    /** A height at (x, z), from the one that was there. */
    @FunctionalInterface
    public interface Reshape {
        double at(int x, int z, double height);
    }

    /** For what the shapes above cannot make, such as dunes or a gorge: a new height for every column that has land. */
    public void reshape(Reshape shape) {
        each(-half, -half, half, half, (x, z, i) -> {
            if (raw[i] >= floor) raw[i] = shape.at(x, z, raw[i]);
        });
    }

    // ---- What people did to it -----------------------------------------------------------------

    /** A road through points of {x, z, height}: it cuts into hills and is banked up over dips. */
    public void road(double r, double shoulder, double[]... points) {
        lines.add(new Line(r, points));
        double[] length = new double[points.length];
        for (int p = 1; p < points.length; p++) length[p] = length[p - 1] + Math.hypot(points[p][0] - points[p - 1][0], points[p][1] - points[p - 1][1]);
        double x0 = 1e9, z0 = 1e9, x1 = -1e9, z1 = -1e9, out = r + shoulder + 3;
        for (double[] p : points) {
            x0 = Math.min(x0, p[0] - out);
            z0 = Math.min(z0, p[1] - out);
            x1 = Math.max(x1, p[0] + out);
            z1 = Math.max(z1, p[1] + out);
        }
        each(x0, z0, x1, z1, (x, z, i) -> {
            // Corners are cut the way feet cut them: the height is an average over the nearest stretches.
            double best = 1e9, sum = 0, weight = 0;
            double wx = x + (Noise.at(seed + 501, x / 11.0, 0, z / 11.0) - 0.5) * 3, wz = z + (Noise.at(seed + 502, x / 11.0, 0, z / 11.0) - 0.5) * 3;
            for (int p = 0; p + 1 < points.length; p++) {
                double[] a = points[p], b = points[p + 1];
                double t = along(a[0], a[1], b[0], b[1], wx, wz), d = Math.hypot(wx - a[0] - (b[0] - a[0]) * t, wz - a[1] - (b[1] - a[1]) * t);
                double w = 1 / Math.pow(d + 0.3, 6);
                sum += (a[2] + (b[2] - a[2]) * t) * w;
                weight += w;
                best = Math.min(best, d);
            }
            if (best > r + shoulder) return;
            double y = sum / weight, t = Noise.step(r + shoulder, r + 0.5, best);
            // Two roads that meet share the ground between them.
            if (road[i] <= r && best <= r) y = (y * (1 / (best + 0.5)) + roadY[i] * (1 / (road[i] + 0.5))) / (1 / (best + 0.5) + 1 / (road[i] + 0.5));
            else if (road[i] < best) return;
            raw[i] = Noise.lerp(t, Math.max(raw[i], floor), y);
            kept[i] = Math.max(kept[i], (float) Noise.step(r + 4, r + 1, best));
            if (best < road[i]) road[i] = (float) best;
            roadY[i] = y;
            if (best > r) return;
            edge[i] = best > r - 1.1;
            paved[i] = true;
        });
    }

    /** A road as it was drawn: half its width, and (x, z, height) points. */
    private record Line(double r, double[][] points) {}

    private final java.util.List<Line> lines = new java.util.ArrayList<>();

    /** Where feet go on a road, side by side for each step along it, and how wide the way on it has to stay. */
    public record Road(int need, java.util.List<java.util.List<BlockPos>> steps) {}

    /** Every road, for the check that nothing was put in its way ({@code Site.roads}). After {@link #settle}. */
    public java.util.List<Road> allRoads() {
        java.util.List<Road> out = new java.util.ArrayList<>();
        for (Line line : lines) {
            java.util.List<java.util.List<BlockPos>> steps = new java.util.ArrayList<>();
            for (int p = 0; p + 1 < line.points().length; p++) {
                double[] a = line.points()[p], b = line.points()[p + 1];
                double length = Math.hypot(b[0] - a[0], b[1] - a[1]), nx = -(b[1] - a[1]) / length, nz = (b[0] - a[0]) / length;
                for (double step = 0; step < length; step += 0.5) {
                    double t = step / length;
                    java.util.Set<BlockPos> across = new java.util.LinkedHashSet<>();
                    // A road wanders a little from where it was drawn.
                    for (double w = -line.r() - 1; w <= line.r() + 1; w += 0.5) {
                        int x = (int) Math.floor(a[0] + (b[0] - a[0]) * t + nx * w), z = (int) Math.floor(a[1] + (b[1] - a[1]) * t + nz * w);
                        if (top(x, z) != NONE) across.add(new BlockPos(x, top(x, z) + 1, z));
                    }
                    if (!across.isEmpty()) steps.add(java.util.List.copyOf(across));
                }
            }
            out.add(new Road(line.r() < 2 ? 2 : 3, steps));
        }
        return out;
    }

    private boolean[] edge = new boolean[0], paved = new boolean[0];

    /** Must be called before the first road. */
    public Land roads() {
        edge = new boolean[n * n];
        paved = new boolean[n * n];
        return this;
    }

    private boolean kerbed;

    /**
     * Roads keep their middle free: the border is one block at the very outside, and never nearer the middle than {@link #KERB},
     * so a narrow trail has next to none. A half step lies only at the foot of a block the road climbs, as one row across it.
     * Without this the border is the outer block or two of a road's own width, and half steps cover whatever ground is nearer the next block up.
     */
    public Land kerbs() {
        kerbed = true;
        return this;
    }

    /** With {@link #kerbs}, how far from the middle of a road its border starts at the nearest: three blocks side by side stay free. */
    public static final double KERB = 1.5;

    /** The outside of a road, where grass begins. Not where it runs onto a plot or a bridge. */
    private boolean kerb(int x, int z) {
        if (road[index(x, z)] <= KERB) return false;
        boolean out = false;
        for (int k = 0; k < 4; k++) {
            int nx = x + (k == 0 ? 1 : k == 1 ? -1 : 0), nz = z + (k == 2 ? 1 : k == 3 ? -1 : 0);
            if (!inside(nx, nz) || paved(nx, nz)) continue;
            if (onPlot(nx, nz) || water(nx, nz) != NONE) return false;
            out = true;
        }
        return out;
    }

    /** The road is one block higher right next to here. */
    private boolean riser(int x, int z) {
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) if (paved(x + dx, z + dz) && top(x + dx, z + dz) == top(x, z) + 1) return true;
        return false;
    }

    /** Levels a round place to build on, exactly. */
    public void plot(double cx, double cz, double r, int y, double shoulder) {
        each(cx - r - shoulder, cz - r - shoulder, cx + r + shoulder, cz + r + shoulder, (x, z, i) -> {
            double d = Math.hypot(x - cx, z - cz);
            if (d > r + shoulder) return;
            double t = Noise.step(r + shoulder, r + 0.7, d);
            if (d > r && paved[i]) return;
            raw[i] = Noise.lerp(t, Math.max(raw[i], floor), y);
            kept[i] = Math.max(kept[i], (float) Noise.step(r + 3.5, r + 1, d));
            if (d > r + 0.7) return;
            plot[i] = true;
            paved[i] = false;
        });
    }

    /**
     * Levels a rectangle to build on, and blends it into the land to the north, west and east over {@code shoulder} blocks; south
     * of {@code z1} nothing changes. Unlike {@link #plot} it leaves roads paved and marks no plot.
     */
    public void flat(int x0, int z0, int x1, int z1, int y, int shoulder) {
        each(x0 - shoulder, z0 - shoulder, x1 + shoulder, z1, (x, z, i) -> {
            if (z > z1) return;
            double d = Math.hypot(Math.max(Math.max(x0 - x, x - x1), 0), Math.max(z0 - z, 0));
            if (d > shoulder) return;
            raw[i] = Noise.lerp(Noise.step(shoulder, 0.7, d), Math.max(raw[i], floor), y);
            kept[i] = Math.max(kept[i], (float) Noise.step(3.5, 1, d));
        });
    }

    // ---- Water ---------------------------------------------------------------------------------

    /** Dredges: every column inside is water up to {@code level}, with ground no higher than {@code bed}. Call after {@link #sea}. */
    public void basin(java.util.function.BiPredicate<Integer, Integer> inside, int level, int bed) {
        each(-half, -half, half, half, (x, z, i) -> {
            if (!inside.test(x, z)) return;
            raw[i] = Math.min(raw[i], bed);
            water[i] = level;
            pool[i] = true;
        });
    }

    /**
     * Still water. The shore is never lower than the water.
     *
     * @param level the highest water block
     * @param depth of the bed under it: flat, with a bank {@code bank} wide
     */
    public void lake(double cx, double cz, double r, double wobble, int level, int depth, double bank) {
        each(cx - r - wobble - 6, cz - r - wobble - 6, cx + r + wobble + 6, cz + r + wobble + 6, (x, z, i) -> {
            double a = Math.atan2(z - cz, x - cx);
            double d = Math.hypot(x - cx, z - cz) - r - (Noise.at(seed + 601, Math.cos(a) * 2.2 + 9, 0, Math.sin(a) * 2.2 + 9) - 0.5) * 2 * wobble;
            wet(i, d, level, bank <= 0 ? depth : Math.min(depth, 1 + (-d / bank) * depth));
        });
    }

    /** A stream along {x, z, level, halfWidth}. Its level is constant between points and falls where the next point is lower. */
    public void stream(int depth, double[]... points) {
        double x0 = 1e9, z0 = 1e9, x1 = -1e9, z1 = -1e9;
        for (double[] p : points) {
            x0 = Math.min(x0, p[0] - p[3] - 8);
            z0 = Math.min(z0, p[1] - p[3] - 8);
            x1 = Math.max(x1, p[0] + p[3] + 8);
            z1 = Math.max(z1, p[1] + p[3] + 8);
        }
        each(x0, z0, x1, z1, (x, z, i) -> {
            double wx = x + (Noise.at(seed + 611, x / 9.0, 0, z / 9.0) - 0.5) * 5, wz = z + (Noise.at(seed + 612, x / 9.0, 0, z / 9.0) - 0.5) * 5;
            double best = 1e9, wide = 0;
            int level = 0;
            for (int p = 0; p + 1 < points.length; p++) {
                double[] a = points[p], b = points[p + 1];
                double t = along(a[0], a[1], b[0], b[1], wx, wz), w = a[3] + (b[3] - a[3]) * t, d = Math.hypot(wx - a[0] - (b[0] - a[0]) * t, wz - a[1] - (b[1] - a[1]) * t) - w;
                if (d >= best) continue;
                best = d;
                wide = w;
                level = (int) a[2];
            }
            if (water[i] != NONE && water[i] <= level) return;
            wet(i, best, level, Math.min(depth, 1 + -best / Math.max(1, wide * 0.5) * depth));
        });
    }

    /**
     * Open sea on all sides. Outside the lobes the ground sinks to the sea floor; inside, land near the shore comes down to it.
     * Roads and plots keep their height, so call it after them.
     *
     * @param level the highest water block
     * @param bed   the sea floor, reached some way out
     * @param steep blocks the land may rise for each block from the shore, at a place: under 1 a beach, over 3 a cliff
     */
    public void sea(int level, int bed, java.util.function.DoubleBinaryOperator steep, double wander, Lobe... lobes) {
        each(-half, -half, half, half, (x, z, i) -> {
            double d = 1e9;
            for (Lobe l : lobes) d = blend(d, segment(l.ax, l.az, l.bx, l.bz, x, z) - l.r, 18);
            d += (Noise.fbm(seed + 621, x / 28.0, z / 28.0, 3) - 0.5) * 2 * wander;
            if (kept[i] >= 0.5 && water[i] == NONE && raw[i] > level) return;
            if (d > 0) {
                raw[i] = Math.min(water[i] == level ? raw[i] : level, Math.max(bed, level - 1.5 - d * 0.75));
                water[i] = level;
                pool[i] = true;
            } else if (water[i] == NONE) raw[i] = Math.min(raw[i], level + 1 - d * steep.applyAsDouble(x, z));
        });
    }

    private void wet(int i, double d, int level, double depth) {
        if (d > 5 || raw[i] < floor && d > 0) return;
        if (d <= 0) {
            raw[i] = level - Math.max(1, Math.round(depth));
            water[i] = level;
            pool[i] = true;
            return;
        }
        if (water[i] != NONE) return;
        // Banks: never under the water, and cut back where the ground is higher.
        double bank = level + 1 + Math.max(0, d - 1.5) * 1.4;
        if (d < 2.5) raw[i] = Math.max(raw[i], level + 1);
        if (kept[i] < 0.5) raw[i] = Math.min(raw[i], Math.max(bank, raw[i] - (5 - d) * 2.5));
    }

    /** Lets a stream run off: from here on its water falls down whatever cliff is there. */
    public void spill(int x, int z, int r) {
        spills.add(new int[] {x, z, r});
    }

    // ---- Reading it ----------------------------------------------------------------------------

    /** Rounds everything to blocks. Call once the shape is done; everything below needs it. */
    public Land settle() {
        for (int i = 0; i < raw.length; i++) top[i] = raw[i] < floor ? NONE : (int) Math.floor(raw[i] + 0.5);
        // Nothing may hold water back but the ground: raise what is too low beside it.
        for (int x = -half + 1; x < half; x++) {
            for (int z = -half + 1; z < half; z++) {
                int i = index(x, z);
                if (water[i] == NONE || spilling(x, z)) continue;
                for (int k = 0; k < 4; k++) {
                    int j = index(x + (k == 0 ? 1 : k == 1 ? -1 : 0), z + (k == 2 ? 1 : k == 3 ? -1 : 0));
                    if (water[j] == NONE && top[j] < water[i]) {
                        top[j] = water[i];
                        raw[j] = water[i];
                    }
                }
            }
        }
        return this;
    }

    private boolean spilling(int x, int z) {
        for (int[] s : spills) if (Math.hypot(x - s[0], z - s[1]) <= s[2]) return true;
        return false;
    }

    /** The ground block here, under any water, or {@link #NONE}. */
    public int top(int x, int z) {
        return inside(x, z) ? top[index(x, z)] : NONE;
    }

    /** The highest water block here, or {@link #NONE}. */
    public int water(int x, int z) {
        return inside(x, z) ? water[index(x, z)] : NONE;
    }

    public boolean paved(int x, int z) {
        return inside(x, z) && paved[index(x, z)];
    }

    public boolean onPlot(int x, int z) {
        return inside(x, z) && plot[index(x, z)];
    }

    /** 1 on roads and plots, 0 a few blocks away from them. */
    public double kept(int x, int z) {
        return inside(x, z) ? kept[index(x, z)] : 0;
    }

    /** How much of the next block up the ground really reaches here, 0 to 1. */
    public double part(int x, int z) {
        if (!inside(x, z)) return 0;
        double at = raw[index(x, z)] + 0.5;
        return at - Math.floor(at);
    }

    /** Distance to the middle of the nearest road, 99 if none is near. */
    public double toRoad(int x, int z) {
        return inside(x, z) ? road[index(x, z)] : 99;
    }

    /** The difference between the highest and lowest ground within r. Large where there is no land. */
    public int relief(int x, int z, int r) {
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int t = top(x + dx, z + dz);
                if (t == NONE) return 999;
                lo = Math.min(lo, t);
                hi = Math.max(hi, t);
            }
        }
        return hi - lo;
    }

    public boolean nearWater(int x, int z, int r) {
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) if (water(x + dx, z + dz) != NONE) return true;
        return false;
    }

    // ---- Blocks --------------------------------------------------------------------------------

    /**
     * What the land is made of.
     *
     * @param step the slab that makes a road smooth to walk
     * @param deck what carries a road over water
     */
    public record Skin(Mix ground, Mix soil, Mix rock, Mix ledge, Mix shore, Mix bed, Mix path, Mix pathEdge, BlockState step, Mix deck) {}

    public void build(Sculpt s, Skin skin) {
        for (int x = -half; x <= half; x++) for (int z = -half; z <= half; z++) column(s, x, z, skin);
        for (int x = -half; x <= half; x++) for (int z = -half; z <= half; z++) dress(s, x, z, skin);
        for (int x = -half; x <= half; x++) for (int z = -half; z <= half; z++) pour(s, x, z);
        runOff(s);
    }

    private void column(Sculpt s, int x, int z, Skin skin) {
        int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE, here = top(x, z);
        boolean edgeOfLand = false;
        for (int dx = -4; dx <= 4; dx++) {
            for (int dz = -4; dz <= 4; dz++) {
                int t = top(x + dx, z + dz);
                if (t == NONE) {
                    edgeOfLand = true;
                    continue;
                }
                lo = Math.min(lo, t);
                hi = Math.max(hi, t);
            }
        }
        if (hi == Integer.MIN_VALUE) return;
        if (here == NONE && !edgeOfLand) return;
        if (edgeOfLand) lo = floor;
        if (hi - lo <= 2) {
            for (int y = Math.max(floor, lo - 7); y <= here; y++) s.set(x, y, z, skin.rock);
            return;
        }
        // Uphill, from the wider surroundings: that is the way a cliff can grow out from.
        double gx = 0, gz = 0;
        for (int d = 1; d <= 4; d++) {
            gx += level(x + d, z) - level(x - d, z);
            gz += level(x, z + d) - level(x, z - d);
        }
        double g = Math.hypot(gx, gz), calm = 1 - kept(x, z);
        boolean wet = water(x, z) != NONE;
        for (int y = Math.max(floor, lo - 7); y <= hi; y++) {
            boolean solid = here != NONE && y <= here;
            if (g > 5) {
                double push = lean(x, y, z);
                // Pillars of harder rock, the same all the way up a face.
                push += (Noise.at(seed + 702, x / 4.5, y / 40.0, z / 4.5) - 0.45) * 3;
                push = Math.max(-1.5, Math.min(LEAN, push)) * calm;
                if (push > 0 && !solid && !wet) {
                    int t = top((int) Math.round(x + gx / g * push), (int) Math.round(z + gz / g * push));
                    solid = t != NONE && y <= t - 1;
                } else if (push < 0 && solid && y < here - 2 && here - lo > 5) {
                    // Softer layers wear back under the rim.
                    int t = top((int) Math.round(x + gx / g * push), (int) Math.round(z + gz / g * push));
                    solid = t != NONE && y <= t;
                }
            }
            if (solid) s.set(x, y, z, skin.rock);
        }
    }

    /** Which beds of rock stick out, by height, in a band that rises and dips across the land. */
    private double lean(int x, int y, int z) {
        double w = y + (Noise.at(seed + 701, x / 30.0, 0, z / 30.0) - 0.5) * 10;
        double band = Noise.at(seed + 703, 3, w / 6.5, 7);
        return (band - 0.42) * 8;
    }

    private double level(int x, int z) {
        int t = top(x, z);
        return t == NONE ? floor : t;
    }

    private void dress(Sculpt s, int x, int z, Skin skin) {
        int here = top(x, z);
        for (int y = here == NONE ? floor + 60 : here + 40; y >= floor; y--) {
            if (!s.v.isFull(x, y, z) || !s.v.isAir(x, y + 1, z)) continue;
            boolean ground = y == here;
            if (!ground || relief(x, z, 1) >= 4 && !paved(x, z)) {
                // Tops of ledges, and only where something could have settled.
                if (y > floor + 34 && Noise.at(seed + 711, x / 9.0, y / 14.0, z / 9.0) < 0.47) s.set(x, y, z, skin.ledge);
                continue;
            }
            if (water(x, z) != NONE) {
                s.set(x, y, z, skin.bed);
                continue;
            }
            int i = index(x, z);
            if (paved[i]) {
                s.set(x, y, z, (kerbed ? kerb(x, z) : edge[i]) ? skin.pathEdge : skin.path);
                s.set(x, y - 1, z, skin.soil);
                // Half steps, so a road is walked and not hopped.
                double part = raw[i] + 0.5 - Math.floor(raw[i] + 0.5);
                if (kerbed ? riser(x, z) : part >= 0.5 && relief(x, z, 2) > 0) s.set(x, y + 1, z, skin.step);
                continue;
            }
            boolean shore = !plot[i] && nearWater(x, z, 1) && Noise.at(seed + 712, x / 5.0, 0, z / 5.0) < 0.55;
            s.set(x, y, z, shore ? skin.shore : skin.ground);
            for (int d = 1; d <= 2; d++) if (s.v.isFull(x, y - d, z)) s.set(x, y - d, z, skin.soil);
        }
        if (here != NONE && water(x, z) != NONE && paved(x, z)) {
            int y = Math.max(water(x, z) + 1, (int) Math.floor(roadY[index(x, z)] + 0.5));
            s.set(x, y, z, skin.deck);
        }
    }

    public static final BlockState WATER = Blocks.WATER.defaultBlockState();
    /** Water on its way down. It has no level of its own, so nothing next to it gets wet. */
    public static final BlockState FALLING = Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 8);

    private void pour(Sculpt s, int x, int z) {
        int level = water(x, z);
        if (level == NONE) return;
        for (int y = top(x, z) + 1; y <= level; y++) if (s.v.isAir(x, y, z)) s.set(x, y, z, WATER);
        for (int k = 0; k < 4; k++) {
            int nx = x + (k == 0 ? 1 : k == 1 ? -1 : 0), nz = z + (k == 2 ? 1 : k == 3 ? -1 : 0), below = water(nx, nz);
            if (below == NONE || below >= level) continue;
            for (int y = below + 1; y <= level; y++) if (s.v.isAir(nx, y, nz)) s.set(nx, y, nz, FALLING);
        }
    }

    /** Follows water off the end of a stream, down the outside of the land. */
    private void runOff(Sculpt s) {
        for (int[] spill : spills) {
            boolean[] seen = new boolean[n * n];
            ArrayList<int[]> front = new ArrayList<>();
            for (int x = spill[0] - spill[2]; x <= spill[0] + spill[2]; x++) {
                for (int z = spill[1] - spill[2]; z <= spill[1] + spill[2]; z++) {
                    if (water(x, z) != NONE && spilling(x, z)) front.add(new int[] {x, water(x, z), z});
                }
            }
            while (!front.isEmpty()) {
                int[] at = front.remove(front.size() - 1);
                for (int k = 0; k < 4; k++) {
                    int x = at[0] + (k == 0 ? 1 : k == 1 ? -1 : 0), z = at[2] + (k == 2 ? 1 : k == 3 ? -1 : 0);
                    if (!inside(x, z) || seen[index(x, z)] || water(x, z) != NONE || !s.v.isAir(x, at[1], z)) continue;
                    // Only down: a wide enough sheet, never sideways round the hill.
                    int y = at[1];
                    while (y > floor && s.v.isAir(x, y - 1, z)) y--;
                    if (at[1] - y < 1) continue;
                    seen[index(x, z)] = true;
                    for (int h = y; h <= at[1]; h++) s.set(x, h, z, FALLING);
                    if (y > floor + 2) front.add(new int[] {x, y, z});
                }
            }
        }
    }

    // ---- Lines ---------------------------------------------------------------------------------

    private static double along(double ax, double az, double bx, double bz, double x, double z) {
        double dx = bx - ax, dz = bz - az, len = dx * dx + dz * dz;
        return len == 0 ? 0 : Math.max(0, Math.min(1, ((x - ax) * dx + (z - az) * dz) / len));
    }

    private static double segment(double ax, double az, double bx, double bz, double x, double z) {
        double t = along(ax, az, bx, bz, x, z);
        return Math.hypot(x - ax - (bx - ax) * t, z - az - (bz - az) * t);
    }
}
