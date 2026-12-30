package com.killclaude.physics.slide;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * The way a slide goes, from top to bottom, and the ice it is made of. Bends are banked for the speed a sled has there. Along most of
 * it the ice curls up at both sides; where it doesn't, a sled can go over the edge.
 */
public final class Chute {
    private static final double STEP = 0.25;
    /** The speed the banks are laid for, and the steepest of them. */
    private static final double SPEED = 13, MOST_BANK = 0.42, GRAVITY = 20;
    /** The outermost of the floor that curls up, and how far up it gets. */
    private static final double CURL = 2.2, CURL_HIGH = 1.8;
    private static final double BOOST_HALF = 2.6;

    /** What the ice is like from a point to the next: with a curled edge on both sides, without one on the left, the right or either, not there at all, or with a strip that pushes. */
    public enum Kind { WALLED, OPEN_LEFT, OPEN_RIGHT, OPEN, GAP, BOOST }

    /** @param half half the width of the ice here */
    public record Point(double x, double y, double z, double half, Kind kind) {
        public Point(double x, double y, double z, double half) {
            this(x, y, z, half, Kind.WALLED);
        }
    }

    private final Vec3[] line;
    private final double[] half, bank;
    private final Kind[] kinds;

    public Chute(List<Point> points) {
        List<Vec3> at = new ArrayList<>();
        List<Double> wide = new ArrayList<>();
        List<Kind> edges = new ArrayList<>();
        for (int i = 0; i + 1 < points.size(); i++) {
            Point a = points.get(Math.max(0, i - 1)), b = points.get(i), c = points.get(i + 1), d = points.get(Math.min(points.size() - 1, i + 2));
            int steps = Math.max(1, (int) Math.ceil(Math.hypot(c.x - b.x, c.z - b.z) / STEP));
            for (int k = 0; k < steps; k++) {
                float t = (float) k / steps;
                at.add(new Vec3(Mth.catmullrom(t, (float) a.x, (float) b.x, (float) c.x, (float) d.x), Mth.catmullrom(t, (float) a.y, (float) b.y, (float) c.y, (float) d.y),
                        Mth.catmullrom(t, (float) a.z, (float) b.z, (float) c.z, (float) d.z)));
                wide.add(Mth.lerp(t, b.half, c.half));
                edges.add(b.kind);
            }
        }
        line = at.toArray(Vec3[]::new);
        half = wide.stream().mapToDouble(d -> d).toArray();
        kinds = edges.toArray(Kind[]::new);
        double[] raw = new double[line.length];
        for (int i = 0; i < line.length; i++) raw[i] = Math.clamp(SPEED * SPEED * bend(i) / GRAVITY, -MOST_BANK, MOST_BANK);
        bank = new double[line.length];
        int reach = (int) (4 / STEP);
        for (int i = 0; i < line.length; i++) {
            double sum = 0;
            for (int k = -reach; k <= reach; k++) sum += raw[Math.clamp(i + k, 0, line.length - 1)];
            bank[i] = sum / (2 * reach + 1);
        }
    }

    private Chute(Vec3[] line, double[] half, double[] bank, Kind[] kinds) {
        this.line = line;
        this.half = half;
        this.bank = bank;
        this.kinds = kinds;
    }

    /** The same chute somewhere else. */
    public Chute moved(Vec3 by) {
        return new Chute(java.util.Arrays.stream(line).map(by::add).toArray(Vec3[]::new), half, bank, kinds);
    }

    /** The box round all of it, with some room over it. */
    public AABB room() {
        AABB box = new AABB(line[0], line[0]);
        for (Vec3 p : line) box = box.minmax(new AABB(p, p));
        return box.inflate(8, 3, 8).expandTowards(0, 8, 0);
    }

    public double length() {
        return (line.length - 1) * STEP;
    }

    private int index(double s) {
        return Math.clamp((int) Math.round(s / STEP), 0, line.length - 1);
    }

    public Kind kind(double s) {
        return kinds[index(s)];
    }

    /** The middle of the ice, so far along. */
    public Vec3 at(double s) {
        return line[index(s)];
    }

    public double half(double s) {
        return half[index(s)];
    }

    private Vec3 along(int i) {
        return line[Math.min(line.length - 1, i + 6)].subtract(line[Math.max(0, i - 6)]);
    }

    /** Down the slide, level. */
    public Vec3 ahead(double s) {
        return along(index(s)).multiply(1, 0, 1).normalize();
    }

    public Vec3 right(double s) {
        Vec3 way = ahead(s);
        return new Vec3(-way.z, 0, way.x);
    }

    /** Turn round Y that points z+ down the slide, in radians. */
    public double yaw(double s) {
        Vec3 way = ahead(s);
        return Math.atan2(way.x, way.z);
    }

    /** Fall per block of way. */
    public double steep(double s) {
        Vec3 way = along(index(s));
        return -way.y / way.horizontalDistance();
    }

    /** How much it turns left per block, in radians. */
    public double bend(double s) {
        return bend(index(s));
    }

