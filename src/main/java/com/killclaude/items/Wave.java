package com.killclaude.items;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.HitTag;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.Luck;
import com.killclaude.combat.status.Status;
import com.killclaude.combat.status.Statuses;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitModule;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.Enemy;
import com.killclaude.items.ItemServer.State;
import com.killclaude.items.fx.ItemFx;
import com.killclaude.physics.Push;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * The first wave of items 2.0 (docs/COMBAT_AND_ITEMS.md §3f): fourteen items that each fill a hole of the builds table, and
 * shock and frost, which they put on. {@link PassiveTriggers} and {@link Procs} call in here at each step of a hit; none of
 * these asks for another item by name, only for a sort of hit or a status.
 */
final class Wave {
    private Wave() {}

    /** What the lightning of a shocked enemy is, in the notes of a run and in a hit's chain. */
    static final ResourceLocation SHOCK = KcIds.id("status/shock");

    static void register() {
        CombatApi api = Combat.api();
        api.registerTrigger(TriggerType.ON_JUMP, ctx -> {
            if (ctx.owner() instanceof ServerPlayer player) jumped(player);
        });
        api.registerTrigger(TriggerType.ON_ROOM_CLEAR, ctx -> {
            if (ctx.owner() instanceof ServerPlayer player) roomCleared(player);
        });
        // A boss is slowed and never frozen solid.
        Statuses.freezable(target -> !boss(target));
    }

    private static java.util.Set<net.minecraft.world.entity.EntityType<?>> bosses;

    static boolean boss(LivingEntity target) {
        if (bosses == null) {
            bosses = com.killclaude.enemy.EnemyEntities.all().stream().filter(Enemy::isBoss).map(e -> (net.minecraft.world.entity.EntityType<?>) e.get())
                    .collect(java.util.stream.Collectors.toSet());
        }
        return bosses.contains(target.getType());
    }

    // ---- Before the hit lands ----------------------------------------------------------------

    /** Payload and First Impression: what makes this hit bigger. */
    static void bigger(ServerPlayer player, State s, DamageEvent hit, LivingEntity target) {
        int payload = s.counts[Passive.PAYLOAD.ordinal()];
        if (payload > 0 && hit.is(HitTag.EXPLOSION)) {
            hit.amount *= 1 + Passive.PAYLOAD.strength(payload) * ItemTuning.PAYLOAD_DAMAGE;
            ProcFeed.show(player, Passive.PAYLOAD);
        }
        // The player's own hits only: a share of one has it in it already.
        if (hit.procDepth > 0 || hit.kind == DamageEvent.Kind.STATUS) return;
        int first = s.counts[Passive.FIRST_IMPRESSION.ordinal()];
        if (first > 0 && target.getHealth() > target.getMaxHealth() * ItemTuning.IMPRESSION_ABOVE) {
            hit.amount *= 1 + Passive.FIRST_IMPRESSION.strength(first) * ItemTuning.IMPRESSION_DAMAGE;
            ProcFeed.show(player, Passive.FIRST_IMPRESSION);
            ProcFx.strike(player.serverLevel(), target.getBoundingBox().getCenter(), 6);
        }
    }

    /** How far an explosion of theirs reaches: Payload. */
    static double reach(ServerPlayer player, double radius) {
        int payload = ItemServer.count(player, Passive.PAYLOAD);
        if (payload == 0) return radius;
        return radius + Math.min(ItemTuning.PAYLOAD_REACH_MOST, ItemTuning.PAYLOAD_REACH + (Passive.PAYLOAD.strength(payload) - 1) * ItemTuning.PAYLOAD_REACH_PER_COPY);
    }

    /** What an explosion of theirs shows on top when Payload made it bigger. */
    static void payloadFx(ServerPlayer player, Vec3 at, double radius) {
        if (ItemServer.count(player, Passive.PAYLOAD) > 0) ItemFx.payload(player.serverLevel(), at, radius);
    }

    // ---- Once it has landed ------------------------------------------------------------------

