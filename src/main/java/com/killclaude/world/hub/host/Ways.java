package com.killclaude.world.hub.host;

import com.killclaude.rooms.content.hub.Homestead;
import com.killclaude.rooms.level.Site;
import com.killclaude.rooms.sculpt.Volume;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The hub's roads as a net to walk along. Worked out from the plan, so he can be on his way where no chunk is loaded. */
public final class Ways {
    /** From one point of a road to the next, and how near two roads come where one can cross over. */
    static final double STEP = 4;
    private static final double MEET = 6;

    private final List<Vec3> points = new ArrayList<>();
    private final List<List<Integer>> next = new ArrayList<>();

    public Ways(Site site) {
        List<Integer> road = new ArrayList<>();
        for (int r = 0; r < Homestead.ROADS.size(); r++) {
            double[][] line = Homestead.ROADS.get(r).points();
            int last = -1;
            for (int i = 0; i + 1 < line.length; i++) {
                double[] a = line[i], b = line[i + 1];
                int n = Math.max(1, (int) Math.round(Math.hypot(b[0] - a[0], b[1] - a[1]) / STEP));
                for (int k = i == 0 ? 0 : 1; k <= n; k++) {
                    double t = (double) k / n;
                    Vec3 at = ground(site, a[0] + (b[0] - a[0]) * t + 0.5, a[2] + (b[2] - a[2]) * t + 1, a[1] + (b[1] - a[1]) * t + 0.5);
                    if (at == null) continue;
                    points.add(at);
                    next.add(new ArrayList<>());
                    road.add(r);
                    int here = points.size() - 1;
                    if (last >= 0) join(last, here);
                    last = here;
                }
            }
        }
        for (int i = 0; i < points.size(); i++) {
            for (int j = i + 1; j < points.size(); j++) {
                Vec3 d = points.get(j).subtract(points.get(i));
                if (!road.get(i).equals(road.get(j)) && d.horizontalDistance() < MEET && Math.abs(d.y) < 3) join(i, j);
            }
        }
    }

    private void join(int a, int b) {
        next.get(a).add(b);
        next.get(b).add(a);
    }

    public List<Vec3> points() {
        return points;
    }

    private int nearest(Vec3 to) {
        int best = 0;
        for (int i = 1; i < points.size(); i++) if (far(points.get(i), to) < far(points.get(best), to)) best = i;
        return best;
    }

    /** Heights count more: a road below a cliff is not near. */
    private static double far(Vec3 a, Vec3 b) {
        double dy = (a.y - b.y) * 3;
        return (a.x - b.x) * (a.x - b.x) + dy * dy + (a.z - b.z) * (a.z - b.z);
    }

    /** From one place to another along the roads, the goal last and the start left out. Straight there when that is shorter than getting to the road. */
    public List<Vec3> way(Vec3 from, Vec3 to) {
        int start = nearest(from), end = nearest(to);
        LinkedList<Vec3> out = new LinkedList<>();
        out.add(to);
        if (from.distanceTo(to) < Math.max(12, from.distanceTo(points.get(start)))) return out;
        double[] cost = new double[points.size()];
        int[] back = new int[points.size()];
        boolean[] done = new boolean[points.size()];
        Arrays.fill(cost, Double.MAX_VALUE);
        cost[start] = 0;
        back[start] = -1;
        while (true) {
            int at = -1;
            for (int i = 0; i < cost.length; i++) if (!done[i] && cost[i] < Double.MAX_VALUE && (at < 0 || cost[i] < cost[at])) at = i;
            if (at < 0 || at == end) break;
            done[at] = true;
            for (int n : next.get(at)) {
                double c = cost[at] + points.get(at).distanceTo(points.get(n));
                if (c >= cost[n]) continue;
                cost[n] = c;
                back[n] = at;
            }
        }
        // Roads that don't meet: he gets there all the same.
        if (cost[end] < Double.MAX_VALUE) for (int at = end; at >= 0; at = back[at]) out.addFirst(points.get(at));
        return out;
    }

    /** Along the roads, in blocks. */
    static double length(Vec3 from, List<Vec3> way) {
        double sum = 0;
        for (Vec3 to : way) {
            sum += from.distanceTo(to);
            from = to;
        }
        return sum;
    }

    /** The nearest place over or under this one where a person can stand, or null. Level coordinates, like everything from the plan. */
    public static @Nullable Vec3 ground(Site site, double x, double y, double z) {
        Volume v = site.volume;
        int bx = (int) Math.floor(x), by = (int) Math.floor(y), bz = (int) Math.floor(z);
        for (int k = 0; k <= 12; k++) {
            int feet = by + (k % 2 == 0 ? -k / 2 : (k + 1) / 2);
            if (v.isOpen(bx, feet - 1, bz) || !v.isOpen(bx, feet + 1, bz)) continue;
            // On a half step the feet are inside its block.
            double top = v.isOpen(bx, feet, bz) ? top(v.at(bx, feet - 1, bz)) - 1 : top(v.at(bx, feet, bz));
            if (top > 0.6 || top < -0.6 || !v.at(bx, feet, bz).getFluidState().isEmpty()) continue;
            if (top > 0 && !v.isOpen(bx, feet + 2, bz)) continue;
            return new Vec3(bx + 0.5, feet + top, bz + 0.5);
        }
        return null;
    }

    private static double top(BlockState state) {
        return state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).max(Direction.Axis.Y);
    }
}
