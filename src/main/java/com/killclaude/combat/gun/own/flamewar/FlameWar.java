package com.killclaude.combat.gun.own.flamewar;

import static com.killclaude.combat.gun.own.flamewar.FlameWarTuning.*;

import com.killclaude.combat.gun.GunMods;
import com.killclaude.combat.gun.own.OwnGun;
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

    public static final FlameWar GUN = new FlameWar();

    private FlameWar() {
        super("flame_war", Tier.RARE, 0xFF5A1E, BuildTag.RAPID, BuildTag.AREA, BuildTag.EFFECT);
    }

    @Override
    public String fact() {
        return "automatic, sprays burning bullets";
    }

    @Override
    public double power() {
        return 1.68;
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
    protected void shape(ShotComponentMap c) {}
}
