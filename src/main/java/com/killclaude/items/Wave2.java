package com.killclaude.items;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi;
import com.killclaude.combat.CombatApi.TriggerType;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.HitTag;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.Luck;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.status.Status;
import com.killclaude.combat.status.Statuses;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitModule;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.ItemServer.State;
import com.killclaude.items.fx.ItemFx;
import com.killclaude.physics.Push;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * The second wave of items 2.0 (docs/COMBAT_AND_ITEMS.md §3f): the triggers nothing used before (the last shot, a reload, a
 * cast, a swing), and what shock, frost and a landing pay off in. Called from the same places as {@link Wave}.
 */
final class Wave2 {
    private Wave2() {}

    static void register() {
        CombatApi api = Combat.api();
        api.registerTrigger(TriggerType.ON_EMPTY, ctx -> {
            State s = ctx.owner() instanceof ServerPlayer player ? ItemServer.state(player) : null;
            // The shot is in the air: the hit it makes is the one.
            if (s != null && s.counts[Passive.LAST_TOKEN.ordinal()] > 0) {
                s.tokenUntil = ItemServer.now((ServerPlayer) ctx.owner()) + ItemTuning.TOKEN_TICKS;
                s.tokenTick = -1;
            }
        });
        api.registerTrigger(TriggerType.ON_CAST, ctx -> {
            if (!(ctx.owner() instanceof ServerPlayer player)) return;
            State s = ItemServer.state(player);
            int copies = s == null ? 0 : s.counts[Passive.RECURSION.ordinal()];
            if (copies == 0 || !Luck.roll(player, ItemTuning.RECURSION_CHANCE * Passive.RECURSION.strength(copies))) return;
            s.recurUntil = ItemServer.now(player) + ItemTuning.RECURSION_WINDOW;
            ProcFeed.show(player, Passive.RECURSION);
            KitFx.sound(player, SoundEvents.ILLUSIONER_MIRROR_MOVE, 0.8f, 1.5f);
            ItemFx.spot(player, Passive.RECURSION, true);
        });
        api.registerTrigger(TriggerType.ON_RELOAD, ctx -> {
            if (ctx.owner() instanceof ServerPlayer player) reloaded(player);
        });
        api.registerTrigger(TriggerType.ON_SWING, ctx -> {
            if (ctx.owner() instanceof ServerPlayer player) swung(player);
        });
    }

    /** Whether it is a hit of their own hand: no item's, no burn's, nothing that came of another hit. */
    private static boolean own(DamageEvent hit) {
        return hit.procDepth == 0 && hit.kind != DamageEvent.Kind.STATUS && !hit.is(HitTag.ITEM);
    }

    // ---- Before the hit lands ----------------------------------------------------------------

    /** Root Access and Last Token: what makes this hit bigger. */
    static void bigger(ServerPlayer player, State s, DamageEvent hit, LivingEntity target) {
        int root = s.counts[Passive.ROOT_ACCESS.ordinal()];
        if (root > 0 && Wave.boss(target)) {
            hit.amount *= 1 + Passive.ROOT_ACCESS.strength(root) * ItemTuning.ROOT_DAMAGE;
            ItemFx.root(target);
            ProcFeed.show(player, Passive.ROOT_ACCESS);
        }
        int token = s.counts[Passive.LAST_TOKEN.ordinal()], now = ItemServer.now(player);
        // Every pellet of that one shot: they strike in the same tick.
        if (token > 0 && own(hit) && hit.kind == DamageEvent.Kind.RANGED && now <= s.tokenUntil && (s.tokenTick < 0 || s.tokenTick == now)) {
            if (s.tokenTick < 0) {
                ProcFeed.show(player, Passive.LAST_TOKEN);
                ItemFx.lance(player, target);
                ItemFx.spot(player, Passive.LAST_TOKEN, true);
                KitFx.sound(player.serverLevel(), target.getBoundingBox().getCenter(), SoundEvents.ANVIL_LAND, 0.35f, 1.8f);
            }
            s.tokenTick = now;
            hit.amount *= 1 + Passive.LAST_TOKEN.strength(token) * ItemTuning.TOKEN_DAMAGE;
        } else if (s.tokenTick >= 0 && s.tokenTick != now) {
            s.tokenUntil = Integer.MIN_VALUE;
            s.tokenTick = -1;
        }
    }

