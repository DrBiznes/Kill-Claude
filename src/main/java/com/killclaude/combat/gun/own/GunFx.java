package com.killclaude.combat.gun.own;

import com.killclaude.KillClaude;
import com.killclaude.camera.Films;
import com.killclaude.items.Tier;
import com.killclaude.net.GunFxPayload;
import com.killclaude.net.KcNetwork;
import com.mojang.serialization.MapCodec;
import io.redspace.irons_artifice.data.MuzzleFlashSettings;
import io.redspace.irons_artifice.data.MuzzleFlashType;
import io.redspace.irons_artifice.data.ParticleBurst;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.ArrayList;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jetbrains.annotations.Nullable;

/** The looks and sounds of our guns, said from the server (docs/m1b/gun_rework.md §4). Nothing here hurts anybody. Bigger shapes: {@code combat/weapon/BigFx}. */
public final class GunFx {
    private GunFx() {}

    /** How far away one still sees what {@link #tell} says. */
    private static final double SEEN = 96;

    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, KillClaude.MODID);
    public static final DeferredHolder<ParticleType<?>, ParticleType<GunSprite>> SPRITE = PARTICLES.register("gun_sprite", () -> new ParticleType<GunSprite>(true) {
        @Override
        public MapCodec<GunSprite> codec() {
            return GunSprite.CODEC;
        }

        @Override
        public StreamCodec<? super RegistryFriendlyByteBuf, GunSprite> streamCodec() {
            return GunSprite.STREAM_CODEC;
        }
    });

    static void init(IEventBus modBus) {
        PARTICLES.register(modBus);
    }

    /** About where the muzzle of a gun held in the right hand is. What is drawn from the eyes themselves fills the whole screen of the one who shoots. */
    public static Vec3 muzzle(LivingEntity shooter) {
        Vec3 ahead = shooter.getLookAngle(), right = Vec3.directionFromRotation(0, shooter.getYRot() + 90);
        return shooter.getEyePosition().add(ahead.scale(1.2)).add(right.scale(0.35)).add(0, -0.25, 0);
    }

    // --- Pictures -------------------------------------------------------------------------------------

    public static void show(ServerLevel level, ParticleOptions picture, Vec3 at) {
        level.sendParticles(picture, at.x, at.y, at.z, 1, 0, 0, 0, 0);
    }

    /** Several, scattered up to about {@code spread} blocks, each on a way of its own of up to about {@code speed} blocks a tick. */
    public static void show(ServerLevel level, ParticleOptions picture, Vec3 at, int count, double spread, double speed) {
        level.sendParticles(picture, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    /** One that flies this way. */
    public static void fly(ServerLevel level, ParticleOptions picture, Vec3 at, Vec3 way) {
        level.sendParticles(picture, at.x, at.y, at.z, 0, way.x, way.y, way.z, 1);
    }

    /** A muzzle flash made of a gun's own pictures, for {@code ShotComponents.MUZZLE_FLASH}. Iron's Arms puts it at the bone {@code attachment_muzzle}, in both views. */
    public static MuzzleFlashSettings flash(ParticleOptions... pictures) {
        Set<ParticleBurst> bursts = new HashSet<>();
        for (ParticleOptions picture : pictures) bursts.add(new ParticleBurst(picture, 1, 0, true));
        return new MuzzleFlashSettings(EnumSet.noneOf(MuzzleFlashType.class), new ArrayList<>(), bursts, new HashSet<>(List.of(ParticleBurst.BUBBLES)));
    }

    /** Small things thrown out of the muzzle with it: crumbs, keys, sparks. */
    public static MuzzleFlashSettings throwing(MuzzleFlashSettings flash, ParticleOptions picture, int count, float speed) {
        flash.addAirBurst(new ParticleBurst(picture, count, speed, true));
        return flash;
    }

    // --- Sound and camera -----------------------------------------------------------------------------

    public static void sound(ServerLevel level, Vec3 at, Holder<SoundEvent> sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.PLAYERS, volume, pitch);
    }

    /** Only the one who shoots hears it. */
    public static void sound(ServerPlayer shooter, Holder<SoundEvent> sound, float volume, float pitch) {
        shooter.playNotifySound(sound.value(), SoundSource.PLAYERS, volume, pitch);
    }

    /**
     * Shakes the camera of the one who shoots, and nobody else's. Whoever turned shakes down has them down here too.
     *
     * @param part of what the tier allows, 0 to 1: a Rare a quarter of a boss's blow, a Legendary half. Lower tiers don't shake. Not for every shot of a fast gun
     */
    public static void shake(ServerPlayer shooter, Tier tier, float part) {
        float most = switch (tier) {
            case COMMON, UNCOMMON -> 0;
            case RARE -> 0.25f;
            case LEGENDARY -> 0.5f;
        };
        if (most > 0 && part > 0) Films.shake(shooter, most * Math.min(1, part));
    }

    // --- Anything else --------------------------------------------------------------------------------

    /**
     * Has the gun's own client class draw something ({@code OwnGunClient.show}), for everybody who can see it.
     *
     * @param what   which of the gun's effects; the gun numbers them itself
     * @param target whom it is about, or null
     */
    public static void tell(ServerPlayer shooter, OwnGun gun, int what, Vec3 at, Vec3 to, float size, @Nullable Entity target) {
        GunFxPayload payload = new GunFxPayload(gun.id(), what, shooter.getId(), target == null ? -1 : target.getId(), at, to, size);
        for (ServerPlayer viewer : shooter.serverLevel().players()) if (viewer.position().distanceTo(at) < SEEN) KcNetwork.sendToPlayer(viewer, payload);
    }
}