    /** Overheat, Freeze Frame, Static Charge, and what a shocked enemy passes on. Never for bleeding or fire, nor for a hit that starts nothing. */
    static void landed(ServerPlayer player, State s, LivingEntity target, DamageEvent hit) {
        ServerLevel level = player.serverLevel();
        Vec3 at = target.getBoundingBox().getCenter();

        // Before Static Charge, or the hit that shocks would be passed on itself.
        if (Statuses.has(target, Status.SHOCK) && !hit.cameFrom(SHOCK)) {
            Procs.lightning(player, s, target, hit.struck * ItemTuning.SHOCK_SHARE, 1, hit, ItemTuning.SHOCK_PROC, ItemTuning.SHOCK_RANGE,
                    (next, damage) -> DamageEvent.of(player, next, SHOCK, DamageEvent.Kind.RANGED, damage).tag(HitTag.ITEM, HitTag.LIGHTNING));
        }

        int overheat = s.counts[Passive.OVERHEAT.ordinal()];
        if (overheat > 0 && Luck.roll(player, ItemTuning.OVERHEAT_CHANCE * Passive.OVERHEAT.strength(overheat) * hit.procCoefficient)) {
            // Only as they catch: on one who burns already it would be noise.
            if (!Statuses.burns(target)) {
                ItemFx.ignite(level, target);
                ItemFx.spot(player, Passive.OVERHEAT);
            }
            Statuses.burn(player, target, Passive.OVERHEAT.source, ItemTuning.OVERHEAT_PER_SECOND, ItemTuning.OVERHEAT_SECONDS);
            ProcFeed.show(player, Passive.OVERHEAT);
            KitFx.sound(level, at, SoundEvents.FIRECHARGE_USE, 0.3f, 1.6f);
        }

        int frame = s.counts[Passive.FROST_BYTE.ordinal()];
        if (frame > 0 && Luck.roll(player, ItemTuning.FREEZE_CHANCE * Passive.FROST_BYTE.strength(frame) * hit.procCoefficient)) {
            ProcFeed.show(player, Passive.FROST_BYTE);
            chill(player, target, 1);
        }

        int charge = s.counts[Passive.STATIC_CHARGE.ordinal()];
        if (charge > 0 && hit.procDepth == 0 && ++s.staticHits >= ItemTuning.STATIC_EVERY) {
            s.staticHits = 0;
            Statuses.hold(player, target, Status.SHOCK, ItemTuning.SHOCK_TICKS + (int) Math.round((Passive.STATIC_CHARGE.strength(charge) - 1) * ItemTuning.SHOCK_TICKS_PER_COPY), 1);
            ItemFx.spot(player, Passive.STATIC_CHARGE);
            ProcFeed.show(player, Passive.STATIC_CHARGE);
            KitFx.sound(level, at, SoundEvents.BEE_STING, 0.6f, 1.9f);
        }
    }

    /** Adds chills. The ice that builds on them is drawn by their state ({@link ItemFx}); a freeze also breaks out of the ground. */
    static void chill(ServerPlayer player, LivingEntity target, int times) {
        ServerLevel level = player.serverLevel();
        Vec3 at = target.getBoundingBox().getCenter();
        if (Statuses.chill(player, target, times)) {
            ItemFx.frost(level, target.position(), target.getBbWidth() / 2 + 0.6);
            KitFx.sound(level, at, SoundEvents.GLASS_BREAK, 0.9f, 0.5f);
        } else {
            KitFx.sound(level, at, SoundEvents.POWDER_SNOW_STEP, 0.6f, 1.5f);
        }
    }

    /** Unit Test: a crit heals, but not all the time. */
    static void crit(ServerPlayer player, State s) {
        int tests = s.counts[Passive.UNIT_TEST.ordinal()], now = ItemServer.now(player);
        if (tests == 0 || now < s.testReadyAt || player.getHealth() >= player.getMaxHealth()) return;
        s.testReadyAt = now + ItemTuning.UNIT_TEST_EVERY;
        Combat.api().heal(player, Passive.UNIT_TEST.strength(tests) * ItemTuning.UNIT_TEST_HP, "unit_test");
        ProcFeed.show(player, Passive.UNIT_TEST);
        ItemFx.heal(player, player.position(), 0.2);
    }

    /** Garbage Collector, Cache Hit and Hang Time: what a kill gives back. */
    static void killed(ServerPlayer player, State s, LivingEntity fallen, DamageEvent hit) {
        int collector = s.counts[Passive.MARK_SWEEP.ordinal()];
        if (collector > 0 && (Statuses.bleeds(fallen) > 0 || hit.is(HitTag.BLEED))) {
            if (player.getHealth() < player.getMaxHealth()) ItemFx.heal(player, fallen.getBoundingBox().getCenter(), 0.4);
            Combat.api().heal(player, Passive.MARK_SWEEP.strength(collector) * ItemTuning.COLLECTOR_HP, "mark_sweep");
            ProcFeed.show(player, Passive.MARK_SWEEP);
        }
        int cache = s.counts[Passive.HEAP_SPACE.ordinal()];
        if (cache > 0) {
            s.cacheTicks = ItemTuning.CACHE_TICKS;
            float before = player.getAbsorptionAmount();
            cache(player, cache);
            ProcFeed.show(player, Passive.HEAP_SPACE);
            // Only when a piece arrived: at the limit nothing does.
            if (player.getAbsorptionAmount() > before) ItemFx.gold(player, fallen.getBoundingBox().getCenter());
        }
        if (s.hanging) {
            KitModule.refillAirJumps(player);
            ProcFeed.show(player, Passive.HANG_TIME);
            KitFx.sound(player, SoundEvents.NOTE_BLOCK_CHIME.value(), 0.5f, 1.5f);
        }
    }

