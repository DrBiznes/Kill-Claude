package com.killclaude.physics.yacht;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The way a yacht runs: a closed line, so that going on always brings it back. Its height is where the top of the deck goes.
 * Everything along it is measured in blocks from its start.
 */
public final class Rut {
    private static final double STEP = 0.25;
    /** Half the deck's length and width, with room around it. */
    private static final double HALF_LONG = 5.3, HALF_WIDE = 3.3;
    /** From the top of the deck down to the sand. */
    private static final double DEEP = 1.4;
    /** The deck lies on the rut with its ends: it takes its slope from this far to either side. */
    private static final double LIES = 3.5;

    private final Vec3[] points;
    private final double length;
    /** Where the yacht can lie. The first is its home. */
    final double[] landings;

    /**
     * @param line     points along the way, about a block apart or closer; the last leads back to the first
     * @param landings how far along each landing is, as a share of the whole; the first is 0
     */
    public Rut(List<Vec3> line, double... landings) {
        double[] sum = new double[line.size() + 1];
        for (int i = 0; i < line.size(); i++) sum[i + 1] = sum[i] + line.get(i).distanceTo(line.get((i + 1) % line.size()));
        length = sum[line.size()];
        points = new Vec3[(int) Math.round(length / STEP)];
        int from = 0;
        for (int i = 0; i < points.length; i++) {
            double at = length * i / points.length;
            while (sum[from + 1] < at) from++;
            points[i] = line.get(from).lerp(line.get((from + 1) % line.size()), (at - sum[from]) / Math.max(1.0e-9, sum[from + 1] - sum[from]));
        }
        this.landings = new double[landings.length];
        for (int i = 0; i < landings.length; i++) this.landings[i] = landings[i] * length;
    }

    public double length() {
        return length;
    }

    public double landing(int which) {
        return landings[which];
    }

    /** The same place, counted from 0 to the length. */
    double wrap(double s) {
        double in = s % length;
        return in < 0 ? in + length : in;
    }

    /** How far it is from one place to another, going forward. */
    double ahead(double from, double to) {
        return wrap(to - from);
    }

    public Vec3 at(double s) {
        double i = wrap(s) / length * points.length;
        int low = (int) i;
        return points[low % points.length].lerp(points[(low + 1) % points.length], i - low);
    }

    private Vec3 along(double s) {
        return at(s + LIES).subtract(at(s - LIES));
    }

    /** Turn round Y that points z+ along the way, in radians. */
    public double yaw(double s) {
        Vec3 way = along(s);
        return Math.atan2(way.x, way.z);
    }

    /** Rise per block of way. */
    public double slope(double s) {
        Vec3 way = along(s);
        return way.y / way.horizontalDistance();
    }

    /** To the right of someone going along it, level. */
    public Vec3 right(double s) {
        Vec3 way = along(s).multiply(1, 0, 1).normalize();
        return new Vec3(-way.z, 0, way.x);
    }

    /** How high the sand may reach in each column the yacht passes over: {@code (x, z)} to a height. Keep everything over it clear for 11 blocks. */
    public Map<Long, Double> floor() {
        Map<Long, Double> out = new HashMap<>();
        for (double s = 0; s < length; s += 0.5) {
            Vec3 middle = at(s), right = right(s), ahead = new Vec3(right.z, 0, -right.x);
            double slope = slope(s);
            for (double u = -HALF_LONG; u <= HALF_LONG; u += 0.45) {
                for (double w = -HALF_WIDE; w <= HALF_WIDE; w += 0.45) {
                    Vec3 at = middle.add(ahead.scale(u)).add(right.scale(w));
                    out.merge(column((int) Math.floor(at.x), (int) Math.floor(at.z)), middle.y + slope * u - DEEP, Math::min);
                }
            }
        }
        return out;
    }

    /** Blocks the yacht would run into, from under its deck to the top of its mast, at most a dozen. For tests: a rut that is clear gives none. */
    public List<String> inTheWay(BlockGetter level) {
        Map<BlockPos, String> out = new LinkedHashMap<>();
        for (double s = 0; s < length && out.size() < 12; s += 0.5) {
            Vec3 middle = at(s), right = right(s), ahead = new Vec3(right.z, 0, -right.x);
            double slope = slope(s);
            for (double u = -4.6; u <= 4.6; u += 0.4) for (double w = -2.6; w <= 2.6; w += 0.4) for (double y = -1.05; y < 10; y += 0.5) {
                BlockPos pos = BlockPos.containing(middle.add(ahead.scale(u)).add(right.scale(w)).add(0, slope * u + y, 0));
                VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos);
                if (!shape.isEmpty() && middle.y + slope * u + y < pos.getY() + shape.max(Direction.Axis.Y)) {
                    out.putIfAbsent(pos, pos.toShortString() + " " + level.getBlockState(pos).getBlock().getDescriptionId() + " at " + Math.round(s));
                }
            }
        }
        return List.copyOf(out.values());
    }

    public static long column(int x, int z) {
        return (long) x << 32 | z & 0xffffffffL;
    }
}
