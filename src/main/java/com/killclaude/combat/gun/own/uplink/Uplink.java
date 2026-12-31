package com.killclaude.combat.gun.own.uplink;

import static com.killclaude.combat.gun.own.uplink.UplinkTuning.*;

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
import net.minecraft.sounds.SoundEvents;

/** Uplink. Marks a spot, and a pillar of light comes down on it. */
public final class Uplink extends OwnGun {
    public static final ShotKind<PillarShot> PILLAR = ShotModule.kind("pillar_shot", PillarShot::new);

    public static final Uplink GUN = new Uplink();

    private Uplink() {
        super("uplink", Tier.LEGENDARY, 0x9AE8FF, BuildTag.RAPID, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "marks a spot and a pillar of light comes down that follows the aim slowly; hurts everybody in it, weak against fast enemies";
    }

    @Override
    public boolean moves() {
        return true;
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(UPLINK_MAGAZINE, 1, UPLINK_RELOAD_TICKS, FireMode.AUTO, ArmPoseKind.PISTOL,
                        sounds(ShotComponentTemplate.builder(UPLINK_DAMAGE, 0, 0, UPLINK_FIRE_DELAY, RecoilProfile.of(0.5f, .5f, 1.2f, 4096)), PlayableSound.holder(SoundEvents.AMETHYST_BLOCK_CHIME), 0.8f, IronsArtificeSounds.BULLET_ECHO_GENERIC_PISTOL, 2f)
                                .set(ShotComponents.MUZZLE_FLASH, OwnGun::smallFlash).build())
                .reloadCues(ReloadCueStack.of(
                        new ReloadCue(0.4f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_EJECT_MAG, 1, 1.7f, 1.8f)),
                        new ReloadCue(1.4f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_INSERT_MAG, 1, 1.7f, 1.8f))))
                .equipSound(PlayableSound.of(IronsArtificeSounds.SIX_SHOOTER_EQUIP, 0.75f, 1.6f, 1.7f))
                .build();
    }

    @Override
    protected Object[] numbers() {
        return new Object[] {UPLINK_LOCK / 20.0};
    }

    @Override
    protected void shape(ShotComponentMap c) {
        shoots(c, PILLAR);
    }
}
