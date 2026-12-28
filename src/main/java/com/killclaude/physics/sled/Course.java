package com.killclaude.physics.sled;

import com.killclaude.physics.yacht.Rut;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * How high a sled's way is, over a line drawn on the map. All of it in blocks along that line, from the bottom station.
 *
 * @param low    the deck at the bottom station
 * @param high   the deck at the top station
 * @param top    where the top station is
 * @param upFrom where the tow leaves the level
 * @param upTo   where it is up
 * @param falls  from the top on: {share of the ride, share of the drop that is left}
 * @param drops  steps to fly from, on straight pieces: {where, how high, how long}
 */
public record Course(double low, double high, double top, double upFrom, double upTo, double[][] falls, double[][] drops) {
    /** @param flat a closed line, half a block or less from point to point */
    public Rut rut(List<Vec3> flat) {
        double[] along = new double[flat.size() + 1];
        for (int i = 0; i < flat.size(); i++) along[i + 1] = along[i] + flat.get(i).distanceTo(flat.get((i + 1) % flat.size()));
        List<Vec3> line = new ArrayList<>();
        // Along a slope the way is a little longer than on the map.
        double way = 0, all = 0;
        for (int i = 0; i < flat.size(); i++) line.add(new Vec3(flat.get(i).x, height(along[i], along[flat.size()]), flat.get(i).z));
        for (int i = 0; i < flat.size(); i++) {
            if (along[i] < top) way = all;
            all += line.get(i).distanceTo(line.get((i + 1) % flat.size()));
        }
        return new Rut(line, 0, way / all);
    }

    private double height(double s, double all) {
        if (s < top) return Mth.lerp(soft((s - upFrom) / (upTo - upFrom)), low, high);
        double share = (s - top) / (all - top), left = 0, slopes = high - low;
        for (double[] drop : drops) {
            left += drop[1] * (1 + Math.cos(Math.PI * Math.clamp((s - drop[0]) / drop[2], 0, 1))) / 2;
            slopes -= drop[1];
        }
        for (int i = 1; i < falls.length; i++) {
            if (share > falls[i][0]) continue;
            double part = (share - falls[i - 1][0]) / (falls[i][0] - falls[i - 1][0]);
            return low + left + slopes * Mth.lerp(soft(part), falls[i - 1][1], falls[i][1]);
        }
        return low;
    }

    /** From 0 to 1 with a short bend at either end, so that the middle isn't much steeper than all of it. */
    private static double soft(double t) {
        double in = Math.clamp(t, 0, 1), bend = 0.15, steep = 1 / (1 - bend);
        if (in < bend) return steep * in * in / (2 * bend);
        if (in > 1 - bend) return 1 - steep * (1 - in) * (1 - in) / (2 * bend);
        return steep * (in - bend / 2);
    }
}
