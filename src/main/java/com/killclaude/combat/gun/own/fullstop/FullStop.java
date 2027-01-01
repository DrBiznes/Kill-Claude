package com.killclaude.combat.gun.own.fullstop;

import static com.killclaude.combat.gun.own.ShotMath.*;
import static com.killclaude.combat.gun.own.fullstop.FullStopTuning.*;

import com.killclaude.KcIds;
import com.killclaude.combat.gun.ArtificeBridge;
import com.killclaude.combat.gun.GunBuilds;
import com.killclaude.combat.gun.GunMods;
import com.killclaude.combat.gun.own.Charge;
import com.killclaude.combat.gun.own.GunFx;
import com.killclaude.combat.gun.own.GunLadder;
import com.killclaude.combat.gun.own.GunSprite;
import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.combat.gun.shot.ShotKind;
import com.killclaude.combat.gun.shot.ShotModule;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.sound.KcSounds;
import io.redspace.irons_artifice.data.ComponentType;
import io.redspace.irons_artifice.data.FireMode;
import io.redspace.irons_artifice.data.MuzzleFlashType;
import io.redspace.irons_artifice.data.PlayableSound;
import io.redspace.irons_artifice.data.RecoilProfile;
import io.redspace.irons_artifice.data.ReloadCueStack;
import io.redspace.irons_artifice.data.ShotComponentMap;
import io.redspace.irons_artifice.data.ShotComponentTemplate;
import io.redspace.irons_artifice.data.ShotComponents;
import io.redspace.irons_artifice.data.Value;
import io.redspace.irons_artifice.entity.Bullet;
import io.redspace.irons_artifice.gun.ArmPoseKind;
import io.redspace.irons_artifice.gun.GunProfile;
import io.redspace.irons_artifice.gun.ShotProfile;
import io.redspace.irons_artifice.item.GunItem;
import io.redspace.irons_artifice.item.GunplayManager;
import io.redspace.irons_artifice.item.ReloadState;
import io.redspace.irons_artifice.item.TopLoadConfig;
import io.redspace.irons_artifice.modifier.OnShotEffect;
import io.redspace.irons_artifice.modifier.PostHitEffect;
import io.redspace.irons_artifice.registry.IronsArtificeSounds;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

/**
 * Full Stop, a typewriter. Three hits in a row type E, N, D on its sheet and on whom they hit; the fourth is the period ({@link PeriodShot}), triple and with a shockwave,
 * and a kill with it fills the gun. A miss starts the row again.
 */
public final class FullStop extends OwnGun {
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOOT = sound("full_stop", "shoot");
    static final DeferredHolder<SoundEvent, SoundEvent> CLACK = sound("full_stop", "clack"), SLAM = sound("full_stop", "slam"), BELL = sound("full_stop", "bell");
    public static final ShotKind<PeriodShot> PERIOD = ShotModule.kind("full_stop_period", PeriodShot::new);
    /** Which of its shooter's rounds this is. */
    private static final ComponentType<Value> COUNTED = new ComponentType<>(KcIds.id("counted_shot"), () -> Value.of(0));

    public static final FullStop GUN = new FullStop();

    private FullStop() {
        super("full_stop", Tier.RARE, 0xF2F6FF, BuildTag.HEAVY, BuildTag.CRIT);
    }

    @Override
    public String fact() {
        return "heavy typewriter rifle, slow and hard; after some hits in a row a giant period falls on the target and hurts everybody beside it";
    }

    @Override
    public double power() {
        return 2.0;
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(MAGAZINE, SLOTS, RELOAD_TICKS, FireMode.SEMI, ArmPoseKind.RIFLE,
                        sounds(ShotComponentTemplate.builder(DAMAGE, SPREAD, BLOWBACK, FIRE_DELAY, RecoilProfile.of(30, .45f, -1.9f, 222)), SHOOT, 1, IronsArtificeSounds.BULLET_ECHO_GENERIC, 1.5f)
                                .muzzleFlash(MuzzleFlashType.SMALL_STAR)
                                .build())
                .reloadCues(ReloadCueStack.of(
                        cue(0.0, IronsArtificeSounds.ARQUEBUS_OPEN_BREECH, 1.25f, 1),
                        cue(0.6, IronsArtificeSounds.ARQUEBUS_LOAD, 1.25f, 1),
                        cue(1.3, IronsArtificeSounds.ARQUEBUS_LOAD, 1.25f, 1),
                        cue(2.2, IronsArtificeSounds.ARQUEBUS_CLOSE_BREECH, 1.25f, 1), cue(2.3, BELL, 0.8f, 1)))
                .equipSound(PlayableSound.of(IronsArtificeSounds.ARQUEBUS_EQUIP, 0.75f, 0.9f, 1.1f))
                .topLoadConfig(new TopLoadConfig(0.75, 1.75, 0.33))
                .build();
    }

    @Override
    protected String modifier() {
        return "punctuation";
    }

    @Override
    protected Object[] numbers() {
        return new Object[] {PUNCTUATION_ROW, percent(PUNCTUATION_LAST)};
    }

    @Override
    protected List<ResourceLocation> extras() {
        return List.of(GunMods.STEEL_CORE);
    }

    @Override
    protected void shape(ShotComponentMap c) {
        multiply(c, ShotComponents.DAMAGE, PUNCTUATION_DAMAGE);
        multiply(c, ShotComponents.FIRE_RATE, PUNCTUATION_FIRE_RATE);
        c.getOrCreate(ShotComponents.ON_SHOT).add(new Type());
        c.getOrCreate(ShotComponents.POST_HIT_EFFECTS).add(new Landed());
    }

