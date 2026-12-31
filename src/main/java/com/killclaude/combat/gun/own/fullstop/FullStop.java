package com.killclaude.combat.gun.own.fullstop;

import static com.killclaude.combat.gun.own.ShotMath.*;
import static com.killclaude.combat.gun.own.fullstop.FullStopTuning.*;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.gun.GunMods;
import com.killclaude.combat.gun.own.OwnGun;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.BuildTag;
import com.killclaude.items.Tier;
import com.killclaude.physics.Push;
import com.killclaude.physics.SableBridge;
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
import io.redspace.irons_artifice.gun.HitEntityAccumulator;
import io.redspace.irons_artifice.gun.ShotProfile;
import io.redspace.irons_artifice.item.TopLoadConfig;
import io.redspace.irons_artifice.item.GunItem;
import io.redspace.irons_artifice.modifier.OnHitEffect;
import io.redspace.irons_artifice.modifier.OnShotEffect;
import io.redspace.irons_artifice.modifier.PostHitEffect;
import io.redspace.irons_artifice.registry.IronsArtificeSounds;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import org.jetbrains.annotations.Nullable;

/** Full Stop. Four hits in a row: the fourth is triple with a shockwave, and a kill with it reloads the gun. A miss starts the count again. */
public final class FullStop extends OwnGun {
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOOT = sound("full_stop", "shoot");
    private static final ComponentType<Boolean> LAST_SHOT = new ComponentType<>(KcIds.id("last_shot"), () -> false);
    /** Which of its shooter's rounds this is. */
    private static final ComponentType<Value> COUNTED = new ComponentType<>(KcIds.id("counted_shot"), () -> Value.of(0));

    public static final FullStop GUN = new FullStop();

    private FullStop() {
        super("full_stop", Tier.RARE, 0xF2F6FF, BuildTag.HEAVY, BuildTag.CRIT);
    }

    @Override
    public String fact() {
        return "heavy gun, slow and hard";
    }

    @Override
    public double power() {
        return 2.0;
    }

    @Override
    protected GunProfile profile() {
        return GunProfile.builder(MAGAZINE, SLOTS, RELOAD_TICKS, FireMode.SEMI, ArmPoseKind.RIFLE,
                        sounds(ShotComponentTemplate.builder(DAMAGE, SPREAD, BLOWBACK, FIRE_DELAY, RecoilProfile.of(30, .45f, -1.9f, 222)), SHOOT, 1, IronsArtificeSounds.BULLET_ECHO_GENERIC, 1.5f)
                                .muzzleFlash(MuzzleFlashType.LARGE)
                                .build())
                .reloadCues(ReloadCueStack.of(
                        cue(0.0, IronsArtificeSounds.ARQUEBUS_OPEN_BREECH, 1.25f, 1),
                        cue(0.6, IronsArtificeSounds.ARQUEBUS_LOAD, 1.25f, 1),
                        cue(1.3, IronsArtificeSounds.ARQUEBUS_LOAD, 1.25f, 1),
                        cue(2.5, IronsArtificeSounds.ARQUEBUS_CLOSE_BREECH, 1.25f, 1)))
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
        c.getOrCreate(ShotComponents.ON_SHOT).add(new CountDown());
        c.getOrCreate(ShotComponents.ON_HIT).add(new Shockwave());
        c.getOrCreate(ShotComponents.POST_HIT_EFFECTS).add(new Landed());
        c.getOrCreate(ShotComponents.POST_HIT_EFFECTS).add(new ReloadOnLastKill());
    }

