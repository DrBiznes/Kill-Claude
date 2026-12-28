package com.killclaude.world.tube;

import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The map on a station's wall, flat: where on it every stop and every bit of land lies, in blocks from its middle, right and
 * up. North is up at every station. Whoever aims at a stop's mark or its name picks it.
 */
public final class TubeMap {
    /** Free for the title above, the text below, and the coast all round. */
    private static final double ABOVE = 0.62, BELOW = 0.88, SIDE = 0.92;
    /** How near a mark has to be to be meant, and how far below it its name begins. */
    private static final double REACH = 0.34;
    public static final double NAME = 0.09;

    private final double midX, midZ, scaleX, scaleZ;
    private final List<Vec3> stops;

    public TubeMap(TubeNet net) {
        var x = net.stops().stream().mapToDouble(s -> s.feet().x).summaryStatistics();
        var z = net.stops().stream().mapToDouble(s -> s.feet().z).summaryStatistics();
        midX = (x.getMin() + x.getMax()) / 2;
        midZ = (z.getMin() + z.getMax()) / 2;
        // Stretched to the board, as maps of an underground are.
        scaleX = (TubeStation.WIDE - 2 * SIDE) / Math.max(1, x.getMax() - x.getMin());
        scaleZ = (TubeStation.TALL - ABOVE - BELOW) / Math.max(1, z.getMax() - z.getMin());
        stops = net.stops().stream().map(s -> new Vec3(right(s.feet().x), up(s.feet().z), 0)).toList();
    }

    public double right(double x) {
        return (x - midX) * scaleX;
    }

    public double up(double z) {
        return (midZ - z) * scaleZ + (BELOW - ABOVE) / 2;
    }

    /** The other way round: what is east of the net's corner and south of it at a place on the map. */
    public double x(double right) {
        return right / scaleX + midX;
    }

    public double z(double up) {
        return midZ - (up - (BELOW - ABOVE) / 2) / scaleZ;
    }

    public Vec3 stop(int index) {
        return stops.get(index);
    }

    /** The stop somebody means who points there, or -1. Never the one they are at. */
    public int aimedAt(double right, double up, int here) {
        int best = -1;
        double near = REACH;
        for (int i = 0; i < stops.size(); i++) {
            // Its name belongs to it, which hangs a little lower than the mark.
            double off = Math.hypot((right - stops.get(i).x) * 0.8, up - stops.get(i).y + NAME / 2);
            if (i == here || off >= near) continue;
            near = off;
            best = i;
        }
        return best;
    }

    /** Where a look meets the map of a stop, as right and up of its middle. Null if it doesn't, or from too far away. */
    public static @Nullable Vec3 meets(TubeNet.Stop stop, Vec3 eye, Vec3 look) {
        Vec3 normal = Vec3.atLowerCornerOf(stop.faces().getNormal()), middle = TubeStation.map(stop);
        double towards = -look.dot(normal), far = eye.subtract(middle).dot(normal) / towards;
        if (towards <= 0.05 || far <= 0 || far > 7.5) return null;
        Vec3 off = eye.add(look.scale(far)).subtract(middle);
        double right = off.dot(stop.right());
        return Math.abs(right) > TubeStation.WIDE / 2 || Math.abs(off.y) > TubeStation.TALL / 2 ? null : new Vec3(right, off.y, 0);
    }
}