    /** Thermal Throttle: what a chilled enemy takes more from whoever carries it. */
    static void weak(ServerPlayer player, LivingEntity enemy, DamageEvent hit) {
        int throttle = ItemServer.count(player, Passive.THERMAL_THROTTLE);
        if (throttle == 0 || !Statuses.has(enemy, Status.COLD)) return;
        hit.amount *= 1 + throttle * ItemTuning.THROTTLE_DAMAGE;
        ProcFeed.show(player, Passive.THERMAL_THROTTLE);
    }

    /** Thermal Throttle: a chilled enemy hits softer. */
    static void hurt(ServerPlayer player, State s, DamageEvent hit) {
        int throttle = s.counts[Passive.THERMAL_THROTTLE.ordinal()];
        if (throttle == 0 || hit.attacker == null || !Statuses.has(hit.attacker, Status.COLD)) return;
        hit.amount *= 1 - Passive.THERMAL_THROTTLE.strength(throttle) * ItemTuning.THROTTLE_SOFTER;
        ItemFx.throttle(hit.attacker);
        ProcFeed.show(player, Passive.THERMAL_THROTTLE);
    }

    // ---- Once it has landed ------------------------------------------------------------------

    /** Deep Freeze, Recursion and Double Dispatch. */
    static void landed(ServerPlayer player, State s, LivingEntity target, DamageEvent hit) {
        ServerLevel level = player.serverLevel();
        int now = ItemServer.now(player);

        int deep = s.counts[Passive.DEEP_FREEZE.ordinal()];
        if (deep > 0 && hit.struck >= ItemTuning.BAND_HIT && !hit.cameFrom(Passive.DEEP_FREEZE.source) && Statuses.shatter(target)) {
            ProcFeed.show(player, Passive.DEEP_FREEZE);
            Vec3 at = target.getBoundingBox().getCenter();
            double damage = Math.min(ItemTuning.SHATTER_MOST, target.getMaxHealth() * ItemTuning.SHATTER_SHARE) * Passive.DEEP_FREEZE.strength(deep);
            ItemFx.shatter(level, at, ItemTuning.SHATTER_RADIUS);
            ItemFx.spot(player, Passive.DEEP_FREEZE, true);
            KitFx.sound(level, at, SoundEvents.GLASS_BREAK, 1.2f, 0.4f);
            KitFx.sound(level, at, SoundEvents.TRIDENT_THUNDER.value(), 0.3f, 1.9f);
            Push.blast(level, at, ItemTuning.SHATTER_RADIUS, LooseHits.CASCADE, player);
            for (LivingEntity near : Procs.near(player, at, ItemTuning.SHATTER_RADIUS, e -> true)) {
                Combat.api().damage(Procs.hit(player, near, Passive.DEEP_FREEZE, DamageEvent.Kind.AREA, near == target ? damage : damage * ItemTuning.SHATTER_AROUND)
                        .knockback(near == target ? Vec3.ZERO : KitTargeting.away(target, near).scale(0.4).add(0, 0.2, 0)).exact().noCrit().after(hit, 0.5));
                // The cold goes on to them.
                if (near != target) Statuses.chill(player, near, 2);
            }
        }

        if (!own(hit)) return;

        int recursion = s.counts[Passive.RECURSION.ordinal()];
        if (recursion > 0 && now <= s.recurUntil && hit.kind != DamageEvent.Kind.MELEE && !hit.cameFrom(Passive.RECURSION.source)) {
            again(player, target, hit, Passive.RECURSION, ItemTuning.RECURSION_DELAY, 0.5);
        }

        int dispatch = s.counts[Passive.DOUBLE_DISPATCH.ordinal()];
        if (dispatch > 0 && Luck.roll(player, ItemTuning.DISPATCH_CHANCE * Passive.DOUBLE_DISPATCH.strength(dispatch) * hit.procCoefficient)) {
            ProcFeed.show(player, Passive.DOUBLE_DISPATCH);
            again(player, target, hit, Passive.DOUBLE_DISPATCH, ItemTuning.DISPATCH_DELAY, 1);
        }
    }

    /**
     * The same hit once more, a moment later: as big as it struck, of the same sort, and it sets items off as a hit of its own
     * at this share of their chance. It is one step on in the chain, so it is never made a third time.
     */
    private static void again(ServerPlayer player, LivingEntity target, DamageEvent hit, Passive by, int delay, double coefficient) {
        ServerLevel level = player.serverLevel();
        double amount = hit.struck;
        ItemFx.ghost(target, delay, by == Passive.DOUBLE_DISPATCH);
        DelayedHits.later(delay, () -> {
            if (!player.isAlive() || !target.isAlive() || target.level() != level) return;
            Vec3 at = target.getBoundingBox().getCenter();
            DamageEvent echo = DamageEvent.of(player, target, by.source, hit.kind, amount);
            echo.tags.addAll(hit.tags);
            KitFx.sound(level, at, SoundEvents.AMETHYST_BLOCK_HIT, by == Passive.DOUBLE_DISPATCH ? 1.1f : 0.8f, by == Passive.DOUBLE_DISPATCH ? 0.6f : 0.9f);
            Combat.api().damage(echo.exact().noCrit().hitStop(0).after(hit, coefficient));
        });
    }

