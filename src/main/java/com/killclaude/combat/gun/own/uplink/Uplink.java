package com.killclaude.combat.gun.own.uplink;

import static com.killclaude.combat.gun.own.uplink.UplinkTuning.*;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.GunSprite;
import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.combat.gun.shot.ShotKind;
import com.killclaude.combat.gun.shot.ShotModule;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;

/** Uplink. Marks a spot, and a satellite comes and puts a pillar of light on it. Once a magazine the light opens up. */
public final class Uplink extends OwnGun {
    public static final ShotKind<PillarShot> PILLAR = ShotModule.kind("pillar_shot", PillarShot::new);

    public static final DeferredHolder<SoundEvent, SoundEvent> SHOOT = sound("uplink", "shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> CALLED = sound("uplink", "called");
    public static final DeferredHolder<SoundEvent, SoundEvent> CAME_DOWN = sound("uplink", "came_down");
    public static final DeferredHolder<SoundEvent, SoundEvent> HUMS = sound("uplink", "hums");
    public static final DeferredHolder<SoundEvent, SoundEvent> OPENED = sound("uplink", "opened");
    public static final DeferredHolder<SoundEvent, SoundEvent> LEFT = sound("uplink", "left");
    public static final DeferredHolder<SoundEvent, SoundEvent> BEAMED = sound("uplink", "beamed");

    /** What {@code UplinkClient} draws: the light as wide as it gets, the satellite on its way out, and whoever is dead beamed up. */
    public static final int FULL = 1, LEAVES = 2, KILL = 3;

    public static final Uplink GUN = new Uplink();

    private Uplink() {
        super("uplink", Tier.LEGENDARY, 0x9AE8FF, BuildTag.RAPID, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "marks a spot and a pillar of light comes down that follows the aim slowly; hurts everybody in it, and every so many rounds opens up wide for one great blow; weak against fast enemies";
    }

    @Override
    public boolean moves() {
        return true;
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(UPLINK_MAGAZINE, 1, UPLINK_RELOAD_TICKS, FireMode.AUTO, ArmPoseKind.PISTOL,
                        sounds(ShotComponentTemplate.builder(UPLINK_DAMAGE, 0, 0, UPLINK_FIRE_DELAY, RecoilProfile.of(0.5f, .5f, 1.2f, 4096)), SHOOT, 1, IronsArtificeSounds.BULLET_ECHO_GENERIC_PISTOL, 2f)
                                .set(ShotComponents.MUZZLE_FLASH, Uplink::flash).build())
                .reloadCues(ReloadCueStack.of(
                        new ReloadCue(0.4f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_EJECT_MAG, 1, 1.7f, 1.8f)),
                        new ReloadCue(1.4f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_INSERT_MAG, 1, 1.7f, 1.8f))))
                .equipSound(PlayableSound.of(IronsArtificeSounds.SIX_SHOOTER_EQUIP, 0.75f, 1.6f, 1.7f))
                .build();
    }

    /** A call that goes out. It fires fast, so it is small and soon gone. */
    private static MuzzleFlashSettings flash() {
        return GunFx.flash(new GunSprite(KcIds.id("textures/gun/uplink/wave.png"), 5, 0.45f, 1.5f, 0x9AE8FF, false, false), GunSprite.kit("soft", 3, 0.4f).tint(0x9AE8FF).glowing());
    }

    @Override
    public int charge() {
        return UPLINK_CHARGE;
    }

    /** Its flash and its hits are its own. */
    @Override
    protected void dress(ShotProfile shot) {}

    @Override
    protected void onKill(ServerPlayer shooter, LivingEntity target, DamageEvent hit) {
        Vec3 at = target.position();
        GunFx.tell(shooter, this, KILL, at, at, 1, target);
        GunFx.sound(shooter.serverLevel(), at, BEAMED, 0.9f, 1);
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
