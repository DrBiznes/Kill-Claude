package com.killclaude.combat.gun.own.popupblocker;

import static com.killclaude.combat.gun.own.popupblocker.PopupBlockerTuning.*;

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

/** Pop-Up Blocker. Windows stick to an enemy, and the fifth closes them all with a bang. */
public final class PopupBlocker extends OwnGun {
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOOT = sound("popup_blocker", "shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> OPEN = sound("popup_blocker", "open");
    public static final DeferredHolder<SoundEvent, SoundEvent> CLOSE = sound("popup_blocker", "close");
    public static final ShotKind<WindowShot> WINDOW = ShotModule.kind("window_shot", WindowShot::new);

    public static final PopupBlocker GUN = new PopupBlocker();

    private PopupBlocker() {
        super("popup_blocker", Tier.UNCOMMON, 0x4A9CFF, BuildTag.RAPID, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "automatic, windows stick to an enemy and the fifth closes them all with a bang";
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(WINDOW_MAGAZINE, 1, WINDOW_RELOAD_TICKS, FireMode.AUTO, ArmPoseKind.RIFLE,
                        ShotComponentTemplate.builder(WINDOW_DAMAGE, WINDOW_SPREAD, 0, WINDOW_FIRE_DELAY, RecoilProfile.of(2.5f, .4f, 1.3f, 4096))
                                .gunshotSound(
                                        GunShotSoundSettings.standardShot(SHOOT, 1),
                                        GunShotSoundSettings.standardEcho(IronsArtificeSounds.BULLET_ECHO_GENERIC_PISTOL, 1.6f),
                                        PlayableSound.holder(SoundEvents.DISPENSER_FAIL))
                                .set(ShotComponents.MUZZLE_FLASH, OwnGun::smallFlash)
                                .build())
                .reloadCues(ReloadCueStack.of(
                        new ReloadCue(0.35f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_EJECT_MAG, 1, 1.3f, 1.45f)),
                        new ReloadCue(1.15f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_INSERT_MAG, 1, 1.3f, 1.45f))))
                .equipSound(PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_EQUIP, 0.75f, 1.35f, 1.45f))
                .build();
    }

    @Override
    protected String modifier() {
        return "windows";
    }

    @Override
    protected Object[] numbers() {
        return new Object[] {WINDOWS, (int) Math.round(WINDOW_DAMAGE * WINDOW_BANG)};
    }

    @Override
    protected void shape(ShotComponentMap c) {
        shoots(c, WINDOW);
    }
}
