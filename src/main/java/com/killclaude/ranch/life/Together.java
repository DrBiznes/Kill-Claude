package com.killclaude.ranch.life;

import com.killclaude.rooms.content.hub.HubRanch;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Small things that the ideas done together all need: places beside the middle of the meadow, sounds, notes and specks. */
final class Together {
    private Together() {}

    /** So far east and south of the middle of the meadow, on the ground, in the world. */
    static Vec3 ground(Meadow meadow, double east, double south) {
        return meadow.floor(meadow.world(HubRanch.MIDDLE.add(east, 0, south)));
    }

    /** The yaw of one that stands at {@code from} and looks at {@code to}. */
    static float yaw(Vec3 from, Vec3 to) {
        return (float) Math.toDegrees(Math.atan2(from.x - to.x, to.z - from.z));
    }

    static void sound(Meadow meadow, Vec3 at, SoundEvent what, float volume, float pitch) {
        meadow.level.playSound(null, at.x, at.y, at.z, what, SoundSource.NEUTRAL, volume, pitch);
    }

    /** The pitch of a note block tuned to that step, 0 to 24. */
    static float pitch(int step) {
        return (float) Math.pow(2, (step - 12) / 12.0);
    }

    /** A coloured note over somebody's head. */
    static void noteOver(Meadow meadow, Vec3 at, int step) {
        meadow.level.sendParticles(ParticleTypes.NOTE, at.x, at.y + 1.2, at.z, 0, (step % 24) / 24.0, 0, 0, 1);
    }

    static void speck(Meadow meadow, Vec3 at, int rgb, int count, double spread) {
        particles(meadow, new DustParticleOptions(new Vector3f((rgb >> 16 & 255) / 255f, (rgb >> 8 & 255) / 255f, (rgb & 255) / 255f), 1.0f), at, count, spread);
    }

    static void particles(Meadow meadow, ParticleOptions what, Vec3 at, int count, double spread) {
        meadow.level.sendParticles(what, at.x, at.y, at.z, count, spread, spread, spread, 0.02);
    }
}
