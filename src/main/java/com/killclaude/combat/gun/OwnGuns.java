package com.killclaude.combat.gun;

import com.killclaude.KillClaude;
import com.killclaude.sound.KcSounds;
import io.redspace.irons_artifice.client.particle.ColorTransitionParticleOption;
import io.redspace.irons_artifice.client.sounds.GunShotSoundSettings;
import io.redspace.irons_artifice.data.FireMode;
import io.redspace.irons_artifice.data.MuzzleFlashSettings;
import io.redspace.irons_artifice.data.MuzzleFlashType;
import io.redspace.irons_artifice.data.PlayableSound;
import io.redspace.irons_artifice.data.RecoilProfile;
import io.redspace.irons_artifice.data.ReloadCue;
import io.redspace.irons_artifice.data.ReloadCueStack;
import io.redspace.irons_artifice.data.ShotComponentTemplate;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.gun.ArmPoseKind;
import io.redspace.irons_artifice.gun.GunProfile;
import io.redspace.irons_artifice.item.GunItem;
import io.redspace.irons_artifice.registry.IronsArtificeSounds;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Guns we register ourselves on Iron's Arms' API (COMBAT §2.2, docs/m1b/arsenal.md §2a). Iron's Arms
 * finds every {@code GunItem} in the registry and gives it a renderer that looks for
 * {@code geo/item/<id>}, {@code animations/item/<id>} and {@code textures/item/<id>} in the gun's own
 * namespace, so a new gun is one entry here plus its art. Sounds are Iron's Arms' own, by reference.
 */
public final class OwnGuns {
    private OwnGuns() {}

    /** Player things are teal (COMBAT §1 rule 3). */
    static final int TEAL = 0x1AF2D9;
    static final int TEAL_DARK = 0x07443D;

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(KillClaude.MODID);

    /** SMG: weak, fast, wide spread. */
    public static final DeferredItem<GunItem> TOKEN_STREAM = ITEMS.registerItem("token_stream",
            properties -> new GunItem(properties, tokenStream()));

    /** Our own shots fly from these three (docs/m1b/arsenal.md §2c). */
    public static final DeferredItem<GunItem> DUCK_LAUNCHER = ITEMS.registerItem("duck_launcher", properties -> new GunItem(properties, duckLauncher()));
    public static final DeferredItem<GunItem> POPUP_BLOCKER = ITEMS.registerItem("popup_blocker", properties -> new GunItem(properties, popupBlocker()));
    public static final DeferredItem<GunItem> NOT_FOUND = ITEMS.registerItem("not_found", properties -> new GunItem(properties, notFound()));

    /** The big ones (docs/m1b/arsenal.md §2e). */
    public static final DeferredItem<GunItem> KERNEL_PANIC = ITEMS.registerItem("kernel_panic", properties -> new GunItem(properties, kernelPanic()));
    public static final DeferredItem<GunItem> BEAM_SEARCH = ITEMS.registerItem("beam_search", properties -> new GunItem(properties, beamSearch()));
    public static final DeferredItem<GunItem> SHIP_IT = ITEMS.registerItem("ship_it", properties -> new GunItem(properties, shipIt()));
    public static final DeferredItem<GunItem> UPLINK = ITEMS.registerItem("uplink", properties -> new GunItem(properties, uplink()));

    static void init(IEventBus modBus) {
        ITEMS.register(modBus);
    }

