package com.killclaude.ranch.life;

import com.killclaude.ranch.Building;
import com.killclaude.ranch.play.PlaySpots;
import java.util.List;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;

/** What the games on the trampolines and the stage share. */
final class YardSpots {
    private YardSpots() {}

    /** Where the play thing has them now, at whatever level it stands, in the world. */
    static List<Vec3> of(Meadow meadow, Building building, PlaySpots.Place place) {
        return PlaySpots.of(building, meadow.stands(building), place).stream().map(spot -> meadow.world(spot.feet())).toList();
    }

    /** The yaw of one at {@code from} who looks at {@code to}. */
    static float facing(Vec3 from, Vec3 to) {
        return (float) Math.toDegrees(Math.atan2(from.x - to.x, to.z - from.z));
    }

    static void sound(Meadow meadow, Vec3 at, SoundEvent what, float volume, double pitch) {
        meadow.level.playSound(null, at.x, at.y, at.z, what, SoundSource.NEUTRAL, volume, (float) pitch);
    }
}
