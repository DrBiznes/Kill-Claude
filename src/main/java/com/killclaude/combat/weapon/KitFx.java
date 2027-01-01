package com.killclaude.combat.weapon;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/**
 * Server-sent particles and sounds for player attacks. Everything the player emits is teal: orange,
 * blue, purple and white belong to the enemy colour language (COMBAT_AND_ITEMS §1).
 */
public final class KitFx {
    private KitFx() {}

    public static final DustParticleOptions TEAL = new DustParticleOptions(new Vector3f(0.10f, 0.95f, 0.85f), 1.0f);
    public static final DustParticleOptions TEAL_SMALL = new DustParticleOptions(new Vector3f(0.10f, 0.95f, 0.85f), 0.6f);
    public static final DustParticleOptions TEAL_BIG = new DustParticleOptions(new Vector3f(0.20f, 1.00f, 0.90f), 1.6f);

    public static void particles(ServerLevel level, ParticleOptions particle, Vec3 pos, int count, double spread, double speed) {
        level.sendParticles(particle, pos.x, pos.y, pos.z, count, spread, spread, spread, speed);
    }

    /** Particles for everyone nearby except one player, who has already drawn them from prediction. */
    public static void particlesExcept(ServerLevel level, ServerPlayer except, ParticleOptions particle, Vec3 pos, int count,
                                       double spread, double speed) {
        for (ServerPlayer viewer : level.players()) {
            if (viewer != except) {
                level.sendParticles(viewer, particle, false, pos.x, pos.y, pos.z, count, spread, spread, spread, speed);
            }
        }
    }

    /** Heard by everyone nearby, including the entity itself if it is a player. */
    public static void sound(Entity at, SoundEvent sound, float volume, float pitch) {
        at.level().playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, soften(volume, 0.55f, 0.2f), pitch);
    }

    public static void sound(ServerLevel level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, soften(volume, 0.55f, 0.2f), pitch);
    }

    /** As {@link #sound}, for magic, which is held down harder. */
    public static void magic(Entity at, SoundEvent sound, float volume, float pitch) {
        at.level().playSound(null, at.getX(), at.getY(), at.getZ(), sound, SoundSource.PLAYERS, soften(volume, 0.3f, 0.15f), pitch);
    }

    public static void magic(ServerLevel level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, soften(volume, 0.3f, 0.15f), pitch);
    }

    /** Quiet sounds stay as they are; of what is over {@code knee} only a {@code part} is left. Past 2 it was all as loud anyway. */
    private static float soften(float volume, float knee, float part) {
        return volume <= knee ? volume : knee + (Math.min(volume, 2) - knee) * part;
    }
}