    /** Power Surge: a shocked enemy that falls leaves a storm where it stood. */
    static void killed(ServerPlayer player, State s, LivingEntity fallen) {
        int surge = s.counts[Passive.POWER_SURGE.ordinal()];
        if (surge == 0 || !Statuses.has(fallen, Status.SHOCK)) return;
        ServerLevel level = player.serverLevel();
        Vec3 at = fallen.getBoundingBox().getCenter().add(0, 0.6, 0);
        double damage = ItemTuning.SURGE_DAMAGE * Passive.POWER_SURGE.strength(surge);
        ProcFeed.show(player, Passive.POWER_SURGE);
        KitFx.sound(level, at, SoundEvents.TRIDENT_THUNDER.value(), 1.0f, 1.2f);
        Vec3 cloud = ItemFx.cloudOver(level, at);
        ItemFx.surge(level, at, cloud, ItemTuning.SURGE_RANGE, ItemTuning.SURGE_TICKS);
        ItemFx.spot(player, Passive.POWER_SURGE, true);
        DelayedHits.repeat(ItemTuning.SURGE_EVERY, ItemTuning.SURGE_TICKS / ItemTuning.SURGE_EVERY, i -> {
            if (!player.isAlive() || player.level() != level) return false;
            List<LivingEntity> near = new ArrayList<>(Procs.near(player, at, ItemTuning.SURGE_RANGE, e -> true));
            near.sort(Comparator.comparingDouble(e -> e.distanceToSqr(at)));
            for (LivingEntity enemy : near.subList(0, Math.min(near.size(), ItemTuning.SURGE_TARGETS + Wave.moreJumps(s)))) {
                ItemFx.heavyBolt(level, cloud, enemy);
                Combat.api().damage(Procs.hit(player, enemy, Passive.POWER_SURGE, DamageEvent.Kind.RANGED, damage).noCrit().hitStop(0).proc(ItemTuning.STORM_PROC, 1));
            }
            if (!near.isEmpty()) KitFx.sound(level, at, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.5f, 1.8f);
            return true;
        });
    }

    // ---- Reloads, swings, landings, and every tick -------------------------------------------

