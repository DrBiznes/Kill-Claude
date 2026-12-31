package com.killclaude.combat.gun.own.helloworld;

import static com.killclaude.combat.gun.own.helloworld.HelloWorldTuning.*;

import com.killclaude.combat.gun.GunMods;
import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.combat.gun.shot.ShotKind;
import com.killclaude.combat.gun.shot.ShotModule;
import net.neoforged.bus.api.IEventBus;
import com.killclaude.combat.gun.own.flamewar.BulletCostume;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import io.redspace.irons_artifice.data.FireMode;
import io.redspace.irons_artifice.data.HandOccupancy;
import io.redspace.irons_artifice.data.MuzzleFlashType;
import io.redspace.irons_artifice.data.PlayableSound;
import io.redspace.irons_artifice.data.RecoilProfile;
import io.redspace.irons_artifice.data.ReloadCueStack;
import io.redspace.irons_artifice.data.ShotComponentMap;
import io.redspace.irons_artifice.data.ShotComponentTemplate;
import io.redspace.irons_artifice.gun.ArmPoseKind;
import io.redspace.irons_artifice.gun.GunProfile;
import io.redspace.irons_artifice.gun.GunState;
import io.redspace.irons_artifice.registry.IronsArtificeSounds;
import java.util.List;
import net.minecraft.resources.ResourceLocation;

/** Hot Take. The plain one: six shots and a quick reload. */
public final class HelloWorld extends OwnGun {
    public static final ShotKind<ToastShot> TOAST = ShotModule.kind("hello_world_toast", ToastShot::new);

    public static final HelloWorld GUN = new HelloWorld();

    private HelloWorld() {
        super("hello_world", Tier.COMMON, 0xFFB45A, BuildTag.RAPID);
    }

    @Override
    public String fact() {
        return "six shots and a quick reload, plain and dependable";
    }

    @Override
    public double power() {
        return 2.3;
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(MAGAZINE, SLOTS, RELOAD_TICKS, FireMode.SEMI, ArmPoseKind.PISTOL,
                        sounds(ShotComponentTemplate.builder(DAMAGE, SPREAD, BLOWBACK, FIRE_DELAY, RecoilProfile.of(25, .33f, 1.7f, 0)), IronsArtificeSounds.BLACKPOWDER_REVOLVER_SHOOT, 1, IronsArtificeSounds.BULLET_ECHO_GENERIC_PISTOL, 0.9f)
                                .muzzleFlash(MuzzleFlashType.LARGE)
                                .build())
                .reloadCues(ReloadCueStack.of(
                        cue(0.0, IronsArtificeSounds.BLACKPOWDER_REVOLVER_RELOAD_START, 1.25f, 1),
                        cue(1.33, IronsArtificeSounds.BLACKPOWDER_REVOLVER_RELOAD_MID, 1.25f, 1),
                        cue(1.71, IronsArtificeSounds.BLACKPOWDER_REVOLVER_RELOAD_END, 1.25f, 1)))
                .equipSound(PlayableSound.of(IronsArtificeSounds.BLACKPOWDER_REVOLVER_EQUIP, 0.75f, 0.9f, 1.1f))
                .occupancy(GunState.RELOAD, HandOccupancy.BOTH)
                .build();
    }

    @Override
    protected List<ResourceLocation> extras() {
        return List.of(GunMods.GUN_OIL);
    }

    @Override
    protected void shape(ShotComponentMap c) {
        BulletCostume.slow(c);
    }

    @Override
    protected void init(IEventBus gameBus) {
        BulletCostume.follow(gameBus, this, TOAST, shot -> false);
    }
}
