package com.killclaude.combat.gun.own.notfound;

import static com.killclaude.combat.gun.own.notfound.NotFoundTuning.*;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.GunSprite;
import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.combat.gun.shot.ShotKind;
import com.killclaude.combat.gun.shot.ShotModule;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import io.redspace.irons_artifice.client.sounds.GunShotSoundSettings;
import io.redspace.irons_artifice.data.FireMode;
import io.redspace.irons_artifice.data.MuzzleFlashSettings;
import io.redspace.irons_artifice.data.PlayableSound;
import io.redspace.irons_artifice.data.RecoilProfile;
import io.redspace.irons_artifice.data.ReloadCue;
import io.redspace.irons_artifice.data.ReloadCueStack;
import io.redspace.irons_artifice.data.ShotComponentMap;
import io.redspace.irons_artifice.data.ShotComponentTemplate;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.gun.ArmPoseKind;
import io.redspace.irons_artifice.gun.GunProfile;
import io.redspace.irons_artifice.gun.ShotProfile;
import io.redspace.irons_artifice.registry.IronsArtificeSounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;

/** 404. Bullets that vanish in front of you and turn up behind the nearest enemy. Every fourth that finds one deletes it. */
public final class NotFound extends OwnGun {
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOOT = sound("not_found", "shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> GONE = sound("not_found", "gone");
    public static final DeferredHolder<SoundEvent, SoundEvent> FOUND = sound("not_found", "found");
    public static final DeferredHolder<SoundEvent, SoundEvent> NOBODY = sound("not_found", "nobody");
    public static final DeferredHolder<SoundEvent, SoundEvent> HIT = sound("not_found", "hit");
    public static final DeferredHolder<SoundEvent, SoundEvent> DELETED = sound("not_found", "deleted");
    public static final DeferredHolder<SoundEvent, SoundEvent> KILLED = sound("not_found", "killed");
    public static final ShotKind<LostShot> LOST = ShotModule.kind("lost_shot", LostShot::new);

    /** What {@code NotFoundClient} draws: a body that slips, one that is deleted, and one that never comes back. */
    public static final int SLIP = 1, DELETE = 2, KILL = 3;
    /** The pink of a picture that isn't there. */
    public static final int PINK = 0xF83CF8;

    public static final NotFound GUN = new NotFound();

    private NotFound() {
        super("not_found", Tier.LEGENDARY, PINK, BuildTag.HEAVY);
    }

    @Override
    public String fact() {
        return "pistol whose bullets vanish and turn up behind the nearest enemy, even through walls; every few of them the enemy itself is deleted for a moment, which hurts everybody near it too";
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
                                        GunShotSoundSettings.standardShot(SHOOT, 1),
                                        GunShotSoundSettings.standardEcho(IronsArtificeSounds.BULLET_ECHO_GENERIC_PISTOL, 0.7f),
                                        PlayableSound.holder(SoundEvents.DISPENSER_FAIL))
                                .set(ShotComponents.MUZZLE_FLASH, NotFound::flash)
                                .build())
                .reloadCues(ReloadCueStack.of(
                        new ReloadCue(0.3f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_EJECT_MAG, 1, 1.45f, 1.6f)),
                        new ReloadCue(1, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_INSERT_MAG, 1, 1.45f, 1.6f))))
                .equipSound(PlayableSound.of(IronsArtificeSounds.SIX_SHOOTER_EQUIP, 0.75f, 1.3f, 1.4f))
                .build();
    }

    private static MuzzleFlashSettings flash() {
        MuzzleFlashSettings flash = GunFx.flash(GunSprite.kit("flash", 3, 0.7f).tint(PINK).glowing(), new GunSprite(KcIds.id("textures/gun/not_found/burst.png"), 6, 0.9f, 1.2f, 0xFFFFFF, false, false));
        return GunFx.throwing(flash, new GunSprite(KcIds.id("textures/gun/not_found/square.png"), 9, 0.07f, 1, 0xFFFFFF, false, false), 5, 0.12f);
    }

    @Override
    public int charge() {
        return LOST_CHARGE;
    }

    /** Its flash and its hits are its own. */
    @Override
    protected void dress(ShotProfile shot) {}

    @Override
    protected void onKill(ServerPlayer shooter, LivingEntity target, DamageEvent hit) {
        Vec3 at = target.getBoundingBox().getCenter();
        GunFx.tell(shooter, this, KILL, at, at, 1, target);
        GunFx.sound(shooter.serverLevel(), at, KILLED, 1, 1);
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
