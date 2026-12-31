package com.killclaude.combat.gun.own.ducklauncher;

import static com.killclaude.combat.gun.own.ducklauncher.DuckLauncherTuning.*;

import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.combat.gun.shot.ShotKind;
import com.killclaude.combat.gun.shot.ShotModule;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import io.redspace.irons_artifice.client.sounds.GunShotSoundSettings;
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
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Rubber Duck Launcher. Rubber ducks that bounce twice and burst. */
public final class DuckLauncher extends OwnGun {
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOOT = sound("duck_launcher", "shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> QUACK = sound("duck_launcher", "quack");
    public static final ShotKind<DuckShot> DUCK = ShotModule.kind("duck_shot", DuckShot::new);

    public static final DuckLauncher GUN = new DuckLauncher();

    private DuckLauncher() {
        super("duck_launcher", Tier.COMMON, 0xFFD63A, BuildTag.HEAVY, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "launcher, rubber ducks that bounce twice and burst among a group";
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(DUCK_MAGAZINE, 1, DUCK_RELOAD_TICKS, FireMode.SEMI, ArmPoseKind.RIFLE,
                        ShotComponentTemplate.builder(DUCK_DAMAGE, DUCK_SPREAD, 0, DUCK_FIRE_DELAY, RecoilProfile.of(7.0f, .6f, 1.2f, 4096))
                                .gunshotSound(
                                        GunShotSoundSettings.standardShot(SHOOT, 1),
                                        GunShotSoundSettings.standardEcho(IronsArtificeSounds.BULLET_ECHO_GENERIC_PISTOL, 0.8f),
                                        PlayableSound.holder(SoundEvents.DISPENSER_FAIL))
                                .set(ShotComponents.MUZZLE_FLASH, OwnGun::smallFlash)
                                .build())
                .reloadCues(ReloadCueStack.of(
                        new ReloadCue(0.35f, PlayableSound.of(IronsArtificeSounds.BLUNDERBUSS_RELOAD_OPEN, 1, 1.15f, 1.3f)),
                        new ReloadCue(0.95f, PlayableSound.of(QUACK, 0.5f, 1.2f, 1.4f)),
                        new ReloadCue(1.45f, PlayableSound.of(IronsArtificeSounds.BLUNDERBUSS_RELOAD_CLOSE, 1, 1.15f, 1.3f))))
                .equipSound(PlayableSound.of(QUACK, 0.5f, 1, 1.1f))
                .build();
    }

    @Override
    protected String modifier() {
        return "rubber_ducks";
    }

    @Override
    protected Object[] numbers() {
        return new Object[] {DUCK_BOUNCES};
    }

    @Override
    protected void shape(ShotComponentMap c) {
        shoots(c, DUCK);
    }
}
