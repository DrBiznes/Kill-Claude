package com.killclaude.combat.gun.own.packetstorm;

import static com.killclaude.combat.gun.own.packetstorm.PacketStormTuning.*;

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

/** Packet Storm. A cloud of pellets with lightning on every one. */
public final class PacketStorm extends OwnGun {
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOOT = sound("packet_storm", "shoot");

    public static final PacketStorm GUN = new PacketStorm();

    private PacketStorm() {
        super("packet_storm", Tier.RARE, 0xF7F06B, BuildTag.AREA, BuildTag.RAPID);
    }

    @Override
    public String fact() {
        return "shotgun, a cloud of pellets with lightning";
    }

    @Override
    public double power() {
        return 1.2;
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(MAGAZINE, SLOTS, RELOAD_TICKS, FireMode.SEMI, ArmPoseKind.RIFLE,
                        sounds(ShotComponentTemplate.builder(DAMAGE, SPREAD, BLOWBACK, FIRE_DELAY, RecoilProfile.of(30, .35f, 2, 999)), SHOOT, 1, IronsArtificeSounds.BULLET_ECHO_MUZZLELOADER, 0.75f)
                                .projectileCount(PELLETS)
                                .muzzleFlash(MuzzleFlashType.LARGE)
                                .build())
                .reloadCues(ReloadCueStack.of(
                        cue(0.25, IronsArtificeSounds.BLUNDERBUSS_RELOAD_OPEN, 1.25f, 1),
                        cue(0.9, IronsArtificeSounds.BLUNDERBUSS_RELOAD_LOAD, 1.25f, 1),
                        cue(1.27, IronsArtificeSounds.BLUNDERBUSS_RELOAD_CLOSE, 1.25f, 1)))
                .equipSound(PlayableSound.of(IronsArtificeSounds.BLUNDERBUSS_RELOAD_CLOSE, 0.75f, 0.9f, 1.1f))
                .build();
    }

    @Override
    protected List<ResourceLocation> extras() {
        return List.of(GunMods.VOLTAIC, GunMods.SCATTERSHOT, GunMods.GAS_VENT);
    }

    @Override
    protected void shape(ShotComponentMap c) {}
}
