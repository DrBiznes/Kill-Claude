package com.killclaude.motion.client;

import com.killclaude.world.tube.TubePath;
import com.killclaude.world.tube.TubeRideEntity;
import com.zigythebird.playeranimcore.animation.AnimationData;
import com.zigythebird.playeranimcore.animation.layered.modifier.AdjustmentModifier.PartModifier;
import com.zigythebird.playeranimcore.math.Vec3f;
import java.util.Optional;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Turns somebody in a mail tube along the pipe: the animation lies flat and looks ahead, this points it. */
final class TubePose {
    private TubePose() {}

    /** Blocks before and behind them that say where the pipe goes. */
    private static final double SPAN = 0.7;
    /** The animation turns about this height above the feet. */
    private static final double MIDDLE = 0.75;

    private static Vec3 way(TubePath path, double at) {
        return path.at(Math.min(path.length, at + SPAN)).subtract(path.at(Math.max(0, at - SPAN))).normalize();
    }

    /** Only the drawn body turns. Where they look is theirs. */
    static void face(AbstractClientPlayer player, float partialTick) {
        if (!(player.getVehicle() instanceof TubeRideEntity ride) || ride.path() == null) return;
        Vec3 way = way(ride.path(), ride.along(partialTick));
        // Straight up or down has no side to face: they keep the one they had.
        if (way.horizontalDistanceSqr() > 0.01) player.yBodyRot = player.yBodyRotO = (float) Math.toDegrees(Mth.atan2(-way.x, way.z));
    }

    static Optional<PartModifier> body(AbstractClientPlayer player, AnimationData data) {
        if (!(player.getVehicle() instanceof TubeRideEntity ride) || ride.path() == null) return Optional.empty();
        float partialTick = data == null ? 1 : data.getPartialTick();
        double along = ride.along(partialTick);
        Vec3 way = way(ride.path(), along), middle = ride.path().at(along);
        float up = (float) Math.atan2(way.y, way.horizontalDistance());
        double lift = middle.y - MIDDLE - Mth.lerp(partialTick, player.yo, player.getY());
        return Optional.of(new PartModifier(new Vec3f(-up, 0, 0), new Vec3f(0, (float) lift * 16, 0)));
    }
}
