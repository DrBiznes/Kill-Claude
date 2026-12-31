package com.killclaude.combat.gun.own.packetstorm;

import static com.killclaude.combat.gun.own.packetstorm.PacketStormTuning.*;

import com.killclaude.KcIds;
import com.killclaude.combat.gun.GunMods;
import com.killclaude.combat.gun.own.Charge;
import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.GunLadder;
import com.killclaude.combat.gun.own.GunSprite;
import com.killclaude.physics.SableBridge;
import io.redspace.irons_artifice.data.ComponentType;
import io.redspace.irons_artifice.data.MuzzleFlashSettings;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.entity.Bullet;
import io.redspace.irons_artifice.gun.HitEntityAccumulator;
import io.redspace.irons_artifice.gun.ShotProfile;
import io.redspace.irons_artifice.modifier.OnHitEffect;
import io.redspace.irons_artifice.modifier.OnShotEffect;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import static com.killclaude.combat.gun.own.ShotMath.scaleDamage;
import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.combat.gun.shot.ShotKind;
import com.killclaude.combat.gun.shot.ShotModule;
import net.neoforged.bus.api.IEventBus;
import com.killclaude.combat.gun.own.flamewar.BulletCostume;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import io.redspace.irons_artifice.data.FireMode;
import io.redspace.irons_artifice.data.MuzzleFlashType;
import io.redspace.irons_artifice.data.PlayableSound;
import io.redspace.irons_artifice.data.RecoilProfile;
import io.redspace.irons_artifice.data.ReloadCueStack;
import io.redspace.irons_artifice.data.ShotComponentMap;
import io.redspace.irons_artifice.data.ShotComponentTemplate;
import io.redspace.irons_artifice.gun.ArmPoseKind;
import io.redspace.irons_artifice.gun.GunProfile;
import io.redspace.irons_artifice.registry.IronsArtificeSounds;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Packet Storm. A cloud of pellets with lightning on every one. */
public final class PacketStorm extends OwnGun {
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOOT = sound("packet_storm", "shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> EXPRESS_SOUND = sound("packet_storm", "express");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARRIVES = sound("packet_storm", "impact");
    private static final ComponentType<Boolean> EXPRESS = new ComponentType<>(KcIds.id("express"), () -> false);

    public static final ShotKind<LetterShot> LETTER = ShotModule.kind("packet_storm_letter", LetterShot::new);

    public static final PacketStorm GUN = new PacketStorm();

    private PacketStorm() {
        super("packet_storm", Tier.RARE, 0xF7F06B, BuildTag.AREA, BuildTag.RAPID);
    }

    @Override
    public String fact() {
        return "shotgun, a blizzard of crackling envelopes, with an express delivery every few blasts";
    }

    @Override
    public double power() {
        return 1.2 * EXPRESS_EVERY / (EXPRESS_EVERY - 1 + EXPRESS_DAMAGE);
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(MAGAZINE, SLOTS, RELOAD_TICKS, FireMode.SEMI, ArmPoseKind.RIFLE,
                        sounds(ShotComponentTemplate.builder(DAMAGE, SPREAD, BLOWBACK, FIRE_DELAY, RecoilProfile.of(30, .35f, 2, 999)), SHOOT, 1, IronsArtificeSounds.BULLET_ECHO_MUZZLELOADER, 0.75f)
                                .projectileCount(PELLETS)
                                .muzzleFlash(MuzzleFlashType.LARGE)
                                .build())
                .reloadCues(ReloadCueStack.of(
                        cue(0.25, IronsArtificeSounds.BLUNDERBUSS_RELOAD_OPEN, 1.25f, 1),
                        cue(0.9, IronsArtificeSounds.BLUNDERBUSS_RELOAD_LOAD, 1.25f, 1),
                        cue(1.27, IronsArtificeSounds.BLUNDERBUSS_RELOAD_CLOSE, 1.25f, 1)))
                .equipSound(PlayableSound.of(IronsArtificeSounds.BLUNDERBUSS_RELOAD_CLOSE, 0.75f, 0.9f, 1.1f))
                .build();
    }

    @Override
    protected List<ResourceLocation> extras() {
        return List.of(GunMods.VOLTAIC, GunMods.SCATTERSHOT, GunMods.GAS_VENT);
    }

    @Override
    protected void shape(ShotComponentMap c) {
        BulletCostume.slow(c);
        c.getOrCreate(ShotComponents.ON_SHOT).add(new Postage());
        c.getOrCreate(ShotComponents.ON_HIT).add(new Delivered());
    }

    @Override
    public int charge() {
        return EXPRESS_EVERY;
    }

    @Override
    protected void dress(ShotProfile shot) {
        GunLadder.tracer(shot, colour());
        shot.components().set(ShotComponents.MUZZLE_FLASH, GunFx.throwing(MuzzleFlashSettings.of(MuzzleFlashType.LARGE),
                GunSprite.of(this, "scrap", 9, 0.16f), 6, 0.3f));
        GunLadder.flash(shot, colour());
    }

    /** A stamp for every blast, and the one that fills the card goes express: parcels, and more of it. */
    private record Postage() implements OnShotEffect {
        @Override
        public void onShot(ServerLevel level, LivingEntity shooter, ShotProfile profile) {
            if (!Charge.add(shooter, GUN)) return;
            profile.components().set(EXPRESS, true);
            scaleDamage(profile, EXPRESS_DAMAGE);
            GunFx.sound(level, shooter.getEyePosition(), EXPRESS_SOUND, 1, 1);
            if (shooter instanceof ServerPlayer player) GunFx.shake(player, GUN.tier(), 1);
        }
    }

    private record Delivered() implements OnHitEffect {
        @Override
        public void onHit(ServerLevel level, Bullet bullet, HitResult hit, HitEntityAccumulator accumulator) {
            boolean express = bullet.getProfile().peek(EXPRESS);
            Vec3 at = SableBridge.toWorld(level, hit.getLocation()).subtract(bullet.getDeltaMovement().normalize().scale(0.2));
            // Many land together: not every one is loud.
            GunFx.show(level, GunSprite.of(GUN, "zap", 7, express ? 1.3f : 0.7f), at);
            if (express && level.random.nextFloat() < 0.2f) {
                GunFx.show(level, GunSprite.of(GUN, "scrap", 14, 0.2f), at, 3, 0.2, 0.2);
                GunFx.show(level, GunSprite.kit("ring", 6, 0.5f).tint(GUN.colour()).growing(3).glowing(), at);
            }
            if (level.random.nextFloat() < 0.2f) GunFx.sound(level, at, ARRIVES, express ? 0.8f : 0.4f, 0.9f + level.random.nextFloat() * 0.3f);
        }
    }

    @Override
    protected void init(IEventBus gameBus) {
        BulletCostume.follow(gameBus, this, LETTER, shot -> shot.peek(EXPRESS));
    }
}
