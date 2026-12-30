package com.killclaude.items;

import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.enemy.KcEnemyProjectile;
import com.killclaude.items.ItemServer.State;
import com.killclaude.physics.Push;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The passives that answer a hit: Rounding Ring, Grace Period, Firewall Bracelet, Backoff Anklet, Circuit Breaker, Failover Necklace (docs/m2b/items.md). */
final class Defences {
    private Defences() {}

    /** Makes a hit smaller. Before anything that counts what was taken. */
    static void soften(ServerPlayer player, State s, DamageEvent hit) {
        int firewall = s.counts[Passive.FIREWALL_BRACELET.ordinal()];
        if (firewall > 0 && hit.direct instanceof KcEnemyProjectile) {
            hit.amount *= 1 - Passive.FIREWALL_BRACELET.strength(firewall) * ItemTuning.FIREWALL_CUT;
            ProcFeed.show(player, Passive.FIREWALL_BRACELET);
        }
        int grace = s.counts[Passive.GRACE_PERIOD.ordinal()];
        if (grace > 0 && ItemServer.now(player) - s.lastHurt >= ItemTuning.GRACE_TICKS) {
            hit.amount *= 1 - Passive.GRACE_PERIOD.strength(grace) * ItemTuning.GRACE_CUT;
            ProcFeed.show(player, Passive.GRACE_PERIOD);
        }
        int anklet = s.counts[Passive.BACKOFF_ANKLET.ordinal()];
        if (anklet > 0) {
            if (ItemServer.now(player) - s.lastHurt > ItemTuning.BACKOFF_MEMORY_TICKS) s.backoff = 0;
            hit.amount *= Math.pow(1 - Passive.BACKOFF_ANKLET.strength(anklet) * ItemTuning.BACKOFF_CUT, s.backoff);
            if (s.backoff < ItemTuning.BACKOFF_HITS) s.backoff++;
            // From when it can't get any better: before that every hit would be noise.
            if (s.backoff == ItemTuning.BACKOFF_HITS) ProcFeed.show(player, Passive.BACKOFF_ANKLET);
        }
    }

    /** Rounding Ring: off what is left after everything else, but never all of it. */
    static void round(ServerPlayer player, State s, DamageEvent hit) {
        int rings = s.counts[Passive.ROUNDING_RING.ordinal()];
        if (rings == 0 || hit.amount <= ItemTuning.ROUNDING_LEAST) return;
        hit.amount = Math.max(ItemTuning.ROUNDING_LEAST, hit.amount - Passive.ROUNDING_RING.strength(rings) * ItemTuning.ROUNDING_HP);
        ProcFeed.show(player, Passive.ROUNDING_RING);
    }

    /** What a hit sets off, once its size is known. */
    static void answer(ServerPlayer player, State s, DamageEvent hit) {
        int now = ItemServer.now(player);
        if (!(hit.amount > 0) || now < s.sparedUntil) return;
        int breaker = s.counts[Passive.CIRCUIT_BREAKER.ordinal()];
        if (breaker > 0 && now >= s.breakerReadyAt) {
            s.breakerReadyAt = now + (int) Math.round(ItemTuning.BREAKER_COOLDOWN / Passive.CIRCUIT_BREAKER.strength(breaker));
            s.breakerWaits = true;
            ProcFeed.show(player, Passive.CIRCUIT_BREAKER);
            // Not in the middle of the hit that caused it.
            DelayedHits.later(1, () -> trip(player));
        }
        int failover = s.counts[Passive.FAILOVER_NECKLACE.ordinal()];
        if (failover > 0 && now >= s.failoverReadyAt && player.getHealth() + player.getAbsorptionAmount() - hit.amount <= ItemTuning.FAILOVER_BELOW) {
            s.failoverReadyAt = now + ItemTuning.FAILOVER_COOLDOWN;
            s.failoverWaits = true;
            s.shieldTicks = ItemTuning.FAILOVER_TICKS;
            shield(player, player.getAbsorptionAmount() + Passive.FAILOVER_NECKLACE.strength(failover) * ItemTuning.FAILOVER_HP);
            ProcFeed.show(player, Passive.FAILOVER_NECKLACE);
            ring(player, 1.2);
            KitFx.sound(player, SoundEvents.BEACON_POWER_SELECT, 0.7f, 1.6f);
        }
    }

