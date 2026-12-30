package com.killclaude.combat.core;

import com.killclaude.net.KcNetwork;
import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.CombatApi;
import com.killclaude.combat.CombatZones;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.Luck;
import com.killclaude.combat.Stat;
import com.killclaude.combat.StatSheet;
import com.killclaude.combat.loot.WeaponVersions;
import com.killclaude.items.ProcFeed;
import com.killclaude.net.HitFeedbackPayload;
import com.killclaude.stats.Stats;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * The {@link CombatApi} implementation. Server thread only. {@link #damage} is re-entrant: it keeps
 * no state between stages except the event itself, so a trigger handler may submit further hits
 * (with {@link DamageEvent#after}); nothing reacts to a hit past {@link DamageEvent#MAX_PROC_DEPTH}.
 */
public final class CombatCore implements CombatApi {
    private static final TriggerHandler[] NO_HANDLERS = new TriggerHandler[0];
    private static final double MAX_DAMAGE_REDUCTION = 0.9;

    final StatSheets sheets = new StatSheets();
    final HitStop hitStop = new HitStop();

    /** Copy-on-write per trigger type: registration is rare, firing iterates a plain array. */
    private final TriggerHandler[][] handlers = new TriggerHandler[TriggerType.values().length][];

    private @Nullable RegistryAccess damageTypeOwner;
    private @Nullable Holder<DamageType> damageType;

    public CombatCore() {
        Arrays.fill(handlers, NO_HANDLERS);
    }

    @Override
    public StatSheet stats(LivingEntity entity) {
        return sheets.get(entity);
    }

    @Override
    public DamageResult damage(DamageEvent event) {
        LivingEntity target = event.target;
        if (event.cancelled || target == null || target.level().isClientSide || !target.isAlive()
                || !CombatZones.isCombatZone(target)) {
            return DamageResult.NONE;
        }
        LivingEntity attacker = event.attacker;

        // 1. What the attacker makes of it.
        StatSheet attackerStats = attacker != null ? sheets.get(attacker) : null;
        if (!event.exact) {
            event.amount *= WeaponVersions.power(event);
            if (attackerStats != null) event.amount *= attackerStats.get(Stat.DAMAGE);
        }
        if (attacker != null) change(TriggerType.MODIFY_HIT, attacker, event, target);
        if (!event.canCrit) {
            event.crit = false;
        } else if (!event.crit && attackerStats != null) {
            double plain = attackerStats.get(Stat.CRIT_CHANCE), chance = Luck.chance(plain, attackerStats.get(Stat.LUCK));
            if (chance > 0.0) {
                double roll = attacker.getRandom().nextDouble();
                event.crit = roll < chance;
                if (event.crit && attacker instanceof ServerPlayer player) {
                    ProcFeed.about(player, target);
                    ProcFeed.crit(player, roll, plain);
                }
            }
        }
        if (event.crit) event.amount *= attackerStats != null ? attackerStats.get(Stat.CRIT_MULTIPLIER) : Stat.CRIT_MULTIPLIER.base;

        // 2. What makes the target weaker. From here the size of the hit is known: shares and thresholds go by it.
        change(TriggerType.ON_WEAKNESS, target, event, attacker);
        if (event.cancelled || !target.isAlive()) return DamageResult.NONE;
        event.struck = event.amount;

        // 3. What the target takes off it.
        event.amount *= 1.0 - Mth.clamp(sheets.get(target).get(Stat.DAMAGE_REDUCTION), 0.0, MAX_DAMAGE_REDUCTION);
        change(TriggerType.ON_DAMAGE_TAKEN, target, event, attacker);
        float dealt = (float) event.amount;
        if (event.cancelled || !(dealt > 0.0F) || !target.isAlive()) return DamageResult.NONE;

        // 4. Apply to vanilla health. No i-frames: every pipeline hit lands.
        target.invulnerableTime = 0;
        Stats.Strike strike = Stats.strike(event, dealt);
        boolean landed = target.hurt(source(target, attacker, event.direct), dealt);
        strike.done(landed);
        if (!landed) return DamageResult.NONE;
        boolean killed = target.isDeadOrDying();

        // 5. Knockback.
        double kbScale = attackerStats != null ? attackerStats.get(Stat.KNOCKBACK) : 1.0;
        Vec3 kb = event.knockback;
        if (kb != null && kbScale != 0.0 && (kb.x != 0.0 || kb.y != 0.0 || kb.z != 0.0)) {
            applyImpulse(target, kb.x * kbScale, kb.y * kbScale, kb.z * kbScale);
        }

        // 6. Hit-stop (parks the velocity above until the freeze ends).
        int stopTicks = Math.max(0, event.hitStopTicks);
        hitStop.start(target, stopTicks);

        // 7. What it sets off, now that it has landed.
        if (attacker != null) {
            fire(TriggerType.ON_HIT, attacker, event, target);
            if (event.crit) fire(TriggerType.ON_CRIT, attacker, event, target);
            if (killed) fire(TriggerType.ON_KILL, attacker, event, target);
        }

        // 8. Feedback.
        sendFeedback(event, attacker, target, dealt, killed, stopTicks);
        return new DamageResult(true, dealt, event.crit, killed);
    }

    @Override
    public void syncMaxHealth(ServerPlayer player) {
        ZoneRules.syncMaxHealth(this, player);
    }

    @Override
    public void heal(LivingEntity target, double amount, String source) {
        if (target == null || target.level().isClientSide || !(amount > 0.0) || !target.isAlive()) return;
        // LivingEntity.heal -> setHealth clamps to max health.
        String before = Stats.healing(source);
        try {
            target.heal((float) amount);
        } finally {
            Stats.healing(before);
        }
    }

    @Override
    public synchronized void registerTrigger(TriggerType type, TriggerHandler handler) {
        TriggerHandler[] old = handlers[type.ordinal()];
        TriggerHandler[] next = Arrays.copyOf(old, old.length + 1);
        next[old.length] = handler;
        handlers[type.ordinal()] = next;
    }

    @Override
    public void fireTrigger(TriggerContext ctx) {
        if (ctx.procDepth() > DamageEvent.MAX_PROC_DEPTH) return;
        dispatch(handlers[ctx.type().ordinal()], ctx);
    }

    /** What reacts to a hit. Too deep in a chain, nothing does. */
    private void fire(TriggerType type, LivingEntity owner, DamageEvent event, @Nullable LivingEntity other) {
        if (event.procDepth > DamageEvent.MAX_PROC_DEPTH) return;
        change(type, owner, event, other);
    }

    /** What changes a hit, however deep in a chain it is: a shield stops the last hit of a chain as it stops the first. */
    private void change(TriggerType type, LivingEntity owner, DamageEvent event, @Nullable LivingEntity other) {
        TriggerHandler[] list = handlers[type.ordinal()];
        if (list.length == 0) return;
        dispatch(list, new TriggerContext(type, owner, event, other, event.procCoefficient, event.procDepth));
    }

    private static void dispatch(TriggerHandler[] list, TriggerContext ctx) {
        for (int i = 0; i < list.length; i++) {
            try {
                list[i].handle(ctx);
            } catch (Throwable t) {
                KillClaude.LOGGER.error("Combat trigger handler failed ({})", ctx.type(), t);
            }
        }
    }

    @Override
    public void hitStop(Entity entity, int ticks) {
        hitStop.start(entity, ticks);
    }

    @Override
    public boolean isHitStopped(Entity entity) {
        return hitStop.isFrozen(entity);
    }

    void clear() {
        sheets.clear();
        hitStop.clear();
        damageTypeOwner = null;
        damageType = null;
    }

    private DamageSource source(LivingEntity target, @Nullable LivingEntity attacker, @Nullable Entity direct) {
        RegistryAccess access = target.level().registryAccess();
        if (damageType == null || damageTypeOwner != access) {
            damageType = access.registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(KcIds.COMBAT_DAMAGE);
            damageTypeOwner = access;
        }
        return new DamageSource(damageType, direct != null ? direct : attacker, attacker);
    }

    private static void applyImpulse(LivingEntity target, double x, double y, double z) {
        Vec3 before = target.getDeltaMovement();
        target.setDeltaMovement(before.x + x, before.y + y, before.z + z);
        target.hasImpulse = true;
        if (target instanceof ServerPlayer player) {
            // A player's movement is client-driven: push the velocity now and put the server copy back,
            // otherwise it lingers (it only decays) and stacks into the next hit. Same as Player.attack.
            if (player.connection != null) player.connection.send(new ClientboundSetEntityMotionPacket(player));
            player.setDeltaMovement(before);
        } else {
            target.hurtMarked = true;
        }
    }

    private static void sendFeedback(DamageEvent event, @Nullable LivingEntity attacker, LivingEntity target, float dealt,
                                     boolean killed, int stopTicks) {
        if (!(target.level() instanceof ServerLevel level)) return;
        RandomSource random = target.getRandom();
        double spread = target.getBbWidth() * 0.5 + 0.2;
        int tags = 0;
        for (com.killclaude.combat.HitTag tag : event.tags) tags |= 1 << tag.ordinal();
        HitFeedbackPayload payload = new HitFeedbackPayload(
                attacker != null ? attacker.getId() : -1, target.getId(),
                target.getX() + (random.nextDouble() - 0.5) * spread,
                target.getY() + target.getBbHeight() * (0.7 + random.nextDouble() * 0.25),
                target.getZ() + (random.nextDouble() - 0.5) * spread,
                dealt, event.crit, killed, target instanceof ServerPlayer, stopTicks, tags);

        boolean attackerSent = false;
        List<ServerPlayer> watchers = level.getChunkSource().chunkMap.getPlayersWatching(target);
        for (int i = 0, n = watchers.size(); i < n; i++) {
            ServerPlayer watcher = watchers.get(i);
            KcNetwork.sendToPlayer(watcher, payload);
            if (watcher == attacker) attackerSent = true;
        }
        if (target instanceof ServerPlayer self) {
            KcNetwork.sendToPlayer(self, payload);
            if (self == attacker) attackerSent = true;
        }
        if (!attackerSent && attacker instanceof ServerPlayer shooter) KcNetwork.sendToPlayer(shooter, payload);
    }
}
