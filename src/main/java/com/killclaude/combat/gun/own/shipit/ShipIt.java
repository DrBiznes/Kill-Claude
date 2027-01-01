package com.killclaude.combat.gun.own.shipit;

import static com.killclaude.combat.gun.own.shipit.ShipItTuning.*;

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

/** Ship It. A rocket with a huge blast, and four hotfixes that fly out of it. After every fourth a container falls out of the sky. */
public final class ShipIt extends OwnGun {
    public static final ShotKind<RocketShot> ROCKET = ShotModule.kind("rocket_shot", RocketShot::new);
    public static final ShotKind<HotfixShot> HOTFIX = ShotModule.kind("hotfix_shot", HotfixShot::new);

    public static final ShotKind<ContainerShot> CONTAINER = ShotModule.kind("ship_it_container", ContainerShot::new);

    public static final DeferredHolder<SoundEvent, SoundEvent> SHOOT = sound("ship_it", "shoot");
    public static final DeferredHolder<SoundEvent, SoundEvent> LAUNCH = sound("ship_it", "launch");
    public static final DeferredHolder<SoundEvent, SoundEvent> BUTTON = sound("ship_it", "button");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLAST = sound("ship_it", "blast");
    public static final DeferredHolder<SoundEvent, SoundEvent> POP = sound("ship_it", "pop");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMING = sound("ship_it", "coming");
    public static final DeferredHolder<SoundEvent, SoundEvent> LANDED = sound("ship_it", "landed");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHIPPED = sound("ship_it", "shipped");

    /** What {@code ShipItClient} draws: boards that fly out of the blast, and whoever is dead packed and sent off. */
    public static final int PLANKS = 1, KILL = 2;

    public static final ShipIt GUN = new ShipIt();

    private ShipIt() {
        super("ship_it", Tier.LEGENDARY, 0xFF7A2A, BuildTag.HEAVY, BuildTag.AREA);
    }

    @Override
    public String fact() {
        return "rocket launcher, two slow rockets with a huge blast and four small homing rockets after it; every few of them a whole shipping container falls on the spot";
    }

    @Override
    public boolean moves() {
        return true;
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(SHIP_MAGAZINE, 1, SHIP_RELOAD_TICKS, FireMode.SEMI, ArmPoseKind.RIFLE,
                        sounds(ShotComponentTemplate.builder(SHIP_DAMAGE, 0.5, 0, SHIP_FIRE_DELAY, RecoilProfile.of(11, .5f, 1.2f, 4096)), SHOOT, 1, IronsArtificeSounds.BULLET_ECHO_GENERIC_PISTOL, 0.6f)
                                .set(ShotComponents.MUZZLE_FLASH, ShipIt::flash).build())
                .reloadCues(ReloadCueStack.of(
                        new ReloadCue(0.5f, PlayableSound.of(IronsArtificeSounds.BLUNDERBUSS_RELOAD_OPEN, 1, 0.7f, 0.8f)),
                        new ReloadCue(1.4f, PlayableSound.of(IronsArtificeSounds.BLUNDERBUSS_RELOAD_LOAD, 1, 0.7f, 0.8f)),
                        new ReloadCue(2.1f, PlayableSound.of(IronsArtificeSounds.BLUNDERBUSS_RELOAD_CLOSE, 1, 0.7f, 0.8f))))
                .equipSound(PlayableSound.of(IronsArtificeSounds.MUSKET_EQUIP, 0.75f, 0.7f, 0.8f))
                .build();
    }

    private static MuzzleFlashSettings flash() {
        MuzzleFlashSettings flash = GunFx.flash(new GunSprite(KcIds.id("textures/gun/ship_it/flash.png"), 5, 0.6f, 1.5f, 0xFFFFFF, false, false), GunSprite.kit("star", 3, 0.9f).tint(0xFFC060).glowing());
        return GunFx.throwing(flash, new GunSprite(KcIds.id("textures/gun/ship_it/peanut.png"), 16, 0.09f, 1, 0xFFFFFF, false, false), 9, 0.22f);
    }

    @Override
    public int charge() {
        return SHIP_CHARGE;
    }

    /** Its flash and its hits are its own. */
    @Override
    protected void dress(ShotProfile shot) {}

    @Override
    protected void onKill(ServerPlayer shooter, LivingEntity target, DamageEvent hit) {
        Vec3 at = target.position();
        GunFx.tell(shooter, this, KILL, at, at, 1, target);
        GunFx.sound(shooter.serverLevel(), at, SHIPPED, 1, 0.9f + shooter.getRandom().nextFloat() * 0.2f);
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
