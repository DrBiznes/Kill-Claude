package com.killclaude.combat.gun.own;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunMods;
import com.killclaude.combat.gun.shot.ShotKind;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.sound.KcSounds;
import io.redspace.irons_artifice.client.sounds.GunShotSoundSettings;
import io.redspace.irons_artifice.data.MuzzleFlashSettings;
import io.redspace.irons_artifice.data.MuzzleFlashType;
import io.redspace.irons_artifice.data.PlayableSound;
import io.redspace.irons_artifice.data.ReloadCue;
import io.redspace.irons_artifice.data.ShotComponentMap;
import io.redspace.irons_artifice.data.ShotComponentTemplate;
import io.redspace.irons_artifice.gun.GunProfile;
import io.redspace.irons_artifice.gun.ShotProfile;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * One gun of our own: everything the game asks about it. Each lives in a folder of its own with one class that extends this, and stands in
 * {@link OwnGuns#ALL}. Its id is at once the item, the build, the model, the sounds and the texts (docs/m1b/gun_rework.md §1).
 */
public abstract class OwnGun {
    private final String id;
    private final Tier tier;
    private final int colour;
    private final Set<BuildTag> tags;

    /** @param colour the gun's own, for its flash, its tracer and what the kit tints */
    protected OwnGun(String id, Tier tier, int colour, BuildTag tag, BuildTag... tags) {
        this.id = id;
        this.tier = tier;
        this.colour = colour;
        this.tags = BuildTag.of(tag, tags);
    }

    public final String id() {
        return id;
    }

    public final Tier tier() {
        return tier;
    }

    public final int colour() {
        return colour;
    }

    public final Set<BuildTag> tags() {
        return tags;
    }

    /** Its item, and with that the frame of its build. */
    public final ResourceLocation itemId() {
        return KcIds.id(id);
    }

    /** Everything built into it: its trick first, then {@link #extras}. */
    public final List<ResourceLocation> modifiers() {
        return Stream.concat(Stream.of(GunMods.own(modifier())), extras().stream()).toList();
    }

    // --- What a gun says of itself --------------------------------------------------------------------

    /** Magazine, reload, fire mode, and the shot before any modifier. */
    protected abstract GunProfile profile();

    /** Its trick, put on every shot: a kind of shot of its own ({@link #shoots}) or effects on Iron's Arms' bullet. Called on both sides and often, so it only sets components. */
    protected abstract void shape(ShotComponentMap shot);

    /** The numbers its line {@code killclaude.modifier.<modifier>} shows. */
    protected Object[] numbers() {
        return new Object[0];
    }

    /** Name of the modifier that carries the trick, without {@code _modifier}. It is in saved guns: never change one that has been played. */
    protected String modifier() {
        return id;
    }

    /** Iron's Arms' modifiers it is built with besides its trick ({@code GunMods}). Each needs a slot in {@link #profile}. */
    protected List<ResourceLocation> extras() {
        return List.of();
    }

    /** Multiplies its bullets' damage, and what its own shots are given, on top of {@link #profile} ({@code GunPower}). */
    public double power() {
        return 1;
    }

    /** What it is, for the director: one short sentence without numbers. */
    public abstract String fact();

    /** Whether its animations have a {@code living} one, which loops all the time it is held. Every Legendary's has. */
    public boolean moves() {
        return false;
    }

    /** How many steps its payoff takes ({@link Charge}), 0 without one. The gun shows how far it is. */
    public int charge() {
        return 0;
    }

    /** What its tier adds to a shot ({@link GunLadder}). A gun that brings its own flash and tracer overrides this. */
    protected void dress(ShotProfile shot) {
        GunLadder.dress(shot, tier, colour);
    }

    /** Server: a hit of this gun landed, of any kind. {@code hit.kind} tells the shot (RANGED) from its blast (AREA). */
    protected void onHit(ServerPlayer shooter, LivingEntity target, DamageEvent hit) {}

    /** Server: a hit of this gun killed. */
    protected void onKill(ServerPlayer shooter, LivingEntity target, DamageEvent hit) {}

    /** Listeners and anything else it needs once, on both sides. */
    protected void init(IEventBus gameBus) {}

    // --- For its fields -------------------------------------------------------------------------------

    /** A sound with a name of its own, {@code gun.<gun>.<name>}. What it is made of stands in {@code src/main/sounds/guns/<gun>.json}, its subtitle in the gun's text file. */
    protected static DeferredHolder<SoundEvent, SoundEvent> sound(String gun, String name) {
        return KcSounds.gun(gun, name);
    }

    // --- For the profile ------------------------------------------------------------------------------

    /** This shot isn't a bullet: one of these flies in its place, with its damage, its spread and its way. */
    protected static void shoots(ShotComponentMap shot, ShotKind<?> kind) {
        shot.set(ArtificeBridge.OWN_SHOT, kind);
    }

    /** The sound of a shot, its echo from afar, and Iron's Arms' click when it is empty. */
    protected static ShotComponentTemplate.Builder sounds(ShotComponentTemplate.Builder shot, Holder<SoundEvent> sound, float pitch, Holder<SoundEvent> echo, float echoPitch) {
        return shot.gunshotSound(GunShotSoundSettings.standardShot(sound, pitch), GunShotSoundSettings.standardEcho(echo, echoPitch),
                PlayableSound.holder(SoundEvents.DISPENSER_FAIL));
    }

    /** A sound of the reload, {@code at} seconds into it. Its pitch wanders by a tenth. */
    protected static ReloadCue cue(double at, Holder<SoundEvent> sound, float volume, float pitch) {
        return new ReloadCue((float) at, PlayableSound.of(sound, volume, pitch * 0.95f, pitch * 1.05f));
    }

    /** Iron's Arms' small flash. The ladder tints it from Rare on. */
    protected static MuzzleFlashSettings smallFlash() {
        return MuzzleFlashSettings.of(MuzzleFlashType.SMALL_STAR, MuzzleFlashType.SMALL_CROSS);
    }
}
