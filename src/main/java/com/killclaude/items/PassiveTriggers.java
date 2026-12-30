package com.killclaude.items;

import com.killclaude.enemy.KcEnemyProjectile;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi;
import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.gun.Signatures;
import com.killclaude.combat.spell.SpellItems;
import com.killclaude.combat.spell.SpellItems.WandItem;
import com.killclaude.combat.status.Status;
import com.killclaude.combat.status.Statuses;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.fx.ItemFx;
import com.killclaude.items.ItemServer.Hurt;
import com.killclaude.items.ItemServer.State;
import com.killclaude.physics.Push;
import java.util.Comparator;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemCooldowns;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What carried items do when something happens. What makes a hit bigger is done before it lands ({@link #modifyHit},
 * {@link #onWeakness}); what a hit sets off, once it has ({@link #onHit}). Damage goes through the pipeline one proc step deeper.
 */
final class PassiveTriggers {
    private PassiveTriggers() {}

    static void register() {
        CombatApi api = Combat.api();
        api.registerTrigger(TriggerType.MODIFY_HIT, PassiveTriggers::modifyHit);
        api.registerTrigger(TriggerType.ON_WEAKNESS, PassiveTriggers::onWeakness);
        api.registerTrigger(TriggerType.ON_HIT, PassiveTriggers::onHit);
        api.registerTrigger(TriggerType.ON_HIT, Procs::onHit);
        api.registerTrigger(TriggerType.ON_CRIT, Procs::onCrit);
        api.registerTrigger(TriggerType.ON_KILL, PassiveTriggers::onKill);
        api.registerTrigger(TriggerType.ON_DAMAGE_TAKEN, PassiveTriggers::onDamageTaken);
        api.registerTrigger(TriggerType.ON_ROOM_CLEAR, ctx -> {
            if (ctx.owner() instanceof ServerPlayer player) Defences.roomCleared(player);
        });
        api.registerTrigger(TriggerType.ON_RELOAD, ctx -> {
            if (ctx.owner() instanceof ServerPlayer player) {
                ProcFeed.show(player, Passive.LAZY_LOADING);
                ItemFx.spot(player, Passive.LAZY_LOADING);
            }
        });
        Wave.register();
        Wave2.register();
        // A gun's own fire is fire.
        Statuses.also(Status.BURN, Signatures::isBurning);
    }

    static void clear() {
        Statuses.clear();
    }

    // ---- Attacking ---------------------------------------------------------------------------

    /** What makes this hit bigger. */
    private static void modifyHit(TriggerContext ctx) {
        if (!(ctx.owner() instanceof ServerPlayer player) || ctx.damage() == null || ctx.other() == null) return;
        State s = ItemServer.state(player);
        if (s == null) return;
        DamageEvent hit = ctx.damage();
        LivingEntity target = ctx.other();
        Wave.bigger(player, s, hit, target);
        Wave2.bigger(player, s, hit, target);

        int zeroShot = s.counts[Passive.ZERO_SHOT.ordinal()];
        if (zeroShot > 0 && hit.canCrit && target.getHealth() >= target.getMaxHealth()) {
            // The pipeline makes it a crit's size.
            hit.crit = true;
            hit.amount *= 1 + (Passive.ZERO_SHOT.strength(zeroShot) - 1) * ItemTuning.ZERO_SHOT_PER_COPY;
            ProcFeed.show(player, Passive.ZERO_SHOT);
            ItemFx.sign(Passive.ZERO_SHOT, target);
            ItemFx.spot(player, Passive.ZERO_SHOT);
            KitFx.sound(player.serverLevel(), target.getBoundingBox().getCenter(), SoundEvents.TRIDENT_HIT, 0.5f, 1.7f);
        }

        // The rest counts the player's own hits, not burns, echoes or other items' damage.
        if (hit.procDepth > 0 || hit.kind == DamageEvent.Kind.STATUS) return;
        int now = ItemServer.now(player);

        int quickDraw = s.counts[Passive.QUICK_DRAW.ordinal()];
        if (now != s.drawTick) s.drawn = quickDraw > 0 && now - s.drawTick >= ItemTuning.QUICK_DRAW_TICKS;
        s.drawTick = now;
        if (s.drawn && quickDraw > 0) {
            hit.amount *= 1 + Passive.QUICK_DRAW.strength(quickDraw) * ItemTuning.QUICK_DRAW_DAMAGE;
            ProcFeed.show(player, Passive.QUICK_DRAW);
            ItemFx.signFrom(player, Passive.QUICK_DRAW, target, 1);
            ItemFx.spot(player, Passive.QUICK_DRAW);
        }

        int fineTune = s.counts[Passive.FINE_TUNE.ordinal()];
        if (fineTune > 0) {
            if (s.fineTarget != target.getId() || now - s.fineTick > ItemTuning.FINE_TUNE_MEMORY_TICKS) s.fineHits = 0;
            double cap = ItemTuning.FINE_TUNE_CAP + (Passive.FINE_TUNE.strength(fineTune) - 1) * ItemTuning.FINE_TUNE_CAP_PER_COPY;
            hit.amount *= 1 + Math.min(cap, s.fineHits * ItemTuning.FINE_TUNE_PER_HIT);
            s.fineTarget = target.getId();
            s.fineTick = now;
            s.fineHits++;
            // From when it is fully tuned: before that every hit would be noise.
            int tuned = (int) Math.ceil(cap / ItemTuning.FINE_TUNE_PER_HIT);
            if (s.fineHits >= tuned) ProcFeed.show(player, Passive.FINE_TUNE);
            // Once, as it gets there: a ring that closes on them, for you alone.
            if (s.fineHits == tuned) {
                Vec3 middle = target.getBoundingBox().getCenter();
                ItemFx.ownSign(player, Passive.FINE_TUNE, middle, middle, 1, target.getId(), 0);
                KitFx.sound(player, SoundEvents.NOTE_BLOCK_CHIME.value(), 0.5f, 1.8f);
            }
        }
    }

    /** What a hit that landed sets off. */
    private static void onHit(TriggerContext ctx) {
        if (!(ctx.owner() instanceof ServerPlayer player) || ctx.damage() == null || ctx.other() == null) return;
        State s = ItemServer.state(player);
        if (s == null) return;
        DamageEvent hit = ctx.damage();
        LivingEntity target = ctx.other();

        if (s.airborne) ProcFeed.show(player, Passive.AIR_GAP);

        // The rest counts the player's own hits, not burns, echoes or other items' damage.
        if (hit.procDepth > 0 || hit.kind == DamageEvent.Kind.STATUS) return;

        if (s.stored > 0) backprop(player, target, s);

        int autocomplete = s.counts[Passive.AUTOCOMPLETE.ordinal()];
        if (autocomplete > 0 && ++s.hits >= ItemTuning.AUTOCOMPLETE_EVERY) {
            s.hits = 0;
            ProcFeed.show(player, Passive.FAN_OUT);
            for (int i = 0, n = Procs.bolts(s); i < n; i++) DelayedHits.later(2 + i * ItemTuning.FAN_DELAY, () -> autocompleteBolt(player, autocomplete));
        }
    }

    /** Backprop: everything stored goes off round the enemy that was hit, and a little later, so it reads as its own thing. */
    private static void backprop(ServerPlayer player, LivingEntity target, State s) {
        double damage = s.stored;
        s.stored = 0;
        ProcFeed.show(player, Passive.BACKPROP);
        Vec3 at = target.getBoundingBox().getCenter();
        ServerLevel level = player.serverLevel();
        DelayedHits.later(2, () -> {
            if (!player.isAlive() || player.level() != level) return;
            double full = Math.min(1, damage / ItemTuning.BACKPROP_MAX);
            ItemFx.sign(level, Passive.BACKPROP, at, at, Wave.reach(player, ItemTuning.BACKPROP_RADIUS), full, -1, 0);
            ItemFx.spot(player, Passive.BACKPROP, true);
            Wave.payloadFx(player, at, Wave.reach(player, ItemTuning.BACKPROP_RADIUS));
            KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.5f + 0.5f * (float) full, 1.5f - 0.5f * (float) full);
            Push.blast(level, at, Wave.reach(player, ItemTuning.BACKPROP_RADIUS), LooseHits.BACKPROP * full, player);
            for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, 1, 1, 1).inflate(Wave.reach(player, ItemTuning.BACKPROP_RADIUS)),
                    e -> KitTargeting.isValidTarget(player, e))) {
                Vec3 away = near.getBoundingBox().getCenter().subtract(at);
                if (away.length() - near.getBbWidth() / 2 > Wave.reach(player, ItemTuning.BACKPROP_RADIUS)) continue;
                Combat.api().damage(Procs.hit(player, near, Passive.BACKPROP, DamageEvent.Kind.AREA, damage)
                        .knockback(near == target ? Vec3.ZERO : KitTargeting.away(target, near).scale(0.5).add(0, 0.2, 0)).proc(0.5, 1));
            }
        });
    }

    /**
     * Cascading Failure: the enemy that fell goes off. Whoever falls to that goes off too, a moment later, so that you see it run
     * through a crowd. It ends by itself: nobody falls twice.
     */
    private static void burst(ServerPlayer player, LivingEntity fallen, int copies) {
        double damage = Math.min(ItemTuning.CASCADE_MOST, fallen.getMaxHealth() * ItemTuning.CASCADE_SHARE) * Passive.CASCADING_FAILURE.strength(copies);
        Vec3 at = fallen.getBoundingBox().getCenter();
        ServerLevel level = player.serverLevel();
        DelayedHits.later(ItemTuning.CASCADE_DELAY, () -> {
            if (!player.isAlive() || player.level() != level) return;
            ProcFeed.show(player, Passive.CASCADING_FAILURE);
            KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.45f, 1.3f + 0.4f * level.random.nextFloat());
            ItemFx.cascade(level, at, Wave.reach(player, ItemTuning.CASCADE_RADIUS), damage / ItemTuning.CASCADE_MOST);
            KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.9f, 0.6f);
            Wave.payloadFx(player, at, Wave.reach(player, ItemTuning.CASCADE_RADIUS));
            Push.blast(level, at, Wave.reach(player, ItemTuning.CASCADE_RADIUS), LooseHits.CASCADE, player);
            for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, 1, 1, 1).inflate(Wave.reach(player, ItemTuning.CASCADE_RADIUS)),
                    e -> KitTargeting.isValidTarget(player, e))) {
                Vec3 away = near.getBoundingBox().getCenter().subtract(at);
                if (away.length() - near.getBbWidth() / 2 > Wave.reach(player, ItemTuning.CASCADE_RADIUS)) continue;
                Vec3 push = new Vec3(away.x, 0, away.z).normalize().scale(0.3).add(0, 0.15, 0);
                Combat.api().damage(Procs.hit(player, near, Passive.CASCADING_FAILURE, DamageEvent.Kind.AREA, damage).knockback(push).noCrit().hitStop(0).proc(0.5, 1));
            }
        });
    }

    private static void autocompleteBolt(ServerPlayer player, int copies) {
        if (!player.isAlive() || player.isRemoved()) return;
        ServerLevel level = player.serverLevel();
        LivingEntity target = level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(ItemTuning.AUTOCOMPLETE_RANGE),
                        e -> KitTargeting.isValidTarget(player, e) && player.hasLineOfSight(e)).stream()
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(player))).orElse(null);
        if (target == null) return;
        ProcFeed.show(player, Passive.AUTOCOMPLETE);
        // From a launcher if they carry one, else from its own.
        State s = ItemServer.state(player);
        Passive from = Procs.bolts(s) > 1 || ItemServer.count(player, Passive.WEBHOOK) > 0 ? Procs.launcher(s) : Passive.AUTOCOMPLETE;
        ItemFx.boltFrom(player, from, target, Procs.bolts(s) > 1);
        ItemFx.spot(player, from);
        KitFx.sound(player, SoundEvents.AMETHYST_BLOCK_HIT, 0.5f, 2.0f);
        Combat.api().damage(Procs.hit(player, target, Passive.AUTOCOMPLETE, DamageEvent.Kind.RANGED,
                ItemTuning.AUTOCOMPLETE_DAMAGE * Passive.AUTOCOMPLETE.strength(copies) * Procs.boltStrength(ItemServer.state(player))).hitStop(0).proc(0.5, 1));
    }

    private static void onKill(TriggerContext ctx) {
        if (ctx.other() == null || !(ctx.owner() instanceof ServerPlayer player)) return;
        Tokens.dropFrom(ctx.other());
        int cascade = ItemServer.count(player, Passive.CASCADING_FAILURE);
        if (cascade > 0) burst(player, ctx.other(), cascade);
        if (ctx.damage() != null) Procs.onKill(player, ctx.other(), ctx.damage());
        int warmCache = ItemServer.count(player, Passive.WARM_CACHE);
        if (warmCache > 0 && coolWands(player, (int) Math.round(Passive.WARM_CACHE.strength(warmCache) * ItemTuning.WARM_CACHE_TICKS))) {
            ProcFeed.show(player, Passive.WARM_CACHE);
            // What the kill gives the wand, from where they fell to your hands.
            ItemFx.ownSign(player, Passive.WARM_CACHE, ctx.other().getBoundingBox().getCenter(), Procs.hands(player), 1, -1, 0);
        }
    }

    /**
     * Takes {@code ticks} off every carried wand's cooldown, and off its big spell's recharge.
     *
     * @return whether there is a wand
     */
    static boolean coolWands(ServerPlayer player, int ticks) {
        ItemCooldowns cooldowns = player.getCooldowns();
        Set<Item> wands = new HashSet<>();
        for (ItemStack stack : player.getInventory().items) {
            if (!(stack.getItem() instanceof WandItem)) continue;
            wands.add(stack.getItem());
            SpellItems.speedUp(stack, ticks);
        }
        for (Item wand : wands) {
            if (!cooldowns.isOnCooldown(wand)) continue;
            // Vanilla only reports the fraction left. One tick changes it by 1/total, which gives the total.
            float left = cooldowns.getCooldownPercent(wand, 0f);
            float perTick = left - cooldowns.getCooldownPercent(wand, 1f);
            int remaining = perTick <= 0 ? 0 : Math.round(left / perTick) - ticks;
            if (remaining > 0) cooldowns.addCooldown(wand, remaining);
            else cooldowns.removeCooldown(wand);
        }
        return !wands.isEmpty();
    }

    // ---- Being hit ---------------------------------------------------------------------------

    private static void onDamageTaken(TriggerContext ctx) {
        DamageEvent hit = ctx.damage();
        if (hit == null) return;
        if (ctx.owner() instanceof ServerPlayer player) playerHurt(player, hit);
    }

    /** Stack Trace and Bug Report: what an enemy takes more, from everyone or from whoever carries the report. Read the mark before renewing it. */
    private static void onWeakness(TriggerContext ctx) {
        DamageEvent hit = ctx.damage();
        if (hit == null || ctx.owner() instanceof ServerPlayer) return;
        LivingEntity enemy = ctx.owner();
        double marked = Statuses.strength(enemy, Status.MARK);
        if (marked > 0) hit.amount *= 1 + Passive.STACK_TRACE.strength((int) marked) * ItemTuning.STACK_TRACE_BONUS;
        if (!(ctx.other() instanceof ServerPlayer player)) return;
        Procs.report(player, enemy, hit);
        Wave2.weak(player, enemy, hit);
        int copies = ItemServer.count(player, Passive.STACK_TRACE);
        if (copies == 0 || !Statuses.hold(player, enemy, Status.MARK, ItemTuning.STACK_TRACE_TICKS, copies)) return;
        ProcFeed.show(player, Passive.STACK_TRACE);
        ItemFx.sign(Passive.STACK_TRACE, enemy);
        ItemFx.spot(player, Passive.STACK_TRACE);
    }

    private static void playerHurt(ServerPlayer player, DamageEvent hit) {
        State s = ItemServer.state(player);
        if (s == null) return;
        int now = ItemServer.now(player);
        // These two are in the player's stats, and have made the hit smaller already.
        if (hit.amount > 0) ProcFeed.show(player, Passive.CHECKSUM_RING);
        if (hit.amount > 0 && s.airborne) ProcFeed.show(player, Passive.AIR_GAP);
        double whole = hit.amount;
        Wave2.hurt(player, s, hit);
        Defences.soften(player, s, hit);
        Defences.round(player, s, hit);

        int bracelets = s.counts[Passive.RATE_LIMIT_BRACELET.ordinal()];
        if (bracelets > 0) {
            while (!s.recentHurt.isEmpty() && now - s.recentHurt.peekFirst().tick() >= ItemTuning.RATE_LIMIT_WINDOW) s.recentHurt.removeFirst();
            double before = 0;
            for (Hurt hurt : s.recentHurt) before += hurt.amount();
            double allowed = Math.max(0, ItemTuning.RATE_LIMIT_DAMAGE - before);
            double excess = Math.max(0, hit.amount - allowed);
            hit.amount -= excess * ItemTuning.RATE_LIMIT_CUT * Passive.RATE_LIMIT_BRACELET.strength(bracelets);
            if (excess > 0) ProcFeed.show(player, Passive.RATE_LIMIT_BRACELET);
            s.recentHurt.addLast(new Hurt(now, hit.amount));
        }
        // Whatever of theirs made it smaller, one sign for all of it: a piece of shield on the side it came from.
        if (whole > 0 && whole - hit.amount >= ItemTuning.GUARD_SHOWS) {
            Entity from = hit.direct != null ? hit.direct : hit.attacker;
            Vec3 side = from == null ? player.position().add(player.getLookAngle().scale(3)) : from.getBoundingBox().getCenter();
            boolean uncommon = s.counts[Passive.FIREWALL_BRACELET.ordinal()] > 0 && hit.direct instanceof KcEnemyProjectile || s.counts[Passive.BACKOFF_ANKLET.ordinal()] > 0;
            ItemFx.ownSign(player, uncommon ? Passive.FIREWALL_BRACELET : Passive.CHECKSUM_RING, player.position(), side, (whole - hit.amount) / whole, player.getId(), 0);
        }
        int backprop = s.counts[Passive.BACKPROP.ordinal()];
        if (backprop > 0) {
            double n = Passive.BACKPROP.strength(backprop), max = n * ItemTuning.BACKPROP_MAX;
            boolean full = s.stored >= max;
            s.stored = Math.min(max, s.stored + Math.max(0, hit.amount) * n * ItemTuning.BACKPROP_FACTOR);
            if (!full && s.stored >= max) KitFx.sound(player, SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.6f, 1.6f);
        }
        s.lastHurt = now;
        s.heartbeatTicks = 0;
        Defences.answer(player, s, hit);
        HotfixPassives.beforeDeath(player, s, hit);
    }

    // ---- Every tick --------------------------------------------------------------------------

    static void tick(ServerPlayer player, State s) {
        AttentionHead.tick(player, s, s.counts[Passive.ATTENTION_HEAD.ordinal()]);
        Defences.tick(player, s);
        Procs.tick(player, s);
        BroadcastStorm.tick(player, s);
        if (s.counts[Passive.BACKPROP.ordinal()] == 0) s.stored = 0;
        // What is stored shows round the hands: a trickle, or a lot of it.
        else if (s.stored > 0 && ItemServer.now(player) % 4 == 0) {
            KitFx.particles(player.serverLevel(), KitFx.TEAL_SMALL, player.position().add(0, 0.9, 0), 1 + (int) (4 * s.stored / ItemTuning.BACKPROP_MAX), 0.35, 0);
        }

        int pendants = s.counts[Passive.HEARTBEAT_PENDANT.ordinal()];
        if (pendants > 0 && player.getHealth() < player.getMaxHealth() && ItemServer.now(player) - s.lastHurt >= ItemTuning.HEARTBEAT_DELAY) {
            if (++s.heartbeatTicks >= ItemTuning.HEARTBEAT_INTERVAL / Passive.HEARTBEAT_PENDANT.strength(pendants)) {
                s.heartbeatTicks = 0;
                Combat.api().heal(player, 1, "heartbeat_pendant");
                ProcFeed.show(player, Passive.HEARTBEAT_PENDANT);
                ItemFx.heal(player, player.position(), 0.15);
            }
        }

        boolean airborne = !player.onGround() && !player.isInWater() && !player.onClimbable() && !player.isPassenger()
                && !player.getAbilities().flying && !player.isSpectator();
        int airGap = s.counts[Passive.AIR_GAP.ordinal()];
        if (airGap > 0 && airborne != s.airborne) {
            if (airborne) Passive.AIR_GAP.setAirborne(player, airGap);
            else Passive.AIR_GAP.apply(player, 0);
        }
        if (airborne) {
            s.peakY = s.airborne ? Math.max(s.peakY, player.getY()) : player.getY();
        } else if (s.airborne && player.onGround()) {
            int descent = s.counts[Passive.GRADIENT_DESCENT.ordinal()];
            // Terminal Velocity lands for itself too, as one Gradient Descent would.
            if (descent > 0 || s.counts[Passive.TERMINAL_VELOCITY.ordinal()] > 0) land(player, s, s.peakY - player.getY(), Math.max(1, descent));
        }
        s.airborne = airborne;
        Wave.tick(player, s);
        Wave2.tick(player, s);
    }

    private static void land(ServerPlayer player, State s, double fall, int copies) {
        if (fall < ItemTuning.DESCENT_MIN_FALL) return;
        ProcFeed.show(player, Passive.GRADIENT_DESCENT);
        double damage = Math.min(fall, ItemTuning.DESCENT_MAX_FALL) * ItemTuning.DESCENT_DAMAGE_PER_BLOCK * Passive.GRADIENT_DESCENT.strength(copies) * Wave2.landing(s);
        double radius = Wave.reach(player, ItemTuning.DESCENT_RADIUS * Wave2.landingReach(s));
        boolean felled = false;
        if (s.counts[Passive.TERMINAL_VELOCITY.ordinal()] > 0) {
            ItemFx.crater(player.serverLevel(), player.position(), radius);
            ItemFx.spot(player, Passive.TERMINAL_VELOCITY, true);
        }
        for (LivingEntity target : KitTargeting.cylinder(player, radius, 1, 1.5)) {
            felled |= Combat.api().damage(Procs.hit(player, target, Passive.GRADIENT_DESCENT, DamageEvent.Kind.AREA, damage)
                    .knockback(KitTargeting.away(player, target).scale(0.35).add(0, 0.2, 0)).proc(0.5, 1)).killed();
        }
        ItemFx.dust(player.serverLevel(), player.position(), radius, 1);
        Wave.payloadFx(player, player.position().add(0, 0.3, 0), radius);
        if (s.counts[Passive.TERMINAL_VELOCITY.ordinal()] == 0) {
            ItemFx.sign(player.serverLevel(), Passive.GRADIENT_DESCENT, player.position(), player.position(), radius, 1, -1, 0);
        }
        KitFx.sound(player, SoundEvents.MACE_SMASH_GROUND, 0.5f, 1.4f);
        if (felled) Wave2.launch(player, s);
    }
}