    /** Flush. */
    private static void reloaded(ServerPlayer player) {
        int copies = ItemServer.count(player, Passive.FLUSH);
        if (copies == 0) return;
        ServerLevel level = player.serverLevel();
        Vec3 at = player.position().add(0, 0.9, 0);
        double radius = Wave.reach(player, ItemTuning.FLUSH_RADIUS);
        ProcFeed.show(player, Passive.FLUSH);
        ItemFx.flush(level, at, radius);
        Wave.payloadFx(player, at, radius);
        KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.4f, 1.6f);
        Push.blast(level, at, radius, LooseHits.BREAKER * 0.5, player);
        for (LivingEntity near : Procs.near(player, at, radius, e -> true)) {
            Combat.api().damage(Procs.hit(player, near, Passive.FLUSH, DamageEvent.Kind.AREA, ItemTuning.FLUSH_DAMAGE * Passive.FLUSH.strength(copies))
                    .knockback(KitTargeting.away(player, near).scale(0.7).add(0, 0.25, 0)).noCrit().hitStop(0).proc(0.5, 1));
        }
    }

    /** Follow-Through: every third swing goes on ahead of the blade. */
    private static void swung(ServerPlayer player) {
        State s = ItemServer.state(player);
        int copies = s == null ? 0 : s.counts[Passive.FOLLOW_THROUGH.ordinal()];
        if (copies == 0 || ++s.swings < ItemTuning.FOLLOW_EVERY) return;
        s.swings = 0;
        ServerLevel level = player.serverLevel();
        Vec3 from = player.position().add(0, 1.0, 0), way = KitTargeting.horizontalLook(player).normalize();
        ProcFeed.show(player, Passive.FOLLOW_THROUGH);
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f, 0.7f);
        ItemFx.crescent(level, from, from.add(way.scale(1.5 + ItemTuning.FOLLOW_LENGTH)), ItemTuning.FOLLOW_WIDTH);
        List<LivingEntity> struck = new ArrayList<>();
        // It runs out over a few ticks, and hits each enemy once as it passes.
        DelayedHits.repeat(1, (int) ItemTuning.FOLLOW_LENGTH, i -> {
            if (!player.isAlive() || player.level() != level) return false;
            Vec3 at = from.add(way.scale(1.5 + i));
            for (LivingEntity near : Procs.near(player, at, ItemTuning.FOLLOW_WIDTH, e -> !struck.contains(e))) {
                struck.add(near);
                Combat.api().damage(Procs.hit(player, near, Passive.FOLLOW_THROUGH, DamageEvent.Kind.MELEE, ItemTuning.FOLLOW_DAMAGE * Passive.FOLLOW_THROUGH.strength(copies))
                        .knockback(way.scale(0.4).add(0, 0.1, 0)).hitStop(0).proc(0.5, 1));
            }
            return true;
        });
    }

    /** Terminal Velocity: how many times as hard a landing of theirs hits. */
    static double landing(State s) {
        int copies = s.counts[Passive.TERMINAL_VELOCITY.ordinal()];
        return copies == 0 ? 1 : ItemTuning.TERMINAL_DAMAGE + (Passive.TERMINAL_VELOCITY.strength(copies) - 1);
    }

    /** And how many times as far it reaches. */
    static double landingReach(State s) {
        return s.counts[Passive.TERMINAL_VELOCITY.ordinal()] > 0 ? ItemTuning.TERMINAL_REACH : 1;
    }

    /** A landing of theirs felled somebody: up again, with the double jump back. */
    static void launch(ServerPlayer player, State s) {
        if (s.counts[Passive.TERMINAL_VELOCITY.ordinal()] == 0) return;
        ProcFeed.show(player, Passive.TERMINAL_VELOCITY);
        Vec3 now = player.getDeltaMovement();
        player.setDeltaMovement(now.x, ItemTuning.TERMINAL_LAUNCH, now.z);
        player.hurtMarked = true;
        player.resetFallDistance();
        KitModule.refillAirJumps(player);
        ItemFx.column(player.serverLevel(), player.position());
        KitFx.sound(player, SoundEvents.WIND_CHARGE_BURST.value(), 0.8f, 0.8f);
    }

    /** Under Load and Package Manager. */
    static void tick(ServerPlayer player, State s) {
        int under = s.counts[Passive.UNDER_LOAD.ordinal()];
        if (under > 0 && ItemServer.now(player) % 5 == 0 || under == 0 && s.load > 0) {
            int near = under == 0 ? 0 : Math.min(ItemTuning.LOAD_MOST, Procs.near(player, player.position().add(0, 0.9, 0), ItemTuning.LOAD_RANGE, e -> true).size());
            if (near != s.load) {
                s.load = near;
                Passive.UNDER_LOAD.setBoost(player, near * ItemTuning.LOAD_DAMAGE * Passive.UNDER_LOAD.strength(under), 0);
                if (near > 0) ItemFx.load(player, near);
            }
            if (near > 0) ProcFeed.show(player, Passive.UNDER_LOAD);
        }

        int kinds = 0;
        for (int count : s.counts) if (count > 0) kinds++;
        // The first look, after a new start or coming back: what they have already is not new.
        if (s.kindsMost < 0) s.kindsMost = kinds;
        if (kinds > s.kindsMost) {
            int before = s.kindsMost;
            s.kindsMost = kinds;
            int managers = s.counts[Passive.PACKAGE_MANAGER.ordinal()];
            if (managers > 0 && kinds / ItemTuning.PACKAGE_EVERY > before / ItemTuning.PACKAGE_EVERY) deliver(player, s, managers);
        }
    }

    /** A free copy of a Common they carry, one for each manager. */
    private static void deliver(ServerPlayer player, State s, int managers) {
        List<Passive> commons = new ArrayList<>();
        for (Passive passive : Passive.values()) if (passive.tier == Tier.COMMON && s.counts[passive.ordinal()] > 0) commons.add(passive);
        if (commons.isEmpty()) return;
        for (int i = 0; i < managers; i++) {
            ItemStack parcel = new ItemStack(ItemModule.item(commons.get(player.getRandom().nextInt(commons.size()))));
            if (!player.getInventory().add(parcel)) player.drop(parcel, false);
        }
        ProcFeed.show(player, Passive.PACKAGE_MANAGER);
        KitFx.sound(player, SoundEvents.BUNDLE_DROP_CONTENTS, 0.9f, 1.2f);
        ItemFx.parcel(player);
    }
}