    private static GunProfile tokenStream() {
        return GunProfile.builder(OwnTuning.TOKEN_STREAM_MAGAZINE, OwnTuning.TOKEN_STREAM_SLOTS, OwnTuning.TOKEN_STREAM_RELOAD_TICKS,
                        FireMode.AUTO, ArmPoseKind.RIFLE,
                        ShotComponentTemplate.builder(OwnTuning.TOKEN_STREAM_DAMAGE, OwnTuning.TOKEN_STREAM_SPREAD, 0,
                                        OwnTuning.TOKEN_STREAM_FIRE_DELAY, RecoilProfile.of(3.0f, .5f, 1.3f, 4096))
                                .knockback(OwnTuning.TOKEN_STREAM_KNOCKBACK)
                                .gunshotSound(
                                        GunShotSoundSettings.standardShot(IronsArtificeSounds.CLOCKWORK_RIFLE_SHOOT, 1.5f),
                                        GunShotSoundSettings.standardEcho(IronsArtificeSounds.BULLET_ECHO_GENERIC_PISTOL, 1.4f),
                                        PlayableSound.holder(SoundEvents.DISPENSER_FAIL))
                                .set(ShotComponents.MUZZLE_FLASH, OwnGuns::flash)
                                .modify(c -> c.getOrCreate(ShotComponents.PARTICLE_TRAIL).add(ColorTransitionParticleOption.bulletTrail(TEAL, TEAL_DARK)))
                                .build())
                .reloadCues(ReloadCueStack.of(
                        new ReloadCue(0.30f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_EJECT_MAG, 1.25f, 1.15f, 1.3f)),
                        new ReloadCue(1.00f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_INSERT_MAG, 1.25f, 1.15f, 1.3f))))
                .equipSound(PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_EQUIP, 0.75f, 1.2f, 1.3f))
                .build();
    }

    private static MuzzleFlashSettings flash() {
        MuzzleFlashSettings flash = MuzzleFlashSettings.of(MuzzleFlashType.SMALL_STAR, MuzzleFlashType.SMALL_CROSS);
        flash.addTint(TEAL);
        return flash;
    }

    /** One slot: it holds what they shoot. */
    private static GunProfile duckLauncher() {
        return GunProfile.builder(OwnTuning.DUCK_MAGAZINE, 1, OwnTuning.DUCK_RELOAD_TICKS, FireMode.SEMI, ArmPoseKind.RIFLE,
                        ShotComponentTemplate.builder(OwnTuning.DUCK_DAMAGE, OwnTuning.DUCK_SPREAD, 0, OwnTuning.DUCK_FIRE_DELAY, RecoilProfile.of(7.0f, .6f, 1.2f, 4096))
                                .gunshotSound(
                                        GunShotSoundSettings.standardShot(KcSounds.DUCK_SHOOT, 1),
                                        GunShotSoundSettings.standardEcho(IronsArtificeSounds.BULLET_ECHO_GENERIC_PISTOL, 0.8f),
                                        PlayableSound.holder(SoundEvents.DISPENSER_FAIL))
                                .set(ShotComponents.MUZZLE_FLASH, OwnGuns::flash)
                                .build())
                .reloadCues(ReloadCueStack.of(
                        new ReloadCue(0.35f, PlayableSound.of(IronsArtificeSounds.BLUNDERBUSS_RELOAD_OPEN, 1, 1.15f, 1.3f)),
                        new ReloadCue(0.95f, PlayableSound.of(KcSounds.DUCK_QUACK, 0.5f, 1.2f, 1.4f)),
                        new ReloadCue(1.45f, PlayableSound.of(IronsArtificeSounds.BLUNDERBUSS_RELOAD_CLOSE, 1, 1.15f, 1.3f))))
                .equipSound(PlayableSound.of(KcSounds.DUCK_QUACK, 0.5f, 1, 1.1f))
                .build();
    }

    private static GunProfile popupBlocker() {
        return GunProfile.builder(OwnTuning.WINDOW_MAGAZINE, 1, OwnTuning.WINDOW_RELOAD_TICKS, FireMode.AUTO, ArmPoseKind.RIFLE,
                        ShotComponentTemplate.builder(OwnTuning.WINDOW_DAMAGE, OwnTuning.WINDOW_SPREAD, 0, OwnTuning.WINDOW_FIRE_DELAY, RecoilProfile.of(2.5f, .4f, 1.3f, 4096))
                                .gunshotSound(
                                        GunShotSoundSettings.standardShot(KcSounds.WINDOW_SHOOT, 1),
                                        GunShotSoundSettings.standardEcho(IronsArtificeSounds.BULLET_ECHO_GENERIC_PISTOL, 1.6f),
                                        PlayableSound.holder(SoundEvents.DISPENSER_FAIL))
                                .set(ShotComponents.MUZZLE_FLASH, OwnGuns::flash)
                                .build())
                .reloadCues(ReloadCueStack.of(
                        new ReloadCue(0.35f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_EJECT_MAG, 1, 1.3f, 1.45f)),
                        new ReloadCue(1.15f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_INSERT_MAG, 1, 1.3f, 1.45f))))
                .equipSound(PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_EQUIP, 0.75f, 1.35f, 1.45f))
                .build();
    }

    private static GunProfile notFound() {
        return GunProfile.builder(OwnTuning.LOST_MAGAZINE, 1, OwnTuning.LOST_RELOAD_TICKS, FireMode.SEMI, ArmPoseKind.PISTOL,
                        ShotComponentTemplate.builder(OwnTuning.LOST_DAMAGE, 0, 0, OwnTuning.LOST_FIRE_DELAY, RecoilProfile.of(6.0f, .5f, 1.2f, 4096))
                                .gunshotSound(
                                        GunShotSoundSettings.standardShot(IronsArtificeSounds.SIX_SHOOTER_SHOOT, 1.5f),
                                        GunShotSoundSettings.standardEcho(IronsArtificeSounds.BULLET_ECHO_GENERIC_PISTOL, 0.7f),
                                        PlayableSound.holder(SoundEvents.DISPENSER_FAIL))
                                .set(ShotComponents.MUZZLE_FLASH, OwnGuns::flash)
                                .build())
                .reloadCues(ReloadCueStack.of(
                        new ReloadCue(0.3f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_EJECT_MAG, 1, 1.45f, 1.6f)),
                        new ReloadCue(1, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_INSERT_MAG, 1, 1.45f, 1.6f))))
                .equipSound(PlayableSound.of(IronsArtificeSounds.SIX_SHOOTER_EQUIP, 0.75f, 1.3f, 1.4f))
                .build();
    }

    /** A shot of one of the big ones: its own sound from the game's, an echo, and our flash. */
    private static ShotComponentTemplate.Builder big(double damage, double spread, int delay, float recoil, Holder<SoundEvent> sound, float pitch, float echo) {
        return ShotComponentTemplate.builder(damage, spread, 0, delay, RecoilProfile.of(recoil, .5f, 1.2f, 4096))
                .gunshotSound(GunShotSoundSettings.standardShot(sound, pitch), GunShotSoundSettings.standardEcho(IronsArtificeSounds.BULLET_ECHO_GENERIC_PISTOL, echo), PlayableSound.holder(SoundEvents.DISPENSER_FAIL))
                .set(ShotComponents.MUZZLE_FLASH, OwnGuns::flash);
    }

    private static GunProfile kernelPanic() {
        return GunProfile.builder(OwnTuning.PANIC_MAGAZINE, 1, OwnTuning.PANIC_RELOAD_TICKS, FireMode.SEMI, ArmPoseKind.RIFLE,
                        big(OwnTuning.PANIC_DAMAGE, OwnTuning.PANIC_SPREAD, OwnTuning.PANIC_FIRE_DELAY, 8, IronsArtificeSounds.BLUNDERBUSS_SHOOT, 1.3f, 0.7f).build())
                .reloadCues(ReloadCueStack.of(
                        new ReloadCue(0.4f, PlayableSound.of(IronsArtificeSounds.BLUNDERBUSS_RELOAD_OPEN, 1, 0.9f, 1)),
                        new ReloadCue(1.1f, PlayableSound.of(IronsArtificeSounds.BLUNDERBUSS_RELOAD_LOAD, 1, 0.9f, 1)),
                        new ReloadCue(1.6f, PlayableSound.of(IronsArtificeSounds.BLUNDERBUSS_RELOAD_CLOSE, 1, 0.9f, 1))))
                .equipSound(PlayableSound.of(IronsArtificeSounds.MUSKET_EQUIP, 0.75f, 0.9f, 1))
                .build();
    }

    private static GunProfile beamSearch() {
        return GunProfile.builder(OwnTuning.BEAM_MAGAZINE, 1, OwnTuning.BEAM_RELOAD_TICKS, FireMode.AUTO, ArmPoseKind.RIFLE,
                        big(OwnTuning.BEAM_DAMAGE, 0, OwnTuning.BEAM_FIRE_DELAY, 0.8f, PlayableSound.holder(SoundEvents.AMETHYST_BLOCK_RESONATE), 1.7f, 1.8f).build())
                .reloadCues(ReloadCueStack.of(
                        new ReloadCue(0.3f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_EJECT_MAG, 1, 1.5f, 1.6f)),
                        new ReloadCue(1.1f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_INSERT_MAG, 1, 1.5f, 1.6f))))
                .equipSound(PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_EQUIP, 0.75f, 1.5f, 1.6f))
                .build();
    }

    private static GunProfile shipIt() {
        return GunProfile.builder(OwnTuning.SHIP_MAGAZINE, 1, OwnTuning.SHIP_RELOAD_TICKS, FireMode.SEMI, ArmPoseKind.RIFLE,
                        big(OwnTuning.SHIP_DAMAGE, 0.5, OwnTuning.SHIP_FIRE_DELAY, 11, PlayableSound.holder(SoundEvents.FIREWORK_ROCKET_LAUNCH), 0.6f, 0.6f).build())
                .reloadCues(ReloadCueStack.of(
                        new ReloadCue(0.5f, PlayableSound.of(IronsArtificeSounds.BLUNDERBUSS_RELOAD_OPEN, 1, 0.7f, 0.8f)),
                        new ReloadCue(1.4f, PlayableSound.of(IronsArtificeSounds.BLUNDERBUSS_RELOAD_LOAD, 1, 0.7f, 0.8f)),
                        new ReloadCue(2.1f, PlayableSound.of(IronsArtificeSounds.BLUNDERBUSS_RELOAD_CLOSE, 1, 0.7f, 0.8f))))
                .equipSound(PlayableSound.of(IronsArtificeSounds.MUSKET_EQUIP, 0.75f, 0.7f, 0.8f))
                .build();
    }

    private static GunProfile uplink() {
        return GunProfile.builder(OwnTuning.UPLINK_MAGAZINE, 1, OwnTuning.UPLINK_RELOAD_TICKS, FireMode.AUTO, ArmPoseKind.PISTOL,
                        big(OwnTuning.UPLINK_DAMAGE, 0, OwnTuning.UPLINK_FIRE_DELAY, 0.5f, PlayableSound.holder(SoundEvents.AMETHYST_BLOCK_CHIME), 0.8f, 2f).build())
                .reloadCues(ReloadCueStack.of(
                        new ReloadCue(0.4f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_EJECT_MAG, 1, 1.7f, 1.8f)),
                        new ReloadCue(1.4f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_INSERT_MAG, 1, 1.7f, 1.8f))))
                .equipSound(PlayableSound.of(IronsArtificeSounds.SIX_SHOOTER_EQUIP, 0.75f, 1.6f, 1.7f))
                .build();
    }
}