    /** Its own keys in place of the impact every gun may have. */
    @Override
    protected void dress(ShotProfile shot) {
        GunLadder.tracer(shot, colour());
        GunLadder.flash(shot, colour());
        GunFx.throwing(shot.components().getOrCreate(ShotComponents.MUZZLE_FLASH), GunSprite.of(this, "ink", 8, 0.12f), 3, 0.12f);
    }

    @Override
    public int charge() {
        return PUNCTUATION_ROW;
    }

    @Override
    protected void init(IEventBus gameBus) {
        gameBus.addListener(FullStop::onBulletGone);
        gameBus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> LAST.remove(event.getEntity().getUUID()));
        gameBus.addListener((ServerStoppedEvent event) -> LAST.clear());
    }

    /** The last bullet this shooter sent, and whether nothing is known of it yet. How far the row is stands on the gun ({@link Charge}): it is typed on its sheet. */
    private static final class Last {
        int serial;
        boolean open;
    }

    private static final Map<UUID, Last> LAST = new HashMap<>();
    private static final String[] KEYS = {"key_e", "key_n", "key_d"};

    /** A miss: a new sheet, wherever the gun is by now. */
    static void missed(LivingEntity shooter, boolean big) {
        boolean lost = big;
        if (shooter instanceof ServerPlayer player) {
            for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
                ItemStack stack = player.getInventory().getItem(slot);
                if (!GUN.id().equals(GunBuilds.buildId(stack)) || Charge.get(stack) == 0) continue;
                Charge.set(stack, 0);
                lost = true;
            }
            if (lost) GunFx.sound(player, KcSounds.GUN_LOST, 0.4f, 1);
        }
    }

    /** The row counts hits, not the magazine: it goes on through a reload, and a miss starts it again. */
    private record Type() implements OnShotEffect {
        @Override
        public void onShot(ServerLevel level, LivingEntity shooter, ShotProfile profile) {
            Last last = LAST.computeIfAbsent(shooter.getUUID(), id -> new Last());
            // A bullet flies 12 blocks a tick, so one that has met nobody by the next shot has gone into the sky.
            if (last.open) missed(shooter, false);
            if (Charge.add(shooter, GUN)) {
                // The period sees to itself from here on.
                last.open = false;
                profile.components().set(ArtificeBridge.OWN_SHOT, PERIOD);
                scaleDamage(profile, PUNCTUATION_LAST);
                KitFx.sound(shooter, CLACK.get(), 1, 0.6f);
                KitFx.sound(shooter, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 0.8f, 0.6f);
                return;
            }
            last.open = true;
            profile.components().set(COUNTED, Value.of(++last.serial));
            KitFx.sound(shooter, CLACK.get(), 0.9f, 0.9f + 0.12f * Charge.get(shooter.getMainHandItem()));
        }
    }

    /** Whether this bullet is the last one this shooter sent, and nothing is known of it yet. */
    private static @Nullable Last waitingFor(LivingEntity shooter, ShotProfile profile) {
        Last last = LAST.get(shooter.getUUID());
        return last != null && last.open && profile.components().has(COUNTED) && (int) profile.value(COUNTED) == last.serial ? last : null;
    }

    private record Landed() implements PostHitEffect {
        @Override
        public void postHit(ServerLevel level, Bullet bullet, HitResult hitResult, Entity entity) {
            if (!(bullet.getOwner() instanceof LivingEntity shooter) || !(entity instanceof LivingEntity target)) return;
            if (!KitTargeting.isValidTarget(shooter, target) && target.isAlive()) return;
            Last last = waitingFor(shooter, bullet.getProfile());
            if (last == null) return;
            last.open = false;
            // The key that was struck stands on whom it struck, so that the count can be seen where one aims.
            int typed = Charge.get(shooter.getMainHandItem());
            if (typed < 1 || typed > KEYS.length) return;
            Vec3 at = hitResult.getLocation().subtract(bullet.getDeltaMovement().normalize().scale(0.35));
            GunFx.show(level, GunSprite.of(GUN, KEYS[typed - 1], 13, 0.42f).growing(1.4f), at.add(0, 0.35, 0));
            GunFx.show(level, GunSprite.of(GUN, "ink", 9, 0.22f), at, 5, 0.12, 0.16);
            GunFx.sound(level, at, CLACK, 0.6f, 1.3f + 0.1f * typed);
        }
    }

    /** A bullet that is gone and met nobody was a miss, whatever it hit instead. */
    private static void onBulletGone(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Bullet bullet) || bullet.getProfile() == null) return;
        if (!(bullet.getOwner() instanceof LivingEntity shooter)) return;
        Last last = waitingFor(shooter, bullet.getProfile());
        if (last == null) return;
        last.open = false;
        missed(shooter, false);
    }

    /** Killed with the period: the gun is full, even if one has begun to reload it. */
    static void refill(ServerPlayer shooter) {
        ItemStack held = shooter.getMainHandItem();
        if (!GUN.id().equals(GunBuilds.buildId(held)) || !(held.getItem() instanceof GunItem gun)) return;
        if (GunItem.isReloading(held)) {
            ReloadState.remove(held);
            GunplayManager.cancelGunAnimation(shooter, held);
        }
        GunItem.setMagazine(held, GunItem.getMagazine(held).with(gun.magazineCapacity()));
        shooter.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5f, 1.9f);
    }
}
