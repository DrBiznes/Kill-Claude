package com.killclaude.combat.gun.own.shipit;

import static com.killclaude.combat.gun.own.shipit.ShipItTuning.*;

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

/** Ship It. A rocket with a huge blast, and four hotfixes that fly out of it. */
public final class ShipIt extends OwnGun {
    public static final ShotKind<RocketShot> ROCKET = ShotModule.kind("rocket_shot", RocketShot::new);
    public static final ShotKind<HotfixShot> HOTFIX = ShotModule.kind("hotfix_shot", HotfixShot::new);

    public static final ShipIt GUN = new ShipIt();

    private ShipIt() {
        super("ship_it", Tier.LEGENDARY, 0xFF7A2A, BuildTag.HEAVY, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "rocket launcher, two slow rockets with a huge blast and four small homing rockets after it";
    }

    @Override
    public boolean moves() {
        return true;
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(SHIP_MAGAZINE, 1, SHIP_RELOAD_TICKS, FireMode.SEMI, ArmPoseKind.RIFLE,
                        sounds(ShotComponentTemplate.builder(SHIP_DAMAGE, 0.5, 0, SHIP_FIRE_DELAY, RecoilProfile.of(11, .5f, 1.2f, 4096)), PlayableSound.holder(SoundEvents.FIREWORK_ROCKET_LAUNCH), 0.6f, IronsArtificeSounds.BULLET_ECHO_GENERIC_PISTOL, 0.6f)
                                .set(ShotComponents.MUZZLE_FLASH, OwnGun::smallFlash).build())
                .reloadCues(ReloadCueStack.of(
                        new ReloadCue(0.5f, PlayableSound.of(IronsArtificeSounds.BLUNDERBUSS_RELOAD_OPEN, 1, 0.7f, 0.8f)),
                        new ReloadCue(1.4f, PlayableSound.of(IronsArtificeSounds.BLUNDERBUSS_RELOAD_LOAD, 1, 0.7f, 0.8f)),
                        new ReloadCue(2.1f, PlayableSound.of(IronsArtificeSounds.BLUNDERBUSS_RELOAD_CLOSE, 1, 0.7f, 0.8f))))
                .equipSound(PlayableSound.of(IronsArtificeSounds.MUSKET_EQUIP, 0.75f, 0.7f, 0.8f))
                .build();
    }

    @Override
    protected String modifier() {
        return "rockets";
    }

    @Override
    protected Object[] numbers() {
        return new Object[] {SHIP_HOTFIXES};
    }

    @Override
    protected void shape(ShotComponentMap c) {
        shoots(c, ROCKET);
    }
}
