package com.killclaude.items;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.HitTag;
import com.killclaude.combat.Luck;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.combat.status.Status;
import com.killclaude.combat.status.Statuses;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.items.fx.ItemFx;
import com.killclaude.items.ItemServer.State;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The items that builds are made of (docs/COMBAT_AND_ITEMS.md §3a): what a hit, a crit or a kill sets off, by chance or always.
 * They set each other off as well, as in Risk of Rain 2: an item's hit can start every other item, but none that had a part in
 * what led to it ({@link DamageEvent#chain}), and the pipeline ends a chain at {@link DamageEvent#MAX_PROC_DEPTH}. Every chance
 * goes through {@link Luck}. All of it happens after the hit has landed, and goes by what it was as it struck.
 */
final class Procs {
    private Procs() {}

    /** Once the hit has landed. */
    static void onHit(TriggerContext ctx) {
        if (!(ctx.owner() instanceof ServerPlayer player) || ctx.damage() == null || ctx.other() == null) return;
        State s = ItemServer.state(player);
        DamageEvent hit = ctx.damage();
        if (s == null || hit.kind == DamageEvent.Kind.STATUS || !(hit.procCoefficient > 0)) return;
        LivingEntity target = ctx.other();
        ProcFeed.about(player, target);
        Wave.landed(player, s, target, hit);
        Wave2.landed(player, s, target, hit);

        int leak = s.counts[Passive.MEMORY_LEAK.ordinal()];
        if (leak > 0 && Luck.roll(player, ItemTuning.LEAK_CHANCE * Passive.MEMORY_LEAK.strength(leak) * hit.procCoefficient)) {
            Statuses.bleed(player, target, Passive.MEMORY_LEAK.source, ItemTuning.BLEED_PER_SECOND, ItemTuning.BLEED_SECONDS, 1);
            ProcFeed.show(player, Passive.MEMORY_LEAK);
            ItemFx.spot(player, Passive.MEMORY_LEAK);
        }
        if (starts(player, s, Passive.CHAIN_OF_THOUGHT, ItemTuning.THOUGHT_CHANCE, hit)) {
            ItemFx.boltFrom(player, Passive.CHAIN_OF_THOUGHT, target, false);
            lightning(player, s, target, hit.struck * ItemTuning.THOUGHT_SHARE * Passive.CHAIN_OF_THOUGHT.strength(s.counts[Passive.CHAIN_OF_THOUGHT.ordinal()]),
                    ItemTuning.THOUGHT_JUMPS, hit, 0.5, ItemTuning.THOUGHT_RANGE, (next, damage) -> hit(player, next, Passive.CHAIN_OF_THOUGHT, DamageEvent.Kind.RANGED, damage));
        }
        bands(player, s, target, hit);
        int blast = s.counts[Passive.BLAST_RADIUS.ordinal()];
        if (blast > 0) {
            ProcFeed.show(player, Passive.BLAST_RADIUS);
            blast(player, target, hit.struck * ItemTuning.BLAST_SHARE * Passive.BLAST_RADIUS.strength(blast), hit);
        }
        if (starts(player, s, Passive.WEBHOOK, ItemTuning.WEBHOOK_CHANCE, hit)) {
            double yaw = Math.toRadians(player.getYRot());
            Vec3 back = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw)), from = player.position().add(back.scale(0.4)).add(0, 1.6, 0);
            double damage = hit.struck * ItemTuning.WEBHOOK_SHARE * Passive.WEBHOOK.strength(s.counts[Passive.WEBHOOK.ordinal()]) * boltStrength(s);
            int bolts = bolts(s);
            ProcFeed.show(player, Passive.FAN_OUT);
            Vec3 side = new Vec3(back.z, 0, -back.x);
            for (int i = 0; i < bolts; i++) {
                // With Fan-Out they rise one after the other and spread, or three would look like one.
                Vec3 push = back.scale(0.25).add(0, 0.7, 0).add(side.scale(0.35 * (i - (bolts - 1) / 2.0)));
                Runnable launch = () -> {
                    if (!player.isAlive()) return;
                    KitFx.sound(player, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.35f, 1.7f);
                    ItemFx.spot(player, launcher(s), bolts > 1);
                    seek(player, target, from, push, Passive.WEBHOOK, damage, hit);
                };
                if (i == 0) launch.run();
                else DelayedHits.later(i * ItemTuning.FAN_DELAY, launch);
            }
        }
    }

    static void onCrit(TriggerContext ctx) {
        if (!(ctx.owner() instanceof ServerPlayer player) || ctx.other() == null) return;
        State s = ItemServer.state(player);
        if (s == null) return;
        ProcFeed.show(player, Passive.CRITICAL_PATH);
        // A fast gun crits many times a second: the starburst only a few.
        if (s.counts[Passive.CRITICAL_PATH.ordinal()] > 0 && ItemServer.now(player) >= s.critFxAt) {
            s.critFxAt = ItemServer.now(player) + 5;
            ItemFx.crit(player.serverLevel(), ctx.other());
            ItemFx.spot(player, Passive.CRITICAL_PATH, true);
            KitFx.sound(player.serverLevel(), ctx.other().getBoundingBox().getCenter(), SoundEvents.TRIDENT_HIT, 0.8f, 1.9f);
        }
        Wave.crit(player, s);
        int segfault = s.counts[Passive.SEGFAULT.ordinal()];
        if (segfault > 0) {
            ProcFeed.show(player, Passive.SEGFAULT);
            Statuses.bleed(player, ctx.other(), Passive.SEGFAULT.source, ItemTuning.BLEED_PER_SECOND * Passive.SEGFAULT.strength(segfault), ItemTuning.BLEED_SECONDS, 1);
        }
        int feedback = s.counts[Passive.POSITIVE_FEEDBACK.ordinal()];
        if (feedback > 0) {
            s.feedbackTicks = ItemTuning.FEEDBACK_TICKS;
            ProcFeed.show(player, Passive.POSITIVE_FEEDBACK);
            if (s.feedback < ItemTuning.FEEDBACK_MOST) {
                s.feedback++;
                Passive.POSITIVE_FEEDBACK.setFeedback(player, feedback, s.feedback);
                KitFx.sound(player, SoundEvents.NOTE_BLOCK_BIT.value(), 0.4f, 1f + 0.25f * s.feedback);
                ItemFx.ownSign(player, Passive.POSITIVE_FEEDBACK, hands(player), hands(player), 1, -1, s.feedback);
            }
        }
    }

    static void onKill(ServerPlayer player, LivingEntity fallen, DamageEvent hit) {
        State s = ItemServer.state(player);
        if (s == null) return;
        ServerLevel level = player.serverLevel();
        Vec3 at = fallen.getBoundingBox().getCenter();
        Wave.killed(player, s, fallen, hit);
        Wave2.killed(player, s, fallen);

        int segfault = s.counts[Passive.SEGFAULT.ordinal()];
        // The crit that fells them is a wound too, though nobody bleeds who has fallen.
        int bleeds = Math.min(Statuses.bleeds(fallen) + (hit.crit ? 1 : 0), ItemTuning.SEGFAULT_MOST);
        if (segfault > 0 && bleeds > 0) {
            ProcFeed.show(player, Passive.SEGFAULT);
            ItemFx.bloodBurst(level, at, ItemTuning.SEGFAULT_RADIUS);
            KitFx.sound(level, at, SoundEvents.SLIME_SQUISH, 0.9f, 0.7f);
            for (LivingEntity near : near(player, at, ItemTuning.SEGFAULT_RADIUS, e -> e != fallen)) {
                ItemFx.bloodLink(level, at, near);
                Statuses.bleed(player, near, Passive.SEGFAULT.source, ItemTuning.BLEED_PER_SECOND * Passive.SEGFAULT.strength(segfault), ItemTuning.BLEED_SECONDS, bleeds);
            }
        }
        int burnRate = s.counts[Passive.BURN_RATE.ordinal()];
        if (burnRate > 0) {
            ProcFeed.show(player, Passive.BURN_RATE);
            ItemFx.sign(level, Passive.BURN_RATE, at, at, ItemTuning.BURN_RATE_RADIUS, 1, -1, 0);
            ItemFx.spot(player, Passive.BURN_RATE);
            KitFx.sound(level, at, SoundEvents.FIRECHARGE_USE, 0.4f, 1.3f);
            for (LivingEntity near : near(player, at, ItemTuning.BURN_RATE_RADIUS, e -> e != fallen)) {
                Statuses.burn(player, near, Passive.BURN_RATE.source, ItemTuning.BURN_RATE_PER_SECOND * Passive.BURN_RATE.strength(burnRate), ItemTuning.BURN_RATE_SECONDS);
            }
        }
        int orphans = s.counts[Passive.ORPHAN_PROCESS.ordinal()];
        if (orphans > 0) {
            ProcFeed.show(player, Passive.ORPHAN_PROCESS);
            ProcFeed.show(player, Passive.FAN_OUT);
            KitFx.sound(level, at, SoundEvents.ILLUSIONER_CAST_SPELL, 0.5f, 1.7f);
            ItemFx.orphans(level, at);
            double turn = player.getRandom().nextDouble() * Math.PI * 2;
            for (int i = 0, n = ItemTuning.ORPHANS * bolts(s); i < n; i++) {
                double a = turn + i * Math.PI * 2 / n;
                seek(player, null, at, new Vec3(Math.cos(a) * 0.45, 0.55, Math.sin(a) * 0.45), Passive.ORPHAN_PROCESS,
                        ItemTuning.ORPHAN_DAMAGE * Passive.ORPHAN_PROCESS.strength(orphans) * boltStrength(s), null);
            }
        }
    }

    /** Bug Report: what an enemy with several effects on it takes more. Whoever left them there doesn't matter. */
    static void report(ServerPlayer player, LivingEntity enemy, DamageEvent hit) {
        State s = ItemServer.state(player);
        int copies = s == null ? 0 : s.counts[Passive.BUG_REPORT.ordinal()];
        if (copies == 0 || Statuses.kinds(enemy) < ItemTuning.REPORT_EFFECTS) return;
        hit.amount *= 1 + Passive.BUG_REPORT.strength(copies) * ItemTuning.REPORT_BONUS;
        Vec3 middle = enemy.getBoundingBox().getCenter();
        ItemFx.ownSign(player, Passive.BUG_REPORT, middle, middle, 1, enemy.getId(), 0);
        ProcFeed.show(player, Passive.BUG_REPORT);
    }

    /** Whether they carry anything that leaves an effect: without one the Bug Report has nothing to report. */
    static boolean leavesEffects(ServerPlayer player) {
        for (Passive passive : List.of(Passive.MEMORY_LEAK, Passive.SEGFAULT, Passive.BURN_RATE, Passive.STACK_TRACE, Passive.WARM_BOOT_BAND, Passive.COLD_BOOT_BAND, Passive.OVERHEAT, Passive.STATIC_CHARGE, Passive.FROST_BYTE)) {
            if (ItemServer.count(player, passive) > 0) return true;
        }
        return player.getInventory().contains(stack -> WeaponLoot.tags(stack).contains(BuildTag.EFFECT));
    }

    static void tick(ServerPlayer player, State s) {
        if (s.feedbackTicks > 0 && --s.feedbackTicks == 0) {
            s.feedback = 0;
            Passive.POSITIVE_FEEDBACK.setFeedback(player, 0, 0);
        }
    }

    /** The worn model that missiles leave from: Fan-Out's pod takes over from the Webhook's own. */
    static Passive launcher(@Nullable State s) {
        return bolts(s) > 1 ? Passive.FAN_OUT : Passive.WEBHOOK;
    }

    /** How many bolts fly where one would: the Webhook's, Autocomplete's and each orphan's. */
    static int bolts(@Nullable State s) {
        return s != null && s.counts[Passive.FAN_OUT.ordinal()] > 0 ? ItemTuning.FAN_BOLTS : 1;
    }

    /** What more copies of Fan-Out make of each of them. */
    static double boltStrength(@Nullable State s) {
        int copies = s == null ? 0 : s.counts[Passive.FAN_OUT.ordinal()];
        return copies == 0 ? 1 : 1 + (Passive.FAN_OUT.strength(copies) - 1) * ItemTuning.FAN_PER_COPY;
    }

    /** One big hit, whoever or whatever did it, sets off both bands. Then each rests. */
    private static void bands(ServerPlayer player, State s, LivingEntity target, DamageEvent hit) {
        if (hit.struck < ItemTuning.BAND_HIT) return;
        int warm = s.counts[Passive.WARM_BOOT_BAND.ordinal()], cold = s.counts[Passive.COLD_BOOT_BAND.ordinal()], now = ItemServer.now(player);
        ServerLevel level = player.serverLevel();
        if (warm > 0 && now >= s.warmReadyAt) {
            s.warmReadyAt = now + ItemTuning.BAND_COOLDOWN;
            ProcFeed.show(player, Passive.WARM_BOOT_BAND);
            ItemFx.spot(player, Passive.WARM_BOOT_BAND);
            Vec3 at = target.getBoundingBox().getCenter();
            double each = hit.struck * ItemTuning.WARM_SHARE * Passive.WARM_BOOT_BAND.strength(warm) / ItemTuning.WARM_SECONDS;
            KitFx.sound(level, at, SoundEvents.BLAZE_SHOOT, 0.7f, 0.8f);
            ItemFx.fireRing(level, at, ItemTuning.WARM_RADIUS);
            // Its own fire: another one that burns already would keep its own strength (Statuses).
            for (LivingEntity near : near(player, at, ItemTuning.WARM_RADIUS, e -> true)) {
                near.igniteForTicks(ItemTuning.WARM_SECONDS * 20);
                DelayedHits.repeat(20, ItemTuning.WARM_SECONDS, i -> {
                    if (!near.isAlive() || near.isRemoved()) return false;
                    Combat.api().damage(hit(player, near, Passive.WARM_BOOT_BAND, DamageEvent.Kind.STATUS, each).exact().tag(HitTag.OVER_TIME).noCrit().hitStop(0).after(hit, 0));
                    return true;
                });
            }
        }
        if (cold > 0 && now >= s.coldReadyAt) {
            s.coldReadyAt = now + ItemTuning.BAND_COOLDOWN;
            ProcFeed.show(player, Passive.COLD_BOOT_BAND);
            ItemFx.spot(player, Passive.COLD_BOOT_BAND);
            double damage = hit.struck * ItemTuning.COLD_SHARE * Passive.COLD_BOOT_BAND.strength(cold);
            DelayedHits.later(3, () -> {
                if (!player.isAlive() || !target.isAlive() || target.level() != level) return;
                Vec3 at = target.getBoundingBox().getCenter();
                ItemFx.bandFrost(level, target.position(), target.getBbWidth() / 2 + 0.9);
                KitFx.sound(level, at, SoundEvents.GLASS_BREAK, 0.8f, 0.7f);
                Statuses.slow(player, target, ItemTuning.COLD_SLOW, ItemTuning.COLD_TICKS);
                // Two chills of the five that freeze (docs/COMBAT_AND_ITEMS.md §3f).
                Statuses.chill(player, target, 2);
                Combat.api().damage(hit(player, target, Passive.COLD_BOOT_BAND, DamageEvent.Kind.AREA, damage).exact().noCrit().hitStop(0).after(hit, 0.5));
            });
        }
    }

    /** Blast Radius: every hit goes off, a moment later, on everyone near and on who was hit. It starts nothing itself. */
    private static void blast(ServerPlayer player, LivingEntity target, double damage, DamageEvent cause) {
        ServerLevel level = player.serverLevel();
        Vec3 at = target.getBoundingBox().getCenter();
        DelayedHits.later(1, () -> {
            if (!player.isAlive() || player.level() != level) return;
            KitFx.particles(level, ParticleTypes.POOF, at, 3, 0.3, 0.05);
            KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.18f, 1.7f);
            // The shockwave shows how far it reached. With a fast gun, a few a second: every bullet's own would be a wall of them.
            State s = ItemServer.state(player);
            int now = ItemServer.now(player);
            if (s != null && now >= s.blastRingAt) {
                s.blastRingAt = now + ItemTuning.BLAST_RING_EVERY;
                ItemFx.blast(level, at, Wave.reach(player, ItemTuning.BLAST_RADIUS), damage / 40);
                ItemFx.spot(player, Passive.BLAST_RADIUS, true);
                Wave.payloadFx(player, at, Wave.reach(player, ItemTuning.BLAST_RADIUS));
            }
            for (LivingEntity near : near(player, at, Wave.reach(player, ItemTuning.BLAST_RADIUS), e -> true)) {
                Combat.api().damage(hit(player, near, Passive.BLAST_RADIUS, DamageEvent.Kind.AREA, damage).exact().noCrit().hitStop(0).after(cause, 0));
            }
        });
    }

    // ---- What they share ---------------------------------------------------------------------

    /** In front of the chest, where the one who plays sees it without looking down. */
    static Vec3 hands(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        return player.getEyePosition().add(look.x * 1.2, -0.45, look.z * 1.2);
    }

    /** Whether this hit starts it. Nothing is started by a hit it had a part in. */
    private static boolean starts(ServerPlayer player, State s, Passive passive, double chance, DamageEvent hit) {
        if (s.counts[passive.ordinal()] == 0 || hit.cameFrom(passive.source) || !Luck.roll(player, chance * hit.procCoefficient)) return false;
        ProcFeed.show(player, passive);
        return true;
    }

    /** A hit an item makes: it says so, and what sort it is. */
    static DamageEvent hit(ServerPlayer player, LivingEntity target, Passive passive, DamageEvent.Kind kind, double amount) {
        DamageEvent hit = DamageEvent.of(player, target, passive.source, kind, amount).tag(HitTag.ITEM);
        hit.tags.addAll(passive.hitTags());
        return hit;
    }

    static List<LivingEntity> near(ServerPlayer player, Vec3 at, double radius, Predicate<LivingEntity> fits) {
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius), e -> KitTargeting.isValidTarget(player, e) && fits.test(e)
                && e.getBoundingBox().getCenter().distanceTo(at) - e.getBbWidth() / 2 <= radius);
    }

    private static @Nullable LivingEntity nearest(ServerPlayer player, Vec3 at, double radius, Predicate<LivingEntity> fits) {
        return near(player, at, radius, fits).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(at))).orElse(null);
    }

    /**
     * Lightning, Chain of Thought's and a shocked enemy's: from one enemy to the next it can see, a moment apart. The Load
     * Balancer sends it further, and harder with each jump.
     *
     * @param jumps       how many enemies after the first
     * @param coefficient at what share of their chance its hits start other items
     * @param make        the hit on one of them, of a given size
     */
    static void lightning(ServerPlayer player, State s, LivingEntity first, double share, int jumps, DamageEvent cause, double coefficient, double range,
            java.util.function.BiFunction<LivingEntity, Double, DamageEvent> make) {
        ServerLevel level = player.serverLevel();
        Set<LivingEntity> been = new HashSet<>(Set.of(first));
        LivingEntity[] last = {first};
        double growth = Wave.jumpGrowth(s);
        if (growth > 1) ProcFeed.show(player, Passive.LOAD_BALANCER);
        DelayedHits.repeat(ItemTuning.THOUGHT_DELAY, jumps + Wave.moreJumps(s), i -> {
            if (!player.isAlive() || player.level() != level) return false;
            double damage = share * Math.pow(growth, i);
            Vec3 from = last[0].getBoundingBox().getCenter();
            LivingEntity next = nearest(player, from, range, e -> !been.contains(e) && last[0].hasLineOfSight(e));
            if (next == null) return false;
            been.add(next);
            DamageEvent jump = make.apply(next, damage);
            // What a shocked enemy passes on looks its own way.
            if (growth > 1) {
                ItemFx.balancedBolt(level, last[0], next, i);
                if (i == 0) ItemFx.spot(player, Passive.LOAD_BALANCER);
            } else if (jump.sourceId.equals(Wave.SHOCK)) ItemFx.zap(level, last[0], next);
            else ItemFx.bolt(level, last[0], next);
            last[0] = next;
            KitFx.sound(level, from, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.7f, 1.6f + 0.15f * i);
            Combat.api().damage(jump.exact().noCrit().hitStop(0).after(cause, coefficient));
            return true;
        });
    }

    /**
     * A bolt that rises first and then turns after an enemy, and after the next one if that falls. It flies through walls: a proc
     * that hits a doorframe would only look broken.
     *
     * @param wanted whom it is meant for, or null for whoever is nearest
     * @param cause  the hit it is a share of, or null for a bolt with a size of its own
     */
    private static void seek(ServerPlayer player, @Nullable LivingEntity wanted, Vec3 from, Vec3 push, Passive passive, double damage, @Nullable DamageEvent cause) {
        seek(player, wanted, from, push, passive, damage, cause, Wave.callbacks(ItemServer.state(player)));
    }

    /** @param again how many more enemies it goes on to, each time it defeats the one it hit: Callback */
    private static void seek(ServerPlayer player, @Nullable LivingEntity wanted, Vec3 from, Vec3 push, Passive passive, double damage, @Nullable DamageEvent cause, int again) {
        ServerLevel level = player.serverLevel();
        LivingEntity[] after = {wanted};
        Vec3[] at = {from}, way = {push};
        int missile = ItemFx.newMissile();
        // Orphan Process is a Legendary, and so is a salvo of Fan-Out's.
        boolean heavy = passive == Passive.ORPHAN_PROCESS || bolts(ItemServer.state(player)) > 1;
        Passive model = passive == Passive.WEBHOOK ? launcher(ItemServer.state(player)) : passive;
        DelayedHits.repeat(1, ItemTuning.SEEK_TICKS, i -> {
            if (!player.isAlive() || player.level() != level) return false;
            if (after[0] == null || !after[0].isAlive() || after[0].level() != level) after[0] = nearest(player, at[0], ItemTuning.SEEK_RANGE, e -> true);
            boolean turning = i >= ItemTuning.SEEK_RISES;
            if (after[0] != null && turning) {
                Vec3 to = after[0].getBoundingBox().getCenter().subtract(at[0]);
                double speed = Math.min(ItemTuning.SEEK_SPEED, way[0].length() + 0.12), sharp = Math.min(1, 0.25 + 0.05 * (i - ItemTuning.SEEK_RISES));
                if (to.length() <= speed + after[0].getBbWidth() / 2) {
                    ItemFx.missile(level, missile, at[0], at[0].add(to), heavy, player, model);
                    ItemFx.missileHit(level, missile, at[0].add(to), heavy);
                    KitFx.sound(level, at[0], SoundEvents.AMETHYST_CLUSTER_BREAK, 0.6f, 1.3f);
                    DamageEvent bolt = hit(player, after[0], passive, DamageEvent.Kind.RANGED, damage).knockback(way[0].multiply(1, 0, 1).scale(0.2)).noCrit().hitStop(0);
                    boolean felled = Combat.api().damage(cause == null ? bolt.proc(0.5, 1) : bolt.exact().after(cause, 0.5)).killed();
                    if (felled && again > 0) {
                        ProcFeed.show(player, Passive.RETURN_CALL);
                        Vec3 on = way[0].normalize().scale(0.3).add(0, 0.35, 0);
                        ItemFx.turn(level, at[0].add(to), on);
                        seek(player, null, at[0].add(to), on, passive, damage, cause, again - 1);
                    }
                    return false;
                }
                way[0] = way[0].normalize().lerp(to.normalize(), sharp).normalize().scale(speed);
            } else {
                way[0] = way[0].scale(0.85);
            }
            Vec3 next = at[0].add(way[0]);
            ItemFx.missile(level, missile, at[0], next, heavy, player, model);
            at[0] = next;
            return true;
        });
    }
}
