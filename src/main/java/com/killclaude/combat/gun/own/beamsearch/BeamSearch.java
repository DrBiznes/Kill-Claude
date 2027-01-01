package com.killclaude.combat.gun.own.beamsearch;

import static com.killclaude.combat.gun.own.beamsearch.BeamSearchTuning.*;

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

/** Beam Search. A beam that forks from whom it hits to those near them. */
public final class BeamSearch extends OwnGun {
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOOT = sound("beam_search", "shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> HIT = sound("beam_search", "hit");
    public static final DeferredHolder<SoundEvent, SoundEvent> FORK_SOUND = sound("beam_search", "fork");
    public static final ShotKind<BeamShot> BEAM = ShotModule.kind("beam_shot", BeamShot::new);

    public static final BeamSearch GUN = new BeamSearch();

    private BeamSearch() {
        super("beam_search", Tier.RARE, 0xFF5AC8, BuildTag.RAPID, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "beam gun that forks from whom it hits to three enemies near them; wants a pack";
    }

    @Override
    public boolean moves() {
        return true;
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(BEAM_MAGAZINE, 1, BEAM_RELOAD_TICKS, FireMode.AUTO, ArmPoseKind.RIFLE,
                        sounds(ShotComponentTemplate.builder(BEAM_DAMAGE, 0, 0, BEAM_FIRE_DELAY, RecoilProfile.of(0.8f, .5f, 1.2f, 4096)), SHOOT, 1, IronsArtificeSounds.BULLET_ECHO_GENERIC_PISTOL, 1.8f)
                                .set(ShotComponents.MUZZLE_FLASH, OwnGun::smallFlash).build())
                .reloadCues(ReloadCueStack.of(
                        new ReloadCue(0.3f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_EJECT_MAG, 1, 1.5f, 1.6f)),
                        new ReloadCue(1.1f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_INSERT_MAG, 1, 1.5f, 1.6f))))
                .equipSound(PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_EQUIP, 0.75f, 1.5f, 1.6f))
                .build();
    }

    @Override
    protected String modifier() {
        return "beams";
    }

    @Override
    protected Object[] numbers() {
        return new Object[] {BEAM_FORKS};
    }

    @Override
    protected void shape(ShotComponentMap c) {
        shoots(c, BEAM);
    }
}
