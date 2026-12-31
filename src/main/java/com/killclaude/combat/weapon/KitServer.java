package com.killclaude.combat.weapon;

import com.killclaude.combat.LooseHits;
import com.killclaude.net.KcNetwork;
import com.killclaude.KcIds;
import com.killclaude.combat.ActionSlot;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.Stat;
import com.killclaude.combat.weapon.KitRegistry.Weapon;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.motion.Motions;
import com.killclaude.net.ActionInputPayload;
import com.killclaude.net.AirJumpPayload;
import com.killclaude.net.CooldownPayload;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Server-side kit logic: turns validated inputs into swings, shots and jumps. Server thread only.
 * State is transient and per player; it is dropped on logout, dimension change and respawn.
 */
final class KitServer {
    private KitServer() {}

    private static final class State {
        Weapon weapon = Weapon.NONE;
        boolean primaryHeld;
        boolean secondaryHeld;
        /** Rising slash fires once per press. */
        boolean secondaryConsumed;
        /** Fractional tick at which the primary may fire next; fractions carry so attack speed scales smoothly. */
        double primaryReadyAt;
        /** Blade combo hit last performed, 0..2 (0 after a cleave or a reset). */
        int comboStep;
        int comboExpiresAt;
        int risingReadyAt;
        int risingTotal;
        int airJumpsUsed;
        boolean wasOnGround;
    }

    private static final Map<UUID, State> STATES = new HashMap<>();

    /** The Blade's rising slash is ready at once ({@link KitModule#readyRising}). */
    static void readyRising(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        if (s != null) s.risingReadyAt = 0;
        player.getCooldowns().removeCooldown(KitRegistry.BLADE.get());
        sendCooldown(player, ActionSlot.SECONDARY, 0, 0);
    }

    static void forget(ServerPlayer player) {
        STATES.remove(player.getUUID());
    }

    static void clear() {
        STATES.clear();
    }

