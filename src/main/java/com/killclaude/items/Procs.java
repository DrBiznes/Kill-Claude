package com.killclaude.items;

import com.killclaude.combat.Combat;
import com.killclaude.combat.CombatApi.TriggerContext;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.Luck;
import com.killclaude.combat.Stat;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.gun.Signatures;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.combat.status.Statuses;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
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
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The items that builds are made of (docs/COMBAT_AND_ITEMS.md §3a): what a hit, a crit or a kill sets off, by chance or always.
 * They set each other off as well, as in Risk of Rain 2: an item's own hit can start every other item, never itself, and the
 * pipeline ends a chain at {@link DamageEvent#MAX_PROC_DEPTH}. Every chance goes through {@link Luck}.
 */
final class Procs {
    private Procs() {}

    /** After everything that changes the size of the hit. */
    static void onHit(TriggerContext ctx) {
        if (!(ctx.owner() instanceof ServerPlayer player) || ctx.damage() == null || ctx.other() == null) return;
        State s = ItemServer.state(player);
        DamageEvent hit = ctx.damage();
        if (s == null || hit.kind == DamageEvent.Kind.STATUS || !(hit.procCoefficient > 0)) return;
        LivingEntity target = ctx.other();

        int leak = s.counts[Passive.MEMORY_LEAK.ordinal()];
        if (leak > 0 && Luck.roll(player, ItemTuning.LEAK_CHANCE * Passive.MEMORY_LEAK.strength(leak) * hit.procCoefficient)) {
            Statuses.bleed(player, target, Passive.MEMORY_LEAK.source, ItemTuning.BLEED_PER_SECOND, ItemTuning.BLEED_SECONDS, 1);
            ProcFeed.show(player, Passive.MEMORY_LEAK);
        }
        if (starts(player, s, Passive.CHAIN_OF_THOUGHT, ItemTuning.THOUGHT_CHANCE, hit)) {
            chain(player, target, share(player, hit, ItemTuning.THOUGHT_SHARE) * Passive.CHAIN_OF_THOUGHT.strength(s.counts[Passive.CHAIN_OF_THOUGHT.ordinal()]), hit.procDepth + 1);
        }
        bands(player, s, target, hit);
        int blast = s.counts[Passive.BLAST_RADIUS.ordinal()];
        if (blast > 0) {
            ProcFeed.show(player, Passive.BLAST_RADIUS);
            blast(player, target, share(player, hit, ItemTuning.BLAST_SHARE) * Passive.BLAST_RADIUS.strength(blast), hit.procDepth + 1);
        }
        if (starts(player, s, Passive.WEBHOOK, ItemTuning.WEBHOOK_CHANCE, hit)) {
            double yaw = Math.toRadians(player.getYRot());
            Vec3 back = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw)), from = player.position().add(back.scale(0.4)).add(0, 1.6, 0);
            double damage = share(player, hit, ItemTuning.WEBHOOK_SHARE) * Passive.WEBHOOK.strength(s.counts[Passive.WEBHOOK.ordinal()]) * boltStrength(s);
            int depth = hit.procDepth + 1, bolts = bolts(s);
            ProcFeed.show(player, Passive.FAN_OUT);
            Vec3 side = new Vec3(back.z, 0, -back.x);
            for (int i = 0; i < bolts; i++) {
                // With Fan-Out they rise one after the other and spread, or three would look like one.
                Vec3 push = back.scale(0.25).add(0, 0.7, 0).add(side.scale(0.35 * (i - (bolts - 1) / 2.0)));
                Runnable launch = () -> {
                    if (!player.isAlive()) return;
                    KitFx.sound(player, SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.35f, 1.7f);
                    ProcFx.burst(player.serverLevel(), from, 4, 0.12);
                    seek(player, target, from, push, Passive.WEBHOOK, damage, depth);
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
                ProcFx.ownRising(player, hands(player), 3 * s.feedback, 0.25);
            }
        }
    }

    static void onKill(ServerPlayer player, LivingEntity fallen) {
        State s = ItemServer.state(player);
        if (s == null) return;
        ServerLevel level = player.serverLevel();
        Vec3 at = fallen.getBoundingBox().getCenter();

        int bleeds = Math.min(Statuses.bleeds(fallen), ItemTuning.SEGFAULT_MOST), segfault = s.counts[Passive.SEGFAULT.ordinal()];
        if (segfault > 0 && bleeds > 0) {
            ProcFeed.show(player, Passive.SEGFAULT);
            KitFx.particles(level, Statuses.BLOOD, at, 40, 0.8, 0.1);
            KitFx.sound(level, at, SoundEvents.SLIME_SQUISH, 0.9f, 0.7f);
            ProcFx.ring(level, at, ItemTuning.SEGFAULT_RADIUS);
            for (LivingEntity near : near(player, at, ItemTuning.SEGFAULT_RADIUS, e -> e != fallen)) {
                Statuses.bleed(player, near, Passive.SEGFAULT.source, ItemTuning.BLEED_PER_SECOND * Passive.SEGFAULT.strength(segfault), ItemTuning.BLEED_SECONDS, bleeds);
            }
        }
        int burnRate = s.counts[Passive.BURN_RATE.ordinal()];
        if (burnRate > 0) {
            ProcFeed.show(player, Passive.BURN_RATE);
            for (int i = 0; i < 20; i++) {
                double a = i * Math.PI / 10;
                level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 0, Math.cos(a), 0.05, Math.sin(a), 0.2);
            }
            KitFx.sound(level, at, SoundEvents.FIRECHARGE_USE, 0.4f, 1.3f);
            ProcFx.ring(level, at, ItemTuning.BURN_RATE_RADIUS);
            for (LivingEntity near : near(player, at, ItemTuning.BURN_RATE_RADIUS, e -> e != fallen)) {
                Statuses.burn(player, near, Passive.BURN_RATE.source, ItemTuning.BURN_RATE_PER_SECOND * Passive.BURN_RATE.strength(burnRate), ItemTuning.BURN_RATE_SECONDS);
            }
        }
        int orphans = s.counts[Passive.ORPHAN_PROCESS.ordinal()];
        if (orphans > 0) {
            ProcFeed.show(player, Passive.ORPHAN_PROCESS);
            ProcFeed.show(player, Passive.FAN_OUT);
            KitFx.sound(level, at, SoundEvents.ILLUSIONER_CAST_SPELL, 0.5f, 1.7f);
            ProcFx.strike(level, at, 8);
            double turn = player.getRandom().nextDouble() * Math.PI * 2;
            for (int i = 0, n = ItemTuning.ORPHANS * bolts(s); i < n; i++) {
                double a = turn + i * Math.PI * 2 / n;
                seek(player, null, at, new Vec3(Math.cos(a) * 0.45, 0.55, Math.sin(a) * 0.45), Passive.ORPHAN_PROCESS,
                        ItemTuning.ORPHAN_DAMAGE * Passive.ORPHAN_PROCESS.strength(orphans) * boltStrength(s), 1);
            }
        }
    }

    /** Bug Report: what an enemy with several effects on it takes more. Whoever left them there doesn't matter. */
    static void report(ServerPlayer player, LivingEntity enemy, DamageEvent hit, boolean marked) {
        State s = ItemServer.state(player);
        int copies = s == null ? 0 : s.counts[Passive.BUG_REPORT.ordinal()];
        if (copies == 0 || effects(enemy, marked) < ItemTuning.REPORT_EFFECTS) return;
        hit.amount *= 1 + Passive.BUG_REPORT.strength(copies) * ItemTuning.REPORT_BONUS;
        KitFx.particles(player.serverLevel(), ParticleTypes.ENCHANTED_HIT, enemy.getBoundingBox().getCenter(), 3, 0.3, 0.1);
        ProcFx.own(player, enemy.getBoundingBox().getCenter(), 3, 0.15);
        ProcFeed.show(player, Passive.BUG_REPORT);
    }

    private static int effects(LivingEntity enemy, boolean marked) {
        int n = marked ? 1 : 0;
        if (Statuses.bleeds(enemy) > 0) n++;
        if (Statuses.burns(enemy) || Signatures.isBurning(enemy)) n++;
        if (enemy.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) || enemy.getTicksFrozen() > 0) n++;
        return n;
    }

    /** Whether they carry anything that leaves an effect: without one the Bug Report has nothing to report. */
    static boolean leavesEffects(ServerPlayer player) {
        for (Passive passive : List.of(Passive.MEMORY_LEAK, Passive.SEGFAULT, Passive.BURN_RATE, Passive.STACK_TRACE, Passive.WARM_BOOT_BAND, Passive.COLD_BOOT_BAND)) {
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
        if (hit.amount < ItemTuning.BAND_HIT) return;
        int warm = s.counts[Passive.WARM_BOOT_BAND.ordinal()], cold = s.counts[Passive.COLD_BOOT_BAND.ordinal()], now = ItemServer.now(player), depth = hit.procDepth + 1;
        ServerLevel level = player.serverLevel();
        if (warm > 0 && now >= s.warmReadyAt) {
            s.warmReadyAt = now + ItemTuning.BAND_COOLDOWN;
            ProcFeed.show(player, Passive.WARM_BOOT_BAND);
            Vec3 at = target.getBoundingBox().getCenter();
            double each = share(player, hit, ItemTuning.WARM_SHARE) * Passive.WARM_BOOT_BAND.strength(warm) / ItemTuning.WARM_SECONDS;
            KitFx.sound(level, at, SoundEvents.BLAZE_SHOOT, 0.7f, 0.8f);
            ProcFx.ring(level, at, ItemTuning.WARM_RADIUS);
            for (int i = 0; i < 28; i++) {
                double a = i * Math.PI / 14;
                level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 0, Math.cos(a), 0.1, Math.sin(a), 0.32);
            }
            // Its own fire: another one that burns already would keep its own strength (Statuses).
            for (LivingEntity near : near(player, at, ItemTuning.WARM_RADIUS, e -> true)) {
                near.igniteForTicks(ItemTuning.WARM_SECONDS * 20);
                DelayedHits.repeat(20, ItemTuning.WARM_SECONDS, i -> {
                    if (!near.isAlive() || near.isRemoved()) return false;
                    Combat.api().damage(DamageEvent.of(player, near, Passive.WARM_BOOT_BAND.source, DamageEvent.Kind.STATUS, each).noCrit().hitStop(0).proc(0, depth));
                    return true;
                });
            }
        }
        if (cold > 0 && now >= s.coldReadyAt) {
            s.coldReadyAt = now + ItemTuning.BAND_COOLDOWN;
            ProcFeed.show(player, Passive.COLD_BOOT_BAND);
            double damage = share(player, hit, ItemTuning.COLD_SHARE) * Passive.COLD_BOOT_BAND.strength(cold);
            DelayedHits.later(3, () -> {
                if (!player.isAlive() || !target.isAlive() || target.level() != level) return;
                Vec3 at = target.getBoundingBox().getCenter();
                KitFx.particles(level, ParticleTypes.SNOWFLAKE, at, 40, 0.6, 0.15);
                KitFx.particles(level, ParticleTypes.EXPLOSION, at, 1, 0, 0);
                KitFx.sound(level, at, SoundEvents.GLASS_BREAK, 0.8f, 0.7f);
                Statuses.slow(target, ItemTuning.COLD_SLOW, ItemTuning.COLD_TICKS);
                Combat.api().damage(DamageEvent.of(player, target, Passive.COLD_BOOT_BAND.source, DamageEvent.Kind.AREA, damage).noCrit().hitStop(0).proc(0.5, depth));
            });
        }
    }

    /** Blast Radius: every hit goes off, a moment later, on everyone near and on who was hit. It starts nothing itself. */
    private static void blast(ServerPlayer player, LivingEntity target, double damage, int depth) {
        ServerLevel level = player.serverLevel();
        Vec3 at = target.getBoundingBox().getCenter();
        DelayedHits.later(1, () -> {
            if (!player.isAlive() || player.level() != level) return;
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4;
                level.sendParticles(ParticleTypes.SMALL_FLAME, at.x, at.y, at.z, 0, Math.cos(a), 0.05, Math.sin(a), 0.24);
            }
            KitFx.particles(level, ParticleTypes.POOF, at, 3, 0.3, 0.05);
            KitFx.sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 0.18f, 1.7f);
            // The ring shows how far it reached. With a fast gun, a few a second: every bullet's own would be a wall of them.
            State s = ItemServer.state(player);
            int now = ItemServer.now(player);
            if (s != null && now >= s.blastRingAt) {
                s.blastRingAt = now + ItemTuning.BLAST_RING_EVERY;
                ProcFx.ring(level, at, ItemTuning.BLAST_RADIUS);
                ProcFx.burst(level, at, 6, 0.3);
            }
            for (LivingEntity near : near(player, at, ItemTuning.BLAST_RADIUS, e -> true)) {
                Combat.api().damage(DamageEvent.of(player, near, Passive.BLAST_RADIUS.source, DamageEvent.Kind.AREA, damage).noCrit().hitStop(0).proc(0, depth));
            }
        });
    }

    // ---- What they share ---------------------------------------------------------------------

    /** In front of the chest, where the one who plays sees it without looking down. */
    static Vec3 hands(ServerPlayer player) {
        Vec3 look = player.getLookAngle();
        return player.getEyePosition().add(look.x * 1.2, -0.45, look.z * 1.2);
    }

    /** Whether this hit starts it. No item starts itself. */
    private static boolean starts(ServerPlayer player, State s, Passive passive, double chance, DamageEvent hit) {
        if (s.counts[passive.ordinal()] == 0 || hit.sourceId.equals(passive.source) || !Luck.roll(player, chance * hit.procCoefficient)) return false;
        ProcFeed.show(player, passive);
        return true;
    }

    /** A share of a hit, crit and all, as the pipeline wants it: before the player's own damage bonus, which it adds again. */
    private static double share(ServerPlayer player, DamageEvent hit, double share) {
        return hit.amount * share / Math.max(0.01, Combat.api().stats(player).get(Stat.DAMAGE));
    }

    static List<LivingEntity> near(ServerPlayer player, Vec3 at, double radius, Predicate<LivingEntity> fits) {
        return player.serverLevel().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius), e -> KitTargeting.isValidTarget(player, e) && fits.test(e)
                && e.getBoundingBox().getCenter().distanceTo(at) - e.getBbWidth() / 2 <= radius);
    }

    private static @Nullable LivingEntity nearest(ServerPlayer player, Vec3 at, double radius, Predicate<LivingEntity> fits) {
        return near(player, at, radius, fits).stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(at))).orElse(null);
    }

    /** Chain of Thought: from one enemy to the next it can see, a moment apart. */
    private static void chain(ServerPlayer player, LivingEntity first, double damage, int depth) {
        ServerLevel level = player.serverLevel();
        Set<LivingEntity> been = new HashSet<>(Set.of(first));
        LivingEntity[] last = {first};
        DelayedHits.repeat(ItemTuning.THOUGHT_DELAY, ItemTuning.THOUGHT_JUMPS, i -> {
            if (!player.isAlive() || player.level() != level) return false;
            Vec3 from = last[0].getBoundingBox().getCenter();
            LivingEntity next = nearest(player, from, ItemTuning.THOUGHT_RANGE, e -> !been.contains(e) && last[0].hasLineOfSight(e));
            if (next == null) return false;
            been.add(next);
            last[0] = next;
            lightning(level, from, next.getBoundingBox().getCenter());
            KitFx.sound(level, from, SoundEvents.AMETHYST_BLOCK_RESONATE, 0.7f, 1.6f + 0.15f * i);
            Combat.api().damage(DamageEvent.of(player, next, Passive.CHAIN_OF_THOUGHT.source, DamageEvent.Kind.RANGED, damage).noCrit().hitStop(0).proc(0.5, depth));
            return true;
        });
    }

    /** Lightning that leaves a player: it begins clear of their eyes. */
    static void lightningFrom(ServerLevel level, Vec3 body, Vec3 to) {
        Vec3 path = to.subtract(body);
        lightning(level, path.length() > ProcFx.CLEAR_OF_EYES + 0.5 ? body.add(path.normalize().scale(ProcFx.CLEAR_OF_EYES)) : to, to);
    }

    static void lightning(ServerLevel level, Vec3 from, Vec3 to) {
        Vec3 at = from;
        int bends = 4;
        for (int i = 1; i <= bends; i++) {
            Vec3 next = from.lerp(to, i / (double) bends);
            if (i < bends) next = next.add(level.random.nextGaussian() * 0.25, level.random.nextGaussian() * 0.25, level.random.nextGaussian() * 0.25);
            ProcFx.arc(level, at, next);
            at = next;
        }
        KitFx.particles(level, ParticleTypes.ELECTRIC_SPARK, to, 6, 0.25, 0.1);
        ProcFx.strike(level, to, 4);
    }

    /**
     * A bolt that rises first and then turns after an enemy, and after the next one if that falls. It flies through walls: a proc
     * that hits a doorframe would only look broken.
     *
     * @param wanted whom it is meant for, or null for whoever is nearest
     */
    private static void seek(ServerPlayer player, @Nullable LivingEntity wanted, Vec3 from, Vec3 push, Passive passive, double damage, int depth) {
        ServerLevel level = player.serverLevel();
        LivingEntity[] after = {wanted};
        Vec3[] at = {from}, way = {push};
        DelayedHits.repeat(1, ItemTuning.SEEK_TICKS, i -> {
            if (!player.isAlive() || player.level() != level) return false;
            if (after[0] == null || !after[0].isAlive() || after[0].level() != level) after[0] = nearest(player, at[0], ItemTuning.SEEK_RANGE, e -> true);
            boolean turning = i >= ItemTuning.SEEK_RISES;
            if (after[0] != null && turning) {
                Vec3 to = after[0].getBoundingBox().getCenter().subtract(at[0]);
                double speed = Math.min(ItemTuning.SEEK_SPEED, way[0].length() + 0.12), sharp = Math.min(1, 0.25 + 0.05 * (i - ItemTuning.SEEK_RISES));
                if (to.length() <= speed + after[0].getBbWidth() / 2) {
                    ProcFx.missile(level, at[0], at[0].add(to));
                    ProcFx.strike(level, at[0].add(to), 10);
                    ProcFx.ring(level, at[0].add(to), 1.2);
                    KitFx.sound(level, at[0], SoundEvents.AMETHYST_CLUSTER_BREAK, 0.6f, 1.3f);
                    Combat.api().damage(DamageEvent.of(player, after[0], passive.source, DamageEvent.Kind.RANGED, damage)
                            .knockback(way[0].multiply(1, 0, 1).scale(0.2)).noCrit().hitStop(0).proc(0.5, depth));
                    return false;
                }
                way[0] = way[0].normalize().lerp(to.normalize(), sharp).normalize().scale(speed);
            } else {
                way[0] = way[0].scale(0.85);
            }
            Vec3 next = at[0].add(way[0]);
            ProcFx.missile(level, at[0], next);
            at[0] = next;
            return true;
        });
    }
}
