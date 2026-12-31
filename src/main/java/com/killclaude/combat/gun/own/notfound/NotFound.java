package com.killclaude.combat.gun.own.notfound;

import static com.killclaude.combat.gun.own.notfound.NotFoundTuning.*;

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

/** 404. Bullets that vanish in front of you and turn up behind the nearest enemy. */
public final class NotFound extends OwnGun {
    public static final DeferredHolder<SoundEvent, SoundEvent> GONE = sound("not_found", "gone");
    public static final DeferredHolder<SoundEvent, SoundEvent> FOUND = sound("not_found", "found");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOBODY = sound("not_found", "nobody");
    public static final ShotKind<LostShot> LOST = ShotModule.kind("lost_shot", LostShot::new);

    public static final NotFound GUN = new NotFound();

    private NotFound() {
        super("not_found", Tier.LEGENDARY, 0xE8F4FF, BuildTag.HEAVY);
    }

    @Override
    public String fact() {
        return "pistol whose bullets vanish and turn up behind the nearest enemy, even through walls";
    }

    @Override
    public boolean moves() {
        return true;
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(LOST_MAGAZINE, 1, LOST_RELOAD_TICKS, FireMode.SEMI, ArmPoseKind.PISTOL,
                        ShotComponentTemplate.builder(LOST_DAMAGE, 0, 0, LOST_FIRE_DELAY, RecoilProfile.of(6.0f, .5f, 1.2f, 4096))
                                .gunshotSound(
                                        GunShotSoundSettings.standardShot(IronsArtificeSounds.SIX_SHOOTER_SHOOT, 1.5f),
                                        GunShotSoundSettings.standardEcho(IronsArtificeSounds.BULLET_ECHO_GENERIC_PISTOL, 0.7f),
                                        PlayableSound.holder(SoundEvents.DISPENSER_FAIL))
                                .set(ShotComponents.MUZZLE_FLASH, OwnGun::smallFlash)
                                .build())
                .reloadCues(ReloadCueStack.of(
                        new ReloadCue(0.3f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_EJECT_MAG, 1, 1.45f, 1.6f)),
                        new ReloadCue(1, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_INSERT_MAG, 1, 1.45f, 1.6f))))
                .equipSound(PlayableSound.of(IronsArtificeSounds.SIX_SHOOTER_EQUIP, 0.75f, 1.3f, 1.4f))
                .build();
    }

    @Override
    protected String modifier() {
        return "lost";
    }

    @Override
    protected Object[] numbers() {
        return new Object[] {(int) LOST_RANGE};
    }

    @Override
    protected void shape(ShotComponentMap c) {
        shoots(c, LOST);
    }
}