    private static State state(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> {
            State s = new State();
            s.wasOnGround = player.onGround();
            return s;
        });
    }

    private static boolean canAct(ServerPlayer player) {
        return player.isAlive() && !player.isRemoved() && !player.isSpectator() && CombatZones.isCombatZone(player)
                && !com.killclaude.ending.drive.GuardianRideEntity.isDriving(player);
    }

    private static int now(ServerPlayer player) {
        return player.server.getTickCount();
    }

    private static double stat(ServerPlayer player, Stat stat) {
        return Combat.api().stats(player).get(stat);
    }

    // ------------------------------------------------------------------ input

    static void onActionInput(ActionInputPayload payload, ServerPlayer player) {
        ActionSlot slot = payload.slot();
        if (!canAct(player)) {
            forget(player);
            return;
        }
        State s = state(player);
        syncWeapon(player, s);

        if (!payload.pressed()) {
            if (slot == ActionSlot.PRIMARY) {
                s.primaryHeld = false;
            } else {
                s.secondaryHeld = false;
                s.secondaryConsumed = false;
            }
            return;
        }
        if (s.weapon == Weapon.NONE) return;

        if (slot == ActionSlot.PRIMARY) {
            s.primaryHeld = true;
        } else {
            s.secondaryHeld = true;
            s.secondaryConsumed = false;
        }
        // Act on the press itself rather than waiting for the next tick.
        runWeapon(player, s);
    }

    /** Called every server tick for every player. */
    static void tick(ServerPlayer player) {
        if (!canAct(player)) {
            forget(player);
            return;
        }
        State s = state(player);

        boolean onGround = player.onGround();
        if (onGround) {
            s.airJumpsUsed = 0;
            if (!s.wasOnGround) fireTrigger(player, CombatApi.TriggerType.ON_LAND);
        } else if (player.isInWater()) {
            // As on the client: water gives the double jump back.
            s.airJumpsUsed = 0;
        }
        s.wasOnGround = onGround;

        syncWeapon(player, s);
        if (s.weapon != Weapon.NONE) runWeapon(player, s);
    }

    static void refillAirJumps(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        if (s != null) s.airJumpsUsed = 0;
    }

    /** The landing can fall between two ticks (land and jump again); the fall event catches those. */
    static void onLanded(ServerPlayer player) {
        State s = STATES.get(player.getUUID());
        if (s != null) s.airJumpsUsed = 0;
    }

    /** Stops held fire when the held weapon changes, and re-syncs the client's cooldown display. */
    private static void syncWeapon(ServerPlayer player, State s) {
        Weapon held = KitRegistry.heldWeapon(player);
        if (held == s.weapon) return;
        s.weapon = held;
        s.primaryHeld = false;
        s.secondaryHeld = false;
        s.secondaryConsumed = false;
        s.comboStep = 0;

        int now = now(player);
        sendCooldown(player, ActionSlot.PRIMARY, 0, 0);
        switch (held) {
            case BLADE -> sendCooldown(player, ActionSlot.SECONDARY, s.risingTotal, s.risingReadyAt - now);
            case NONE -> sendCooldown(player, ActionSlot.SECONDARY, 0, 0);
        }
    }

    private static void sendCooldown(ServerPlayer player, ActionSlot slot, int total, int remaining) {
        if (remaining <= 0) {
            total = 0;
            remaining = 0;
        }
        KcNetwork.sendToPlayer(player, new CooldownPayload(slot, total, remaining));
    }

    private static void runWeapon(ServerPlayer player, State s) {
        int now = now(player);
        switch (s.weapon) {
            case BLADE -> {
                if (s.secondaryHeld && !s.secondaryConsumed && now >= s.risingReadyAt) {
                    s.secondaryConsumed = true;
                    risingSlash(player, s, now);
                }
                if (s.primaryHeld && now >= s.primaryReadyAt) bladeSwing(player, s, now);
            }
            case NONE -> { }
        }
    }

    /** Starts the primary cooldown, carrying the fractional part while the fire is continuous. */
    private static int startPrimaryCooldown(ServerPlayer player, State s, int now, double baseTicks) {
        double interval = KitTuning.scaled(baseTicks, stat(player, Stat.ATTACK_SPEED));
        double from = s.primaryReadyAt > now - 1 ? s.primaryReadyAt : now;
        s.primaryReadyAt = from + interval;
        int ticks = Math.max(1, Mth.ceil(s.primaryReadyAt - now));
        sendCooldown(player, ActionSlot.PRIMARY, ticks, ticks);
        return ticks;
    }

    // ------------------------------------------------------------------ blade

    private static void bladeSwing(ServerPlayer player, State s, int now) {
        if (now > s.comboExpiresAt) s.comboStep = 0;
        int step = s.comboStep + 1;
        boolean cleave = step == 3;
        s.comboStep = cleave ? 0 : step;

        int cooldown = startPrimaryCooldown(player, s, now, cleave ? KitTuning.BLADE_CLEAVE_RECOVERY : KitTuning.BLADE_SWING_INTERVAL);
        s.comboExpiresAt = now + KitTuning.comboResetTicks(cooldown);

        double range = cleave ? KitTuning.BLADE_CLEAVE_RANGE : KitTuning.BLADE_LIGHT_RANGE;
        double arc = cleave ? KitTuning.BLADE_CLEAVE_ARC : KitTuning.BLADE_LIGHT_ARC;
        double damage = cleave ? KitTuning.BLADE_CLEAVE_DAMAGE : KitTuning.BLADE_LIGHT_DAMAGE;
        double push = cleave ? KitTuning.BLADE_CLEAVE_KNOCKBACK : KitTuning.BLADE_LIGHT_KNOCKBACK;
        double lift = cleave ? KitTuning.BLADE_CLEAVE_KNOCKBACK_Y : KitTuning.BLADE_LIGHT_KNOCKBACK_Y;

        player.swing(InteractionHand.MAIN_HAND, true);
        Motions.play(player, cleave ? Motions.BLADE_3 : step == 1 ? Motions.BLADE_1 : Motions.BLADE_2, 0);
        swingFx(player, step, range);
        fireTrigger(player, CombatApi.TriggerType.ON_SWING);

        ServerLevel level = player.serverLevel();
        List<LivingEntity> hits = KitTargeting.cone(player, range, arc);
        LooseHits.swing(player, range, arc, cleave ? LooseHits.BLADE_SPIN : LooseHits.BLADE);
        for (LivingEntity target : hits) {
            Vec3 away = KitTargeting.away(player, target);
            DamageEvent event = DamageEvent.of(player, target, KcIds.ATK_BLADE_COMBO,
                            cleave ? DamageEvent.Kind.AREA : DamageEvent.Kind.MELEE, damage)
                    .knockback(new Vec3(away.x * push, lift, away.z * push));
            if (cleave) event.hitStop(KitTuning.BLADE_CLEAVE_HIT_STOP);
            Combat.api().damage(event);
            KitFx.particles(level, ParticleTypes.ENCHANTED_HIT, target.getBoundingBox().getCenter(), cleave ? 8 : 4, 0.15, 0.3);
        }
        if (!hits.isEmpty()) {
            // The landing sound climbs with the combo; the spin lands heavy.
            KitFx.sound(player, cleave ? SoundEvents.PLAYER_ATTACK_KNOCKBACK : SoundEvents.PLAYER_ATTACK_STRONG,
                    cleave ? 0.9f : 0.7f, cleave ? 0.8f : (step == 1 ? 1.0f : 1.2f));
        }
    }


    /**
     * Each hit reads on its own, Zelda-style, with no HUD (docs/m1b/arsenal.md §6): hit 1 slashes one way
     * and down, hit 2 the other way and up, hit 3 is a full spin. The arc is drawn over a few ticks so it
     * moves, and the pitch climbs with the combo.
     */
    private static void swingFx(ServerPlayer player, int step, double range) {
        ServerLevel level = player.serverLevel();
        Vec3 forward = KitTargeting.horizontalLook(player);
        // Looking up or down tilts where the arc is drawn, so it sits where the player is aiming.
        double height = player.getBbHeight() * 0.55 - Mth.clamp(player.getXRot() / 90.0, -1.0, 1.0) * 0.8;
        double reach = range * 0.85;

        if (step == 3) {
            // The spin: a full teal circle drawn round the player over four ticks, sweeps on every side.
            int points = 32, ticks = 4;
            for (int t = 0; t < ticks; t++) {
                int from = t * points / ticks, to = (t + 1) * points / ticks;
                Runnable draw = () -> {
                    if (!player.isAlive()) return;
                    Vec3 centre = player.position().add(0, height, 0);
                    for (int i = from; i < to; i++) {
                        Vec3 dir = forward.yRot((float) Math.toRadians(i * 360.0 / points - 90));
                        KitFx.particles(level, KitFx.TEAL, centre.add(dir.scale(reach)), 1, 0.02, 0);
                        if (i % 8 == 0) KitFx.particles(level, ParticleTypes.SWEEP_ATTACK, centre.add(dir.scale(range * 0.55)), 1, 0, 0);
                    }
                };
                if (t == 0) draw.run();
                else com.killclaude.combat.arsenal.DelayedHits.later(t, draw);
            }
            KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0f, 0.85f);
            KitFx.sound(player, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.5f, 1.8f);
            return;
        }
        // Hit 1 sweeps from the right, high to low; hit 2 from the left, low to high.
        double fromDeg = step == 1 ? -60 : 60, toDeg = -fromDeg;
        double fromY = step == 1 ? 0.45 : -0.35, toY = -fromY;
        int points = 12, ticks = 3;
        for (int t = 0; t < ticks; t++) {
            int a = t * points / ticks, b = (t + 1) * points / ticks;
            Runnable draw = () -> {
                if (!player.isAlive()) return;
                Vec3 centre = player.position().add(0, height, 0);
                for (int i = a; i < b; i++) {
                    double f = i / (double) (points - 1);
                    Vec3 dir = forward.yRot((float) Math.toRadians(fromDeg + (toDeg - fromDeg) * f));
                    Vec3 p = centre.add(dir.scale(reach)).add(0, fromY + (toY - fromY) * f, 0);
                    KitFx.particles(level, i == points / 2 ? KitFx.TEAL_BIG : KitFx.TEAL, p, 1, 0.01, 0);
                }
                if (a <= points / 2 && points / 2 < b) KitFx.particles(level, ParticleTypes.SWEEP_ATTACK, centre.add(forward.scale(range * 0.5)), 1, 0, 0);
            };
            if (t == 0) draw.run();
            else com.killclaude.combat.arsenal.DelayedHits.later(t, draw);
        }
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, step == 1 ? 1.0f : 1.15f);
    }

    private static void risingSlash(ServerPlayer player, State s, int now) {
        // Under sudo it is back the next tick.
        int cooldown = com.killclaude.utility.sudo.Sudo.active(player) ? 1
                : Mth.ceil(KitTuning.scaled(KitTuning.RISING_COOLDOWN, stat(player, Stat.COOLDOWN_RATE)));
        s.risingTotal = cooldown;
        s.risingReadyAt = now + cooldown;
        // The client refills its own air jump when it receives this fresh SECONDARY cooldown.
        sendCooldown(player, ActionSlot.SECONDARY, cooldown, cooldown);
        // Shown as the vanilla cooldown sweep on the item in the hotbar (HUD_AND_UI §1.3).
        player.getCooldowns().addCooldown(KitRegistry.BLADE.get(), cooldown);
        s.primaryReadyAt = Math.max(s.primaryReadyAt, now + KitTuning.RISING_PRIMARY_LOCKOUT);
        s.airJumpsUsed = 0;

        // Server-side velocity is not the player's real velocity; the last movement the client reported is.
        Vec3 known = player.getKnownMovement();
        player.setDeltaMovement(known.x * KitTuning.RISING_HORIZONTAL_KEEP, KitTuning.RISING_PLAYER_LAUNCH,
                known.z * KitTuning.RISING_HORIZONTAL_KEEP);
        player.hasImpulse = true;
        player.hurtMarked = true;
        player.resetFallDistance();

        player.swing(InteractionHand.MAIN_HAND, true);
        Motions.play(player, Motions.BLADE_RISE, 0);
        ServerLevel level = player.serverLevel();
        Vec3 feet = player.position();
        for (int i = 0; i < 4; i++) {
            KitFx.particles(level, ParticleTypes.SWEEP_ATTACK, feet.add(0, 0.4 + i * 0.6, 0), 1, 0.35, 0);
        }
        KitFx.particles(level, KitFx.TEAL, feet.add(0, 0.2, 0), 14, 0.6, 0);
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1.0f, 0.75f);
        KitFx.sound(player, SoundEvents.TRIDENT_RIPTIDE_1.value(), 0.6f, 1.4f);

        List<LivingEntity> targets = KitTargeting.cylinder(player, KitTuning.RISING_RADIUS, KitTuning.RISING_REACH_DOWN, KitTuning.RISING_REACH_UP);
        LooseHits.swing(player, KitTuning.RISING_RADIUS, 180, LooseHits.RISING);
        for (LivingEntity target : targets) {
            Vec3 impulse;
            if (target instanceof KcEnemy enemy && enemy.isLaunchable()) {
                impulse = new Vec3(0, KitTuning.RISING_ENEMY_LAUNCH, 0);
            } else {
                Vec3 away = KitTargeting.away(player, target);
                impulse = new Vec3(away.x * KitTuning.RISING_HEAVY_KNOCKBACK, KitTuning.RISING_HEAVY_KNOCKBACK_Y,
                        away.z * KitTuning.RISING_HEAVY_KNOCKBACK);
            }
            Combat.api().damage(DamageEvent.of(player, target, KcIds.ATK_BLADE_RISING, DamageEvent.Kind.MELEE, KitTuning.RISING_DAMAGE)
                    .knockback(impulse));
            KitFx.particles(level, ParticleTypes.ENCHANTED_HIT, target.getBoundingBox().getCenter(), 6, 0.15, 0.3);
        }
    }

    // ------------------------------------------------------------ double jump

    static void onAirJump(AirJumpPayload payload, ServerPlayer player) {
        if (!canAct(player) || player.getAbilities().flying || player.isPassenger() || player.isFallFlying()) return;
        State s = state(player);
        int allowed = (int) Math.floor(stat(player, Stat.AIR_JUMPS) + 1.0e-6);
        // The client has already moved. An over-limit jump is not undone; it just earns nothing here.
        if (s.airJumpsUsed >= allowed) return;
        s.airJumpsUsed++;
        s.wasOnGround = false;
        player.resetFallDistance();
        fireTrigger(player, CombatApi.TriggerType.ON_JUMP);

        // The jumping player drew and heard its own puff from prediction.
        ServerLevel level = player.serverLevel();
        com.killclaude.items.fx.ItemFx.puff(level, player, player.position());
        level.playSound(player, player.getX(), player.getY(), player.getZ(), SoundEvents.ENDER_DRAGON_FLAP,
                SoundSource.PLAYERS, 0.35f, 1.7f);
    }

    private static void fireTrigger(ServerPlayer player, CombatApi.TriggerType type) {
        Combat.api().fireTrigger(new CombatApi.TriggerContext(type, player, null, null, 1.0, 0));
    }

    /** True while this player's LMB belongs to the kit; vanilla attacks are refused then. */
    static boolean ownsAttackInput(@Nullable ServerPlayer player) {
        return player != null && CombatZones.isCombatZone(player) && KitRegistry.heldWeapon(player) != Weapon.NONE;
    }
}
