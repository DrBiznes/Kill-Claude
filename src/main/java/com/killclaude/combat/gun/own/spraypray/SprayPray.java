package com.killclaude.combat.gun.own.spraypray;

import static com.killclaude.combat.gun.own.spraypray.SprayPrayTuning.*;

import com.killclaude.combat.gun.GunMods;
import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.combat.gun.shot.ShotKind;
import com.killclaude.combat.gun.shot.ShotModule;
import net.neoforged.bus.api.IEventBus;
import com.killclaude.combat.gun.own.flamewar.BulletCostume;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import io.redspace.irons_artifice.data.FireMode;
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
import io.redspace.irons_artifice.registry.IronsArtificeSounds;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Spray and Pray. A shotgun that never lets go. */
public final class SprayPray extends OwnGun {
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOOT = sound("spray_pray", "shoot");

    public static final ShotKind<DropShot> DROP = ShotModule.kind("spray_pray_drop", DropShot::new);

    public static final SprayPray GUN = new SprayPray();

    private SprayPray() {
        super("spray_pray", Tier.UNCOMMON, 0x58B8F0, BuildTag.RAPID, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "lawn sprinkler, automatic, sprays water drops all over";
    }

    @Override
    public double power() {
        return 1.54;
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
        return List.of(GunMods.SCATTERSHOT, GunMods.GAS_VENT);
    }

    @Override
    protected void shape(ShotComponentMap c) {
        BulletCostume.slow(c);
        c.getOrCreate(ShotComponents.ON_HIT).add(new Splash());
    }

    /** A drop bursts into water. */
    private record Splash() implements OnHitEffect {
        @Override
        public void onHit(ServerLevel level, Bullet bullet, HitResult hit, HitEntityAccumulator accumulator) {
            Vec3 at = SableBridge.toWorld(level, hit.getLocation()).subtract(bullet.getDeltaMovement().normalize().scale(0.2));
            GunFx.show(level, GunSprite.of(GUN, "splash", 7, 0.7f), at);
            if (level.random.nextFloat() < 0.35f) GunFx.sound(level, at, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(SoundEvents.GENERIC_SPLASH), 0.25f, 1.5f + level.random.nextFloat() * 0.3f);
        }
    }

    @Override
    protected void init(IEventBus gameBus) {
        BulletCostume.follow(gameBus, this, DROP, shot -> false);
    }
}