    /** Throws back whoever is near and wipes out their shots. */
    private static void trip(ServerPlayer player) {
        if (!player.isAlive() || player.isRemoved()) return;
        ServerLevel level = player.serverLevel();
        Vec3 at = player.position().add(0, 0.9, 0);
        double r = Wave.reach(player, ItemTuning.BREAKER_RADIUS);
        ring(player, r);
        Wave.payloadFx(player, at, r);
        KitFx.sound(player, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.4f, 1.8f);
        for (Entity shot : level.getEntities((Entity) null, new AABB(at, at).inflate(r), e -> e instanceof KcEnemyProjectile && e.isAlive())) {
            if (shot.position().distanceTo(at) > r) continue;
            KitFx.particles(level, KitFx.TEAL_SMALL, shot.position(), 3, 0.1, 0);
            shot.discard();
        }
        Push.blast(level, at, r, LooseHits.BREAKER, player);
        for (LivingEntity near : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(r), e -> KitTargeting.isValidTarget(player, e))) {
            if (near.getBoundingBox().getCenter().distanceTo(at) - near.getBbWidth() / 2 > r) continue;
            boolean light = near instanceof KcEnemy enemy && enemy.isLaunchable();
            Combat.api().damage(Procs.hit(player, near, Passive.CIRCUIT_BREAKER, DamageEvent.Kind.AREA, ItemTuning.BREAKER_DAMAGE)
                    .knockback(KitTargeting.away(player, near).scale(light ? ItemTuning.BREAKER_THROW : ItemTuning.BREAKER_NUDGE).add(0, light ? 0.35 : 0, 0)).noCrit().proc(0.5, 1));
        }
    }

    static void tick(ServerPlayer player, State s) {
        if (s.shieldTicks > 0 && (--s.shieldTicks == 0 || player.getAbsorptionAmount() <= 0)) {
            s.shieldTicks = 0;
            shield(player, 0);
        }
        int now = ItemServer.now(player);
        // A sound when each is ready again, so that you know without looking.
        if (s.breakerWaits && now >= s.breakerReadyAt) {
            s.breakerWaits = false;
            if (s.counts[Passive.CIRCUIT_BREAKER.ordinal()] > 0) KitFx.sound(player, SoundEvents.LEVER_CLICK, 0.6f, 1.4f);
        }
        if (s.failoverWaits && now >= s.failoverReadyAt) {
            s.failoverWaits = false;
            if (s.counts[Passive.FAILOVER_NECKLACE.ordinal()] > 0) KitFx.sound(player, SoundEvents.BEACON_AMBIENT, 0.8f, 2f);
        }
    }

    static void roomCleared(ServerPlayer player) {
        State s = ItemServer.state(player);
        if (s != null) s.failoverReadyAt = Integer.MIN_VALUE;
    }

    /** The extra hearts, shown and used up as vanilla's golden ones. Vanilla allows none without the attribute. */
    static void shield(ServerPlayer player, double hp) {
        AttributeInstance most = player.getAttribute(Attributes.MAX_ABSORPTION);
        if (most == null) return;
        if (hp > 0) {
            most.addOrUpdateTransientModifier(new AttributeModifier(Passive.FAILOVER_NECKLACE.source, hp, AttributeModifier.Operation.ADD_VALUE));
            player.setAbsorptionAmount((float) hp);
        } else if (most.removeModifier(Passive.FAILOVER_NECKLACE.source)) {
            // What Cache Hit gave stays.
            player.setAbsorptionAmount((float) Math.min(player.getAbsorptionAmount(), most.getValue()));
        }
    }

    private static void ring(ServerPlayer player, double radius) {
        ProcFx.ring(player.serverLevel(), player.position().add(0, 0.4, 0), radius);
        for (int i = 0; i < 32; i++) {
            double a = i * Math.PI / 16;
            KitFx.particles(player.serverLevel(), KitFx.TEAL, player.position().add(Math.cos(a) * radius, 0.4, Math.sin(a) * radius), 1, 0, 0);
        }
    }
}
