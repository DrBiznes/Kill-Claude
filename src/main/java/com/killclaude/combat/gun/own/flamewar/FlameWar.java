package com.killclaude.combat.gun.own.flamewar;

import static com.killclaude.combat.gun.own.flamewar.FlameWarTuning.*;

import com.killclaude.combat.gun.own.BulletCostume;
import com.killclaude.KcIds;
import com.killclaude.combat.gun.GunMods;
import com.killclaude.combat.gun.own.Charge;
import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.GunLadder;
import com.killclaude.combat.gun.own.GunSprite;
import com.killclaude.physics.SableBridge;
import io.redspace.irons_artifice.data.ComponentType;
import io.redspace.irons_artifice.data.MuzzleFlashSettings;
import io.redspace.irons_artifice.data.MuzzleFlashType;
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
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import io.redspace.irons_artifice.data.FireMode;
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

/** Flame War. Sprays burning bullets. */
public final class FlameWar extends OwnGun {
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOOT = sound("flame_war", "shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> ROAR = sound("flame_war", "capitals");
    public static final DeferredHolder<SoundEvent, SoundEvent> BURN = sound("flame_war", "impact");
    private static final ComponentType<Boolean> CAPITALS = new ComponentType<>(KcIds.id("capitals"), () -> false);

    public static final ShotKind<BubbleShot> BUBBLE = ShotModule.kind("flame_war_bubble", BubbleShot::new);

    public static final FlameWar GUN = new FlameWar();

    private FlameWar() {
        super("flame_war", Tier.RARE, 0xFF5A1E, BuildTag.RAPID, BuildTag.AREA, BuildTag.EFFECT);
    }

    @Override
    public String fact() {
        return "automatic, shouts burning speech bubbles, and every so often one in capitals";
    }

    @Override
    public double power() {
        return 1.68 * CAPITALS_EVERY / (CAPITALS_EVERY - 1 + CAPITALS_DAMAGE);
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(MAGAZINE, SLOTS, RELOAD_TICKS, FireMode.AUTO, ArmPoseKind.RIFLE,
                        sounds(ShotComponentTemplate.builder(DAMAGE, SPREAD, BLOWBACK, FIRE_DELAY, RecoilProfile.of(7.5f, .35f, 0.6f, 6969)), SHOOT, 1, IronsArtificeSounds.BULLET_ECHO_GENERIC, 1)
                                .build())
                .reloadCues(ReloadCueStack.of(
                        cue(0.38, IronsArtificeSounds.CLOCKWORK_RIFLE_EJECT_MAG, 1.25f, 1),
                        cue(1.04, IronsArtificeSounds.CLOCKWORK_RIFLE_INSERT_MAG, 1.25f, 1)))
                .equipSound(PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_EQUIP, 0.75f, 0.9f, 1.1f))
                .build();
    }

    @Override
    protected List<ResourceLocation> extras() {
        return List.of(GunMods.INCENDIARY, GunMods.SCATTERSHOT, GunMods.HAIR_TRIGGER);
    }

    @Override
    protected void shape(ShotComponentMap c) {
        BulletCostume.slow(c);
        c.getOrCreate(ShotComponents.ON_SHOT).add(new LastWord());
        c.getOrCreate(ShotComponents.ON_HIT).add(new Outburst());
    }

    @Override
    public int charge() {
        return CAPITALS_EVERY;
    }

    @Override
    protected void dress(ShotProfile shot) {
        GunLadder.tracer(shot, colour());
        shot.components().set(ShotComponents.MUZZLE_FLASH, GunFx.throwing(MuzzleFlashSettings.of(MuzzleFlashType.SMALL_STAR, MuzzleFlashType.SMALL_CROSS),
                GunSprite.of(this, "word", 6, 0.14f), 2, 0.25f));
        GunLadder.flash(shot, colour());
    }

    /** Every so many shouts the last word: a bubble in capitals that hurts more. */
    private record LastWord() implements OnShotEffect {
        @Override
        public void onShot(ServerLevel level, LivingEntity shooter, ShotProfile profile) {
            if (!Charge.add(shooter, GUN)) return;
            profile.components().set(CAPITALS, true);
            scaleDamage(profile, CAPITALS_DAMAGE);
            GunFx.sound(level, shooter.getEyePosition(), ROAR, 1, 1);
            if (shooter instanceof ServerPlayer player) GunFx.shake(player, GUN.tier(), 0.8f);
        }
    }

    private record Outburst() implements OnHitEffect {
        @Override
        public void onHit(ServerLevel level, Bullet bullet, HitResult hit, HitEntityAccumulator accumulator) {
            boolean big = bullet.getProfile().peek(CAPITALS);
            Vec3 at = SableBridge.toWorld(level, hit.getLocation()).subtract(bullet.getDeltaMovement().normalize().scale(0.25));
            GunFx.show(level, GunSprite.of(GUN, "burst", big ? 10 : 7, big ? 2.6f : 0.9f), at);
            if (big) {
                GunFx.show(level, GunSprite.kit("ring", 7, 0.8f).tint(GUN.colour()).growing(4).glowing(), at);
                GunFx.show(level, GunSprite.of(GUN, "word", 12, 0.25f), at, 8, 0.2, 0.25);
            }
            if (big || level.random.nextFloat() < 0.4f) GunFx.sound(level, at, BURN, big ? 0.9f : 0.4f, big ? 0.7f : 1.1f + level.random.nextFloat() * 0.3f);
        }
    }

    @Override
    protected void init(IEventBus gameBus) {
        BulletCostume.follow(gameBus, this, BUBBLE, shot -> shot.peek(CAPITALS));
    }
}