    @Override
    protected void init(IEventBus gameBus) {
        gameBus.addListener(FullStop::onBulletGone);
        gameBus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> ROWS.remove(event.getEntity().getUUID()));
        gameBus.addListener((ServerStoppedEvent event) -> ROWS.clear());
    }

    /** Shots in a row that have not missed, the one in the air counted, and whether that one is still on its way. */
    private static final class Row {
        int shots, serial;
        boolean open;
    }

    private static final Map<UUID, Row> ROWS = new HashMap<>();

    /** How many rounds of Full Stop this shooter has sent in a row without a miss. The next is the big one at {@link OwnTuning#PUNCTUATION_ROW} - 1. */
    public static int row(LivingEntity shooter) {
        Row row = ROWS.get(shooter.getUUID());
        return row == null ? 0 : row.shots;
    }

    private static void missed(LivingEntity shooter, Row row, boolean big) {
        boolean lost = big || row.shots > 0;
        row.shots = 0;
        row.open = false;
        if (lost && shooter instanceof ServerPlayer player) player.playNotifySound(SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.7f, 0.55f);
    }

    /** The clicks count the row, not the magazine: it goes on through a reload, and a miss starts it again. */
    private record CountDown() implements OnShotEffect {
        @Override
        public void onShot(ServerLevel level, LivingEntity shooter, ShotProfile profile) {
            Row row = ROWS.computeIfAbsent(shooter.getUUID(), id -> new Row());
            // A bullet flies 12 blocks a tick, so one that has met nobody by the next shot has gone into the sky.
            if (row.open) missed(shooter, row, false);
            row.open = true;
            profile.components().set(COUNTED, Value.of(++row.serial));
            if (row.shots < PUNCTUATION_ROW - 1) {
                KitFx.sound(shooter, SoundEvents.NOTE_BLOCK_BIT.value(), 0.5f, 0.7f + 0.25f * row.shots);
                row.shots++;
                return;
            }
            row.shots = 0;
            profile.components().set(LAST_SHOT, true);
            scaleDamage(profile, PUNCTUATION_LAST);
            KitFx.sound(shooter, SoundEvents.WARDEN_SONIC_BOOM, 0.45f, 1.6f);
        }
    }

    /** Whether this bullet is the last one this shooter sent, and nothing is known of it yet. */
    private static @Nullable Row waitingFor(LivingEntity shooter, ShotProfile profile) {
        Row row = ROWS.get(shooter.getUUID());
        return row != null && row.open && profile.components().has(COUNTED) && (int) profile.value(COUNTED) == row.serial ? row : null;
    }

    private record Landed() implements PostHitEffect {
        @Override
        public void postHit(ServerLevel level, Bullet bullet, HitResult hitResult, Entity entity) {
            if (!(bullet.getOwner() instanceof LivingEntity shooter) || !(entity instanceof LivingEntity target)) return;
            if (!KitTargeting.isValidTarget(shooter, target) && target.isAlive()) return;
            Row row = waitingFor(shooter, bullet.getProfile());
            if (row == null) return;
            row.open = false;
            // As many sparks as the row is long, so that the count can be seen where one aims.
            if (row.shots > 0) KitFx.particles(level, KitFx.TEAL_BIG, hitResult.getLocation().add(0, 0.4, 0), row.shots, 0.18, 0);
        }
    }

    /** A round of Full Stop that is gone and met nobody was a miss, whatever it hit instead. */
    private static void onBulletGone(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Bullet bullet) || bullet.getProfile() == null) return;
        if (!(bullet.getOwner() instanceof LivingEntity shooter)) return;
        Row row = waitingFor(shooter, bullet.getProfile());
        if (row != null) missed(shooter, row, bullet.getProfile().peek(LAST_SHOT));
    }

    private record Shockwave() implements OnHitEffect {
        @Override
        public void onHit(ServerLevel level, Bullet bullet, HitResult hitResult, HitEntityAccumulator accumulator) {
            // Only on an enemy: the big round at a wall is a miss like any other.
            if (!bullet.getProfile().peek(LAST_SHOT) || !(hitResult instanceof EntityHitResult) || !(bullet.getOwner() instanceof LivingEntity shooter)) return;
            Vec3 at = SableBridge.toWorld(level, hitResult.getLocation());
            Push.blast(level, at, PUNCTUATION_RADIUS, LooseHits.FULL_STOP, shooter instanceof ServerPlayer player ? player : null);
            for (int i = 0; i < 32; i++) {
                double a = i * Math.PI / 16;
                level.sendParticles(KitFx.TEAL_BIG, at.x + Math.cos(a) * 1.2, at.y, at.z + Math.sin(a) * 1.2, 0, Math.cos(a), 0, Math.sin(a), 0.5);
            }
            KitFx.particles(level, ParticleTypes.EXPLOSION, at, 1, 0, 0);
            KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.8f, 1.5f);
            for (LivingEntity near : enemiesNear(shooter, at, PUNCTUATION_RADIUS)) {
                if (!accumulator.contains(near)) secondary(shooter, near, "punctuation_wave", DamageEvent.Kind.AREA, PUNCTUATION_WAVE);
            }
        }
    }

    private record ReloadOnLastKill() implements PostHitEffect {
        @Override
        public void postHit(ServerLevel level, Bullet bullet, HitResult hitResult, Entity entity) {
            if (!bullet.getProfile().peek(LAST_SHOT) || !(entity instanceof LivingEntity target) || !target.isDeadOrDying()) return;
            if (!(bullet.getOwner() instanceof LivingEntity shooter)) return;
            ItemStack held = stillHeld(shooter, bullet);
            if (held == null) return;
            GunItem.setMagazine(held, GunItem.getMagazine(held).with(((GunItem) held.getItem()).magazineCapacity()));
            KitFx.sound(shooter, SoundEvents.PLAYER_LEVELUP, 0.5f, 1.9f);
        }
    }
}
