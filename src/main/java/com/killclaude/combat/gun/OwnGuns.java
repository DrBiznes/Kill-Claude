package com.killclaude.combat.gun;

import com.killclaude.KillClaude;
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
                                .set(ShotComponents.MUZZLE_FLASH, () -> {
                                    MuzzleFlashSettings flash = MuzzleFlashSettings.of(MuzzleFlashType.SMALL_STAR, MuzzleFlashType.SMALL_CROSS);
                                    flash.addTint(TEAL);
                                    return flash;
                                })
                                .modify(c -> c.getOrCreate(ShotComponents.PARTICLE_TRAIL).add(ColorTransitionParticleOption.bulletTrail(TEAL, TEAL_DARK)))
                                .build())
                .reloadCues(ReloadCueStack.of(
                        new ReloadCue(0.30f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_EJECT_MAG, 1.25f, 1.15f, 1.3f)),
                        new ReloadCue(1.00f, PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_INSERT_MAG, 1.25f, 1.15f, 1.3f))))
                .equipSound(PlayableSound.of(IronsArtificeSounds.CLOCKWORK_RIFLE_EQUIP, 0.75f, 1.2f, 1.3f))
                .build();
    }
}
