package com.killclaude.combat.reply;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.BigFx;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemyProjectile;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** What a swing of Reply All hits, and what becomes of the shots it meets. */
public final class ReplyAll {
    private ReplyAll() {}

    public static final ResourceLocation ID = KcIds.id("reply_all"), REPLY = KcIds.id("reply_all_shot");

    static void swing(ServerPlayer player, boolean round) {
        double range = round ? ReplyTuning.ROUND_RANGE : ReplyTuning.RANGE, arc = round ? 360 : ReplyTuning.ARC;
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.8f, round ? 0.7f : 0.95f);
        LooseHits.swing(player, range, arc, round ? LooseHits.BLADE_SPIN : LooseHits.BLADE);
        for (LivingEntity target : KitTargeting.cone(player, range, arc)) {
            Combat.api().damage(DamageEvent.of(player, target, ID, DamageEvent.Kind.MELEE, round ? ReplyTuning.ROUND_DAMAGE : ReplyTuning.DAMAGE)
                    .knockback(KitTargeting.away(player, target).scale(ReplyTuning.KNOCKBACK).add(0, 0.1, 0)));
        }
        int[] left = {round ? ReplyTuning.ROUND_REPLIES : ReplyTuning.REPLIES};
        ServerLevel level = player.serverLevel();
        catchShots(player, range, arc, left);
        DelayedHits.repeat(1, ReplyTuning.CATCH_TICKS - 1, i -> {
            if (!player.isAlive() || player.level() != level) return false;
            sweep(player, range, arc, i / (ReplyTuning.CATCH_TICKS - 1.0), (i + 1) / (ReplyTuning.CATCH_TICKS - 1.0));
            catchShots(player, range, arc, left);
            return true;
        });
    }

    private static void catchShots(ServerPlayer player, double range, double arc, int[] left) {
        double reach = range + ReplyTuning.CATCH_FARTHER;
        Vec3 middle = player.getBoundingBox().getCenter(), look = KitTargeting.horizontalLook(player);
        for (Entity shot : player.level().getEntities(player, player.getBoundingBox().inflate(reach), e -> e instanceof KcEnemyProjectile && e.isAlive())) {
            Vec3 to = shot.getBoundingBox().getCenter().subtract(middle);
            double flat = to.horizontalDistance();
            if (flat > reach) continue;
            if (flat > ReplyTuning.CATCH_CLOSE && Math.toDegrees(Math.acos(Math.clamp((to.x * look.x + to.z * look.z) / flat, -1, 1))) > arc / 2) continue;
            Vec3 at = shot.getBoundingBox().getCenter();
            LivingEntity sender = ((KcEnemyProjectile) shot).owner();
            shot.discard();
            KitFx.particles(player.serverLevel(), KitFx.TEAL_BIG, at, 4, 0.1, 0.1);
            KitFx.sound(player.serverLevel(), at, SoundEvents.SHIELD_BLOCK, 0.5f, 1.7f);
            if (left[0]-- > 0) reply(player, at, sender);
        }
    }

    /** The glaive turns overhead: shots that come near are kept, and go round with it for everyone to see. */
    static void keep(ServerPlayer player, List<LivingEntity> senders, int age) {
        ServerLevel level = player.serverLevel();
        Vec3 middle = player.position().add(0, 2.3, 0);
        for (Entity shot : level.getEntities(player, player.getBoundingBox().inflate(ReplyTuning.HOLD_RANGE), e -> e instanceof KcEnemyProjectile && e.isAlive())) {
            if (shot.distanceToSqr(player) > ReplyTuning.HOLD_RANGE * ReplyTuning.HOLD_RANGE) continue;
            Vec3 at = shot.getBoundingBox().getCenter();
            LivingEntity sender = ((KcEnemyProjectile) shot).owner();
            shot.discard();
            KitFx.sound(level, at, SoundEvents.SHIELD_BLOCK, 0.5f, 1.7f);
            if (senders.size() >= ReplyTuning.HOLD_MOST) {
                KitFx.particles(level, KitFx.TEAL_BIG, at, 4, 0.1, 0.1);
                continue;
            }
            senders.add(sender);
            BigFx.line(level, at, middle, KitFx.TEAL, 0.4);
            KitFx.sound(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6f, 0.6f + senders.size() * 0.05f);
        }
        BigFx.ring(level, player.position().add(0, 0.15, 0), ReplyTuning.HOLD_RANGE, KitFx.TEAL_SMALL, age * 0.12);
        BigFx.ring(level, middle, 2.4, KitFx.TEAL, age * 0.4);
        for (int i = 0; i < senders.size(); i++) {
            double a = age * 0.4 + i * Math.PI * 2 / senders.size();
            KitFx.particles(level, BigFx.TEAL_HUGE, middle.add(Math.cos(a) * 1.6, 0.3 * Math.sin(a * 2), Math.sin(a) * 1.6), 1, 0, 0);
        }
        if (age % 8 == 0) KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.5f, 0.7f + senders.size() * 0.04f);
    }

    /** All of them go back, one a tick, each with its copies, and a burst that is bigger for every one of them. */
    static void send(ServerPlayer player, List<LivingEntity> senders) {
        ServerLevel level = player.serverLevel();
        Vec3 middle = player.position().add(0, 2.3, 0);
        int count = senders.size();
        BigFx.shockwave(level, player.position().add(0, 0.15, 0), 1, ReplyTuning.SEND_RADIUS, 5, BigFx.TEAL_HUGE);
        BigFx.pillar(level, player.position(), 4 + count * 0.4, 1.2, KitFx.TEAL_BIG);
        KitFx.sound(player, SoundEvents.TRIDENT_THUNDER.value(), 0.8f, 1.5f);
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 1, 0.5f);
        LooseHits.swing(player, ReplyTuning.SEND_RADIUS, 180, LooseHits.BLADE_SPIN);
        for (LivingEntity target : KitTargeting.cylinder(player, ReplyTuning.SEND_RADIUS, 3, 5)) {
            Combat.api().damage(DamageEvent.of(player, target, ID, DamageEvent.Kind.AREA, ReplyTuning.SEND_DAMAGE + ReplyTuning.SEND_EACH * count)
                    .knockback(KitTargeting.away(player, target).scale(0.9).add(0, 0.3, 0)).hitStop(5));
        }
        DelayedHits.repeat(1, count, i -> {
            if (!player.isAlive() || player.level() != level) return false;
            reply(player, middle, senders.get(i));
            return true;
        });
    }

    /** One to whoever sent it, or else the nearest, and copies to the others round about. */
    static void reply(ServerPlayer player, Vec3 at, @Nullable LivingEntity sender) {
        List<LivingEntity> others = new ArrayList<>(player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(ReplyTuning.REPLY_RANGE),
                e -> e != sender && KitTargeting.isValidTarget(player, e) && e.distanceToSqr(player) <= ReplyTuning.REPLY_RANGE * ReplyTuning.REPLY_RANGE));
        others.sort(Comparator.comparingDouble(e -> e.distanceToSqr(at)));
        LivingEntity to = sender != null && KitTargeting.isValidTarget(player, sender) ? sender : others.isEmpty() ? null : others.removeFirst();
        if (to == null) return;
        fly(player, at, to, ReplyTuning.REPLY_DAMAGE);
        for (LivingEntity other : others.subList(0, Math.min(ReplyTuning.COPIES, others.size()))) fly(player, at, other, ReplyTuning.COPY_DAMAGE);
    }

    /** It always arrives, as a letter should: no wall and no dodge stops it, only the end of whoever it is for. */
    private static void fly(ServerPlayer player, Vec3 from, LivingEntity to, double damage) {
        ServerLevel level = player.serverLevel();
        Vec3[] at = {from};
        // Copies fan out a little before they turn, so that one can see there are several.
        Vec3 out = to.getBoundingBox().getCenter().subtract(from).normalize().add(player.getRandom().nextGaussian() * 0.5, 0.35, player.getRandom().nextGaussian() * 0.5).normalize();
        DelayedHits.repeat(1, ReplyTuning.REPLY_TICKS, i -> {
            if (!player.isAlive() || player.level() != level || !to.isAlive() || to.level() != level) return false;
            Vec3 way = to.getBoundingBox().getCenter().subtract(at[0]);
            boolean there = way.length() <= ReplyTuning.REPLY_SPEED + to.getBbWidth() / 2;
            Vec3 next = there ? at[0].add(way) : at[0].add(out.lerp(way.normalize(), Math.min(1, 0.25 * (i + 1))).normalize().scale(ReplyTuning.REPLY_SPEED));
            for (int p = 1; p <= 4; p++) KitFx.particles(level, KitFx.TEAL, at[0].lerp(next, p / 4.0), 1, 0, 0);
            at[0] = next;
            if (!there) return true;
            KitFx.particles(level, KitFx.TEAL_BIG, next, 6, 0.2, 0.1);
            KitFx.sound(level, next, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.6f, 1.1f);
            Combat.api().damage(DamageEvent.of(player, to, REPLY, DamageEvent.Kind.RANGED, damage).knockback(way.multiply(1, 0, 1).normalize().scale(0.25)).hitStop(1).proc(0.5, 1));
            return false;
        });
    }

    /** The part of the arc between two moments of the swing, 0 to 1, as a line of light at its edge: from the right, as the hand goes. */
    private static void sweep(ServerPlayer player, double range, double arc, double from, double to) {
        Vec3 middle = player.position().add(0, 1.1, 0);
        int points = (int) (arc * (to - from) / 7);
        for (int p = 0; p < points; p++) {
            double a = Math.toRadians(player.getYRot() + arc * (0.5 - from - (to - from) * p / points));
            Vec3 way = new Vec3(-Math.sin(a), 0, Math.cos(a));
            KitFx.particles(player.serverLevel(), KitFx.TEAL, middle.add(way.scale(range)), 1, 0.03, 0);
            if (p % 2 == 0) KitFx.particles(player.serverLevel(), KitFx.TEAL_SMALL, middle.add(way.scale(range * 0.8)), 1, 0.03, 0);
        }
    }
}