    private double bend(int i) {
        Vec3 a = along(Math.max(0, i - 8)), b = along(Math.min(line.length - 1, i + 8));
        double turn = Math.atan2(b.x, b.z) - Math.atan2(a.x, a.z);
        return Math.atan2(Math.sin(turn), Math.cos(turn)) / (16 * STEP);
    }

    /** How far along the nearest place of it is, looking on from a place that was near a moment ago. Below 0: look everywhere. */
    public double nearest(Vec3 to, double from) {
        int best = 0, low = from < 0 ? 0 : index(from - 15), high = from < 0 ? line.length - 1 : index(from + 25);
        double least = 1e9;
        for (int i = low; i <= high; i++) {
            double d = line[i].distanceToSqr(to);
            if (d < least) {
                least = d;
                best = i;
            }
        }
        return best * STEP;
    }

    /** Whether another part of it, further down than {@code along}, is within a few blocks of this column below {@code y}. */
    public boolean under(BlockPos column, int y, double along) {
        for (int i = index(along + 30); i < line.length; i += 4) {
            if (line[i].y < y && Math.hypot(line[i].x - column.getX(), line[i].z - column.getZ()) < half[i] + 2) return true;
        }
        return false;
    }

    /** As points for a road under it: x, z and height. */
    public double[][] road(double from, double to, double under) {
        List<double[]> out = new ArrayList<>();
        for (double s = from; s <= to; s += 6) out.add(new double[] {at(s).x, at(s).z, at(s).y - under});
        return out.toArray(double[][]::new);
    }

    /** The height of the ice, so far along and so far to the right of its middle. */
    public double height(double s, double w) {
        int i = index(s);
        double in = Math.max(0, Math.abs(w) - (half[i] - CURL)) / CURL;
        boolean edge = switch (kinds[i]) {
            case WALLED, BOOST -> true;
            case OPEN_LEFT -> w > 0;
            case OPEN_RIGHT -> w < 0;
            case OPEN, GAP -> false;
        };
        return line[i].y + bank[i] * w + (edge ? CURL_HIGH * in * in : 0);
    }

    /**
     * @param boost it pushes
     * @param way   the side of a block the way goes on to here
     */
    public record Column(double y, boolean boost, net.minecraft.core.Direction way) {}

    /** Every column of the ice between two places along it, {@code BlockPos.asLong} at height 0, to how high it is. */
    public Map<Long, Column> floor(double from, double to) {
        Map<Long, double[]> near = new HashMap<>();
        int first = index(from), last = index(to), over = (int) (12 / STEP);
        for (int i = Math.max(0, first - over); i <= Math.min(line.length - 1, last + over); i++) {
            Vec3 right = right(i * STEP);
            for (double w = -half[i]; w <= half[i]; w += 0.4) {
                Vec3 p = line[i].add(right.scale(w));
                long key = BlockPos.asLong(Mth.floor(p.x), 0, Mth.floor(p.z));
                // The column's own middle, seen from the nearest part of the way.
                double dx = Mth.floor(p.x) + 0.5 - line[i].x, dz = Mth.floor(p.z) + 0.5 - line[i].z, d = dx * dx + dz * dz;
                double[] had = near.get(key);
                if (had != null && had[0] <= d) continue;
                double side = dx * right.x + dz * right.z;
                near.put(key, new double[] {d, height(i * STEP, Math.clamp(side, -half[i], half[i])), i, side});
            }
        }
        Map<Long, Column> out = new HashMap<>();
        near.forEach((key, v) -> {
            int i = (int) v[2];
            if (i >= first && (i < last || last == line.length - 1) && kinds[i] != Kind.GAP) {
                Vec3 on = ahead(i * STEP);
                out.put(key, new Column(v[1], kinds[i] == Kind.BOOST && Math.abs(v[3]) < BOOST_HALF, net.minecraft.core.Direction.getNearest(on.x, 0, on.z)));
            }
        });
        return out;
    }

    /**
     * Lays the ice.
     *
     * @param foot  how many blocks of snow go under it
     * @param clear how much room is made over it
     */
    public void build(int foot, int clear, BiConsumer<BlockPos, BlockState> set) {
        BlockState air = Blocks.AIR.defaultBlockState(), ice = SlideModule.ICE.get().defaultBlockState(), boost = SlideModule.BOOST.get().defaultBlockState();
        // From the bottom up, a piece at a time: where the way passes over itself, both stay.
        double piece = 20;
        for (double from = Math.floor(length() / piece) * piece; from >= 0; from -= piece) floor(from, Math.min(length(), from + piece)).forEach((column, at) -> {
            int x = BlockPos.getX(column), z = BlockPos.getZ(column), eighths = (int) Math.round(at.y * 8), full = Math.floorDiv(eighths - 1, 8), layers = eighths - full * 8;
            for (int i = 1; i <= clear; i++) set.accept(new BlockPos(x, full + i, z), air);
            set.accept(new BlockPos(x, full, z), (at.boost ? boost.setValue(BoostBlock.FACING, at.way) : ice).setValue(IceBlock.LAYERS, layers));
            for (int i = 1; i <= foot; i++) set.accept(new BlockPos(x, full - i, z), (i == 1 ? Blocks.BLUE_ICE : Blocks.SNOW_BLOCK).defaultBlockState());
        });
    }
}