    /**
     * Cache Hit's golden hearts: one more piece, or with 0 copies none of them any more. They are vanilla's, in one bar with the
     * Failover Necklace's.
     */
    static void cache(ServerPlayer player, int copies) {
        AttributeInstance most = player.getAttribute(Attributes.MAX_ABSORPTION);
        if (most == null) return;
        if (copies == 0) {
            if (most.removeModifier(Passive.HEAP_SPACE.source)) player.setAbsorptionAmount((float) Math.min(player.getAbsorptionAmount(), most.getValue()));
            return;
        }
        double room = ItemTuning.CACHE_MOST + (Passive.HEAP_SPACE.strength(copies) - 1) * ItemTuning.CACHE_MOST_PER_COPY;
        most.addOrUpdateTransientModifier(new AttributeModifier(Passive.HEAP_SPACE.source, room, AttributeModifier.Operation.ADD_VALUE));
        player.setAbsorptionAmount((float) Math.min(most.getValue(), player.getAbsorptionAmount() + ItemTuning.CACHE_HP));
    }

    // ---- Jumps, rooms, and every tick --------------------------------------------------------

    /** Jump Table: the double jump pushes off from everyone below and around. */
    private static void jumped(ServerPlayer player) {
        int tables = ItemServer.count(player, Passive.JUMP_TABLE);
        if (tables == 0) return;
        ServerLevel level = player.serverLevel();
        Vec3 at = player.position();
        double radius = reach(player, ItemTuning.JUMP_TABLE_RADIUS);
        ProcFeed.show(player, Passive.JUMP_TABLE);
        ItemFx.jumpRing(level, at, radius);
        ItemFx.spot(player, Passive.JUMP_TABLE);
        payloadFx(player, at, radius);
        KitFx.sound(level, at, SoundEvents.WIND_CHARGE_BURST.value(), 0.6f, 1.3f);
        Push.blast(level, at, radius, LooseHits.BREAKER * 0.5, player);
        for (LivingEntity near : Procs.near(player, at.add(0, -0.5, 0), radius, e -> true)) {
            Combat.api().damage(Procs.hit(player, near, Passive.JUMP_TABLE, DamageEvent.Kind.AREA, ItemTuning.JUMP_TABLE_DAMAGE * Passive.JUMP_TABLE.strength(tables))
                    .knockback(KitTargeting.away(player, near).scale(0.6).add(0, 0.25, 0)).noCrit().hitStop(0).proc(0.5, 1));
        }
    }

    /** Checkpoint. */
    private static void roomCleared(ServerPlayer player) {
        int points = ItemServer.count(player, Passive.CHECKPOINT);
        if (points == 0 || !player.isAlive()) return;
        if (player.getHealth() < player.getMaxHealth()) ItemFx.heal(player, player.position(), 0.5);
        Combat.api().heal(player, Passive.CHECKPOINT.strength(points) * ItemTuning.CHECKPOINT_HP, "checkpoint");
        ProcFeed.show(player, Passive.CHECKPOINT);
        KitFx.sound(player, SoundEvents.NOTE_BLOCK_CHIME.value(), 0.6f, 1.2f);
    }

    /** Exception Handler while they are low, Hang Time while they are in the air, and Cache Hit's hearts going. */
    static void tick(ServerPlayer player, State s) {
        int handler = s.counts[Passive.EXCEPTION_HANDLER.ordinal()];
        boolean low = handler > 0 && player.isAlive() && player.getHealth() <= player.getMaxHealth() * ItemTuning.HANDLER_BELOW;
        if (low != s.low) {
            s.low = low;
            double boost = low ? ItemTuning.HANDLER_BOOST + (Passive.EXCEPTION_HANDLER.strength(handler) - 1) * ItemTuning.HANDLER_BOOST_PER_COPY : 0;
            Passive.EXCEPTION_HANDLER.setBoost(player, boost, boost);
            if (low) {
                ProcFeed.show(player, Passive.EXCEPTION_HANDLER);
                KitFx.sound(player, SoundEvents.RESPAWN_ANCHOR_CHARGE, 0.6f, 0.8f);
            }
        }

        int hang = s.counts[Passive.HANG_TIME.ordinal()];
        boolean hanging = hang > 0 && s.airborne;
        if (hanging != s.hanging) {
            s.hanging = hanging;
            Passive.HANG_TIME.setBoost(player, 0, hanging ? ItemTuning.HANG_SPEED + (Passive.HANG_TIME.strength(hang) - 1) * ItemTuning.HANG_SPEED_PER_COPY : 0);
        }
        if (hanging) ProcFeed.show(player, Passive.HANG_TIME);
        ItemFx.aura(player, low, hanging);

        if (s.cacheTicks > 0 && (--s.cacheTicks == 0 || s.counts[Passive.HEAP_SPACE.ordinal()] == 0)) {
            s.cacheTicks = 0;
            cache(player, 0);
        }
    }

    /** How many more enemies lightning of theirs goes to, and how much harder each jump hits than the one before: Load Balancer. */
    static int moreJumps(State s) {
        return ItemTuning.BALANCER_JUMPS * s.counts[Passive.LOAD_BALANCER.ordinal()];
    }

    static double jumpGrowth(State s) {
        return s.counts[Passive.LOAD_BALANCER.ordinal()] > 0 ? 1 + ItemTuning.BALANCER_GROWTH : 1;
    }

    /** How many more enemies a bolt goes on to when it defeats its own: Callback. */
    static int callbacks(State s) {
        return s == null ? 0 : s.counts[Passive.RETURN_CALL.ordinal()];
    }
}
