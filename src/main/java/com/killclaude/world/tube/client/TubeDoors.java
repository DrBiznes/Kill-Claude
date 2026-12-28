package com.killclaude.world.tube.client;

import com.killclaude.world.tube.MailmanEntity;
import com.killclaude.world.tube.TubeNet;
import com.killclaude.world.tube.TubePath;
import com.killclaude.world.tube.TubeRideEntity;
import java.util.List;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The cabins' doors: open for whoever comes near, shut while somebody goes up or comes down. Looks alone, so every client works them by itself. */
final class TubeDoors {
    private TubeDoors() {}

    /** How near you are when one opens, for the mailman from his place beside it, and how much it moves in a tick. */
    private static final double NEAR = 4.2, HIS = 2.2, SPEED = 0.17;
    /** On the way up or down, how far from the floor somebody is while it is shut, and how near the floor it opens for them. */
    private static final double INSIDE = 7, LETS_OUT = 1.1;

    private static double[] open = {};
    private static boolean[] wanted = {};
    private static double last;

    static double open(int stop) {
        return stop < open.length ? Mth.smoothstep(open[stop]) : 0;
    }

    static void move(ClientLevel level, TubeNet net, List<TubeRideEntity> rides, double time, float partial) {
        int n = net.stops().size();
        if (open.length != n) {
            open = new double[n];
            wanted = new boolean[n];
        }
        double step = Mth.clamp(time - last, 0, 5) * SPEED;
        last = time;
        for (int i = 0; i < n; i++) {
            Vec3 feet = net.stops().get(i).feet();
            boolean want = !shut(rides, i, partial) && !level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(feet, 9, 4, 9),
                    e -> !e.isSpectator() && !e.isPassenger() && e.position().distanceTo(feet) < (e instanceof MailmanEntity ? HIS : NEAR)).isEmpty();
            if (want != wanted[i]) {
                wanted[i] = want;
                level.playLocalSound(feet.x, feet.y + 1, feet.z, want ? SoundEvents.COPPER_DOOR_OPEN : SoundEvents.COPPER_DOOR_CLOSE, SoundSource.BLOCKS, 0.5f, 1.3f, false);
            }
            open[i] = Mth.clamp(open[i] + (want ? step : -step), 0, 1);
        }
    }

    private static boolean shut(List<TubeRideEntity> rides, int stop, float partial) {
        for (TubeRideEntity ride : rides) {
            List<Integer> route = ride.route();
            TubePath path = ride.path();
            if (path == null || route.isEmpty()) continue;
            double gone = ride.along(partial), left = path.length - gone;
            if (route.getFirst() == stop && gone < INSIDE || route.getLast() == stop && left < INSIDE && left > LETS_OUT) return true;
        }
        return false;
    }
}
