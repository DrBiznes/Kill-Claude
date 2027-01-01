package com.killclaude.combat.gun.own.kernelpanic;

import static com.killclaude.combat.gun.own.ShotMath.*;
import static com.killclaude.combat.gun.own.kernelpanic.KernelPanicTuning.*;

import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.combat.gun.shot.ShotKind;
import com.killclaude.combat.gun.shot.ShotModule;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import io.redspace.irons_artifice.data.FireMode;
import io.redspace.irons_artifice.data.PlayableSound;
import io.redspace.irons_artifice.data.RecoilProfile;
import io.redspace.irons_artifice.data.ReloadCue;
import io.redspace.irons_artifice.data.ReloadCueStack;
import io.redspace.irons_artifice.data.ShotComponentMap;
import io.redspace.irons_artifice.data.ShotComponentTemplate;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.gun.ArmPoseKind;
import io.redspace.irons_artifice.gun.GunProfile;
import io.redspace.irons_artifice.registry.IronsArtificeSounds;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Kernel Panic. A grenade launcher whose shells go off twice. */
public final class KernelPanic extends OwnGun {
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOOT = sound("kernel_panic", "shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRASH = sound("kernel_panic", "crash");
    public static final DeferredHolder<SoundEvent, SoundEvent> COUNT = sound("kernel_panic", "count");
    public static final DeferredHolder<SoundEvent, SoundEvent> REBOOT = sound("kernel_panic", "reboot");
    public static final ShotKind<ShellShot> SHELL = ShotModule.kind("shell_shot", ShellShot::new);

    public static final KernelPanic GUN = new KernelPanic();

    private KernelPanic() {
        super("kernel_panic", Tier.RARE, 0x3A78FF, BuildTag.HEAVY, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "grenade launcher whose shell goes off twice, the second blast bigger; best on packs that stand together";
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(PANIC_MAGAZINE, 1, PANIC_RELOAD_TICKS, FireMode.SEMI, ArmPoseKind.RIFLE,
                        sounds(ShotComponentTemplate.builder(PANIC_DAMAGE, PANIC_SPREAD, 0, PANIC_FIRE_DELAY, RecoilProfile.of(8, .5f, 1.2f, 4096)), SHOOT, 1, IronsArtificeSounds.BULLET_ECHO_GENERIC_PISTOL, 0.7f)
                                .set(ShotComponents.MUZZLE_FLASH, OwnGun::smallFlash).build())
                .reloadCues(ReloadCueStack.of(
                        new ReloadCue(0.4f, PlayableSound.of(IronsArtificeSounds.BLUNDERBUSS_RELOAD_OPEN, 1, 0.9f, 1)),
                        new ReloadCue(1.1f, PlayableSound.of(IronsArtificeSounds.BLUNDERBUSS_RELOAD_LOAD, 1, 0.9f, 1)),
                        new ReloadCue(1.6f, PlayableSound.of(IronsArtificeSounds.BLUNDERBUSS_RELOAD_CLOSE, 1, 0.9f, 1))))
                .equipSound(PlayableSound.of(IronsArtificeSounds.MUSKET_EQUIP, 0.75f, 0.9f, 1))
                .build();
    }

    @Override
    protected String modifier() {
        return "shells";
    }

    @Override
    protected Object[] numbers() {
        return new Object[] {percent(PANIC_AGAIN)};
    }

    @Override
    protected void shape(ShotComponentMap c) {
        shoots(c, SHELL);
    }
}
