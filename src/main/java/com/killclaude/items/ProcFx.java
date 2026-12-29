package com.killclaude.items;

import com.killclaude.KillClaude;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * What you see when an item goes off (docs/COMBAT_AND_ITEMS.md §3d). Four particles of our own, all teal and all drawn at full
 * light, so that they show in a cave as well as in the sun: vanilla's dust takes the light of where it is. How each looks is
 * {@code items/client/ProcParticle}.
 *
 * <p>What hits somebody (a missile, lightning, a blast) is sent to everyone near. What only tells you that your own item
 * worked ({@link #own}) is sent to you alone: four players' small cues at once would be noise.
 */
public final class ProcFx {
    private ProcFx() {}

    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, KillClaude.MODID);

    /** A bright point that lasts three ticks: a missile's head, and where something struck. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BOLT = PARTICLES.register("proc_bolt", () -> new SimpleParticleType(false));
    /** A smaller one that lasts four: a row of them is a stroke of lightning. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> ARC = PARTICLES.register("proc_arc", () -> new SimpleParticleType(false));
    /** Flies where it is sent, slows and goes out. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPARK = PARTICLES.register("proc_spark", () -> new SimpleParticleType(false));
    /** A ring that lies flat and grows to a radius: the area something reached. Its x speed is that radius in blocks. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> RING = PARTICLES.register("proc_ring", () -> new SimpleParticleType(false));

    static void init(IEventBus modBus) {
        PARTICLES.register(modBus);
    }

    /** How far from its owner a stroke of light begins: any nearer and it fills their own screen. */
    public static final double CLEAR_OF_EYES = 1.6;

    /** A stroke of light that leaves somebody: it begins a little way off. */
    public static void arcFrom(ServerLevel level, Vec3 body, Vec3 to) {
        Vec3 path = to.subtract(body);
        if (path.length() > CLEAR_OF_EYES + 0.3) arc(level, body.add(path.normalize().scale(CLEAR_OF_EYES)), to);
    }

    /** A straight stroke of light. */
    public static void arc(ServerLevel level, Vec3 from, Vec3 to) {
        int points = Math.max(1, (int) Math.ceil(from.distanceTo(to) / 0.25));
        for (int i = 1; i <= points; i++) one(level, null, ARC.get(), from.lerp(to, i / (double) points), Vec3.ZERO);
    }

    /** One tick of a missile's flight: its head, and what it leaves behind. */
    public static void missile(ServerLevel level, Vec3 from, Vec3 to) {
        one(level, null, BOLT.get(), to, Vec3.ZERO);
        Vec3 back = from.subtract(to).scale(0.08);
        for (int i = 0; i < 3; i++) {
            Vec3 at = to.lerp(from, i / 3.0);
            one(level, null, SPARK.get(), at, back.add(jitter(level, 0.015)));
        }
    }

    /** Sparks to all sides. */
    public static void burst(ServerLevel level, Vec3 at, int count, double speed) {
        burst(level, null, at, count, speed);
    }

    /** The area something reached, at the height of {@code at}. */
    public static void ring(ServerLevel level, Vec3 at, double radius) {
        one(level, null, RING.get(), at, new Vec3(radius, 0, 0));
    }

    /** Where something of yours struck: a point of light and sparks. */
    public static void strike(ServerLevel level, Vec3 at, int sparks) {
        one(level, null, BOLT.get(), at, Vec3.ZERO);
        burst(level, null, at, sparks, 0.22);
    }

    /** Sparks that only the owner sees. */
    public static void own(ServerPlayer owner, Vec3 at, int count, double speed) {
        burst(owner.serverLevel(), owner, at, count, speed);
    }

    /** Sparks that rise, for the owner alone. */
    public static void ownRising(ServerPlayer owner, Vec3 at, int count, double spread) {
        ServerLevel level = owner.serverLevel();
        for (int i = 0; i < count; i++) {
            one(level, owner, SPARK.get(), at.add(jitter(level, spread)), new Vec3(0, 0.12 + level.random.nextDouble() * 0.08, 0));
        }
    }

    /** A stroke of light for the owner alone. */
    public static void ownArc(ServerPlayer owner, Vec3 from, Vec3 to) {
        int points = Math.max(1, (int) Math.ceil(from.distanceTo(to) / 0.5));
        for (int i = 1; i <= points; i++) one(owner.serverLevel(), owner, ARC.get(), from.lerp(to, i / (double) points), Vec3.ZERO);
    }

    /**
     * A piece of a shield between the owner and where a hit came from, for the owner alone: something they carry took part of it.
     *
     * @param toward where it came from, or null when nobody knows
     * @param share  how much of the hit was taken off, 0 to 1
     */
    public static void ownGuard(ServerPlayer owner, @org.jetbrains.annotations.Nullable Vec3 toward, double share) {
        Vec3 eye = owner.getEyePosition();
        Vec3 way = toward == null ? owner.getLookAngle() : toward.subtract(eye);
        way = new Vec3(way.x, 0, way.z);
        if (way.lengthSqr() < 1.0e-4) way = owner.getLookAngle();
        way = way.normalize();
        // Far enough to be small on their own screen, and below the crosshair.
        Vec3 side = new Vec3(-way.z, 0, way.x), middle = owner.position().add(0, 1.0, 0);
        int half = 1 + (int) Math.round(2 * Math.min(1, share));
        for (int i = -half; i <= half; i++) {
            double a = i * 0.11;
            Vec3 at = middle.add(way.scale(Math.cos(a) * 2.4)).add(side.scale(Math.sin(a) * 2.4)).add(0, -0.04 * i * i, 0);
            one(owner.serverLevel(), owner, ARC.get(), at, Vec3.ZERO);
        }
    }

    private static void burst(ServerLevel level, @org.jetbrains.annotations.Nullable ServerPlayer only, Vec3 at, int count, double speed) {
        for (int i = 0; i < count; i++) {
            Vec3 way = new Vec3(level.random.nextGaussian(), level.random.nextGaussian(), level.random.nextGaussian());
            if (way.lengthSqr() < 1.0e-4) continue;
            one(level, only, SPARK.get(), at, way.normalize().scale(speed * (0.6 + 0.4 * level.random.nextDouble())));
        }
    }

    private static Vec3 jitter(ServerLevel level, double size) {
        return new Vec3(level.random.nextGaussian() * size, level.random.nextGaussian() * size, level.random.nextGaussian() * size);
    }

    /** With a count of 0 the three "spreads" are the particle's own speed. */
    private static void one(ServerLevel level, @org.jetbrains.annotations.Nullable ServerPlayer only, ParticleOptions particle, Vec3 at, Vec3 speed) {
        if (only == null) level.sendParticles(particle, at.x, at.y, at.z, 0, speed.x, speed.y, speed.z, 1);
        else level.sendParticles(only, particle, false, at.x, at.y, at.z, 0, speed.x, speed.y, speed.z, 1);
    }
}
