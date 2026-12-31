package com.killclaude.combat.gun.own.garbagecollector;

import static com.killclaude.combat.gun.own.garbagecollector.GarbageCollectorTuning.*;

import com.killclaude.combat.gun.GunMods;
import com.killclaude.combat.gun.own.OwnGun;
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

/** Garbage Collector. One heavy shot that opens a gravity well. */
public final class GarbageCollector extends OwnGun {
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOOT = sound("garbage_collector", "shoot");

    public static final GarbageCollector GUN = new GarbageCollector();

    private GarbageCollector() {
        super("garbage_collector", Tier.RARE, 0xB44DFF, BuildTag.HEAVY, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "one heavy shot that opens a gravity well and pulls enemies in";
    }

    @Override
    public double power() {
        return 5.52;
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(MAGAZINE, SLOTS, RELOAD_TICKS, FireMode.SEMI, ArmPoseKind.RIFLE,
                        sounds(ShotComponentTemplate.builder(DAMAGE, SPREAD, BLOWBACK, FIRE_DELAY, RecoilProfile.of(30, .45f, 1.9f, 111)), SHOOT, 1, IronsArtificeSounds.BULLET_ECHO_MUZZLELOADER, 1.15f)
                                .bulletSpeedMultiplier(1.5)
                                .muzzleFlash(MuzzleFlashType.LARGE)
                                .build())
                .reloadCues(ReloadCueStack.of(
                        cue(0.0, IronsArtificeSounds.SIX_SHOOTER_HOLSTER, 1.25f, 0.8f),
                        cue(0.9, IronsArtificeSounds.FLINTLOCK_RELOAD_INSERT_BULLET, 1.25f, 0.9f),
                        cue(1.7, IronsArtificeSounds.FLINTLOCK_RELOAD_PACK_BULLET, 1.25f, 1),
                        cue(2.88, IronsArtificeSounds.COCK_HAMMER, 1.25f, 0.9f)))
                .equipSound(PlayableSound.of(IronsArtificeSounds.MUSKET_EQUIP, 0.75f, 0.9f, 1.1f))
                .build();
    }

    @Override
    protected List<ResourceLocation> extras() {
        return List.of(GunMods.SINGULARITY, GunMods.SCOPE, GunMods.STEEL_CORE);
    }

    @Override
    protected void shape(ShotComponentMap c) {}
}
