package com.killclaude.combat.gun.own.coldcache;

import static com.killclaude.combat.gun.own.coldcache.ColdCacheTuning.*;

import com.killclaude.combat.gun.GunMods;
import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.combat.gun.shot.ShotKind;
import com.killclaude.combat.gun.shot.ShotModule;
import net.neoforged.bus.api.IEventBus;
import com.killclaude.combat.gun.own.flamewar.BulletCostume;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import io.redspace.irons_artifice.data.FireMode;
import io.redspace.irons_artifice.data.HandOccupancy;
import io.redspace.irons_artifice.data.MuzzleFlashType;
import io.redspace.irons_artifice.data.PlayableSound;
import io.redspace.irons_artifice.data.RecoilProfile;
import io.redspace.irons_artifice.data.ReloadCueStack;
import io.redspace.irons_artifice.data.ShotComponentMap;
import io.redspace.irons_artifice.data.ShotComponentTemplate;
import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.GunSprite;
import com.killclaude.physics.SableBridge;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.entity.Bullet;
import io.redspace.irons_artifice.gun.HitEntityAccumulator;
import io.redspace.irons_artifice.modifier.OnHitEffect;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import io.redspace.irons_artifice.gun.ArmPoseKind;
import io.redspace.irons_artifice.gun.GunProfile;
import io.redspace.irons_artifice.gun.GunState;
import io.redspace.irons_artifice.registry.IronsArtificeSounds;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Cold Cache. One heavy shot that freezes and bursts into ice. */
public final class ColdCache extends OwnGun {
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOOT = sound("cold_cache", "shoot");

    public static final ShotKind<CubeShot> CUBE = ShotModule.kind("cold_cache_cube", CubeShot::new);

    public static final ColdCache GUN = new ColdCache();

    private ColdCache() {
        super("cold_cache", Tier.UNCOMMON, 0x8FE4FF, BuildTag.HEAVY, BuildTag.EFFECT);
    }

    @Override
    public String fact() {
        return "mini fridge that fires one heavy ice cube, which freezes and bursts into ice";
    }

    @Override
    public double power() {
        return 3.08;
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(MAGAZINE, SLOTS, RELOAD_TICKS, FireMode.SEMI, ArmPoseKind.PISTOL,
                        sounds(ShotComponentTemplate.builder(DAMAGE, SPREAD, BLOWBACK, FIRE_DELAY, RecoilProfile.of(35, .45f, 1.7f, 0)), SHOOT, 1, IronsArtificeSounds.BULLET_ECHO_MUZZLELOADER, 1.1f)
                                .muzzleFlash(MuzzleFlashType.LARGE)
                                .build())
                .reloadCues(ReloadCueStack.of(
                        cue(0.0, IronsArtificeSounds.SIX_SHOOTER_HOLSTER, 0.75f, 1),
                        cue(0.2, IronsArtificeSounds.FLINTLOCK_RELOAD_INSERT_BULLET, 1.25f, 1),
                        cue(1.0, IronsArtificeSounds.FLINTLOCK_RELOAD_PACK_BULLET, 1.25f, 1.1f),
                        cue(1.85, IronsArtificeSounds.COCK_HAMMER, 1.25f, 0.9f)))
                .equipSound(PlayableSound.of(IronsArtificeSounds.FLINTLOCK_EQUIP, 0.75f, 0.9f, 1.1f))
                .occupancy(GunState.RELOAD, HandOccupancy.BOTH)
                .build();
    }

    @Override
    protected List<ResourceLocation> extras() {
        return List.of(GunMods.FROZEN_JACKET, GunMods.GUN_OIL);
    }

    @Override
    protected void shape(ShotComponentMap c) {
        BulletCostume.slow(c);
        c.getOrCreate(ShotComponents.ON_HIT).add(new Shatter());
    }

    /** The cube breaks. */
    private record Shatter() implements OnHitEffect {
        @Override
        public void onHit(ServerLevel level, Bullet bullet, HitResult hit, HitEntityAccumulator accumulator) {
            Vec3 at = SableBridge.toWorld(level, hit.getLocation()).subtract(bullet.getDeltaMovement().normalize().scale(0.2));
            GunFx.show(level, GunSprite.of(GUN, "shatter", 9, 1.4f), at);
            GunFx.sound(level, at, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.GLASS_BREAK), 0.6f, 1.3f);
        }
    }

    @Override
    protected void init(IEventBus gameBus) {
        BulletCostume.follow(gameBus, this, CUBE, shot -> false);
    }
}
