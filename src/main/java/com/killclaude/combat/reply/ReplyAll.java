package com.killclaude.combat.reply;

import com.killclaude.combat.melee.kit.LegendaryFx;
import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.melee.kit.Fx;
import com.killclaude.combat.melee.kit.Palette;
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
        flourish(player, range, arc, round);
        catchShots(player, range, arc, left);
        DelayedHits.repeat(1, ReplyTuning.CATCH_TICKS - 1, i -> {
            if (!player.isAlive() || player.level() != level) return false;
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
            LegendaryFx.burst(player.serverLevel(), Palette.TEAL, at, 8, 0.8, 8);
            LegendaryFx.sprite(player.serverLevel(), Palette.TEAL, MAIL, at, 0.3, 0.3, 8);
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
                LegendaryFx.burst(level, Palette.TEAL, at, 8, 0.8, 8);
                continue;
            }
            senders.add(sender);
            LegendaryFx.fly(level, Palette.TEAL, at, middle, 0.3, 4, MAIL);
            KitFx.sound(player, SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6f, 0.6f + senders.size() * 0.05f);
        }
        // What it keeps goes round overhead, letter by letter, and rings run out to as far as it reaches.
        if (!senders.isEmpty()) LegendaryFx.orbit(player, Palette.TEAL, MAIL, 2.2, 2.6, senders.size(), 2);
        if (age % 8 == 1) LegendaryFx.ring(level, Palette.TEAL, player.position(), ReplyTuning.HOLD_RANGE, 10);
        if (age % 10 == 1) LegendaryFx.slash(level, Palette.TEAL, player.getId(), middle.add(0, 0.2, 0), KitTargeting.horizontalLook(player), 2.6, 360, Fx.Way.ROUND, false, 10);
        if (age % 8 == 0) KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.5f, 0.7f + senders.size() * 0.04f);
    }

    /** All of them go back, one a tick, each with its copies, and a burst that is bigger for every one of them. */
    static void send(ServerPlayer player, List<LivingEntity> senders) {
        ServerLevel level = player.serverLevel();
        Vec3 middle = player.position().add(0, 2.3, 0);
        int count = senders.size();
        flood(player, count);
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
            LegendaryFx.fly(level, Palette.TEAL, at[0], next, 0.28, 2, MAIL);
            at[0] = next;
            if (!there) return true;
            LegendaryFx.burst(level, Palette.TEAL, next, 10, 1.0, 9);
            KitFx.sound(level, next, SoundEvents.AMETHYST_CLUSTER_BREAK, 0.6f, 1.1f);
            Combat.api().damage(DamageEvent.of(player, to, REPLY, DamageEvent.Kind.RANGED, damage).knockback(way.multiply(1, 0, 1).normalize().scale(0.25)).hitStop(1).proc(0.5, 1));
            return false;
        });
    }

    private static final String MAIL = "reply_all:mail";

    /** A swing's own light: the blade's crescent, a second wider one behind it, and letters that flutter off its edge. */
    private static void flourish(ServerPlayer player, double range, double arc, boolean round) {
        ServerLevel level = player.serverLevel();
        Vec3 ahead = KitTargeting.horizontalLook(player), middle = player.position().add(0, 0.95, 0);
        Fx.Way way = round ? Fx.Way.ROUND : Fx.Way.FROM_RIGHT;
        LegendaryFx.slash(level, Palette.TEAL, player.getId(), middle, ahead, range, arc, way, true, 9);
        LegendaryFx.slash(level, Palette.TEAL, player.getId(), middle.add(0, -0.35, 0), ahead, range * 1.2, arc, way, false, 12);
        int letters = round ? 9 : 4;
        for (int i = 0; i < letters; i++) {
            double a = Math.toRadians(round ? i * 360.0 / letters : arc * (i / (letters - 1.0) - 0.5));
            Vec3 out = ahead.yRot((float) a);
            LegendaryFx.fly(level, Palette.TEAL, middle.add(out.scale(range * 0.8)), middle.add(out.scale(range + 1.6)).add(0, -0.3 + (i % 2) * 0.5, 0), 0.2, 8, MAIL);
        }
    }

    /** Everything it kept goes out at once: the arena goes dark, the sign stands on the floor and in the air, and it rains letters. */
    private static void flood(ServerPlayer player, int count) {
        ServerLevel level = player.serverLevel();
        Vec3 at = player.position(), ahead = KitTargeting.horizontalLook(player);
        LegendaryFx.gloom(level, Palette.TEAL, at, 34, 44);
        LegendaryFx.floorArt(level, Palette.TEAL, "reply_all:at", at, ReplyTuning.SEND_RADIUS + 3, 4, 40);
        LegendaryFx.sprite(level, Palette.TEAL, "reply_all:at", at.add(ahead.scale(9)).add(0, 7, 0), 3, 2, 34);
        LegendaryFx.ring(level, Palette.TEAL, at, ReplyTuning.SEND_RADIUS, 10);
        LegendaryFx.ring(level, Palette.TEAL, at, 20, 24);
        for (int i = 0; i < 8; i++) {
            Vec3 out = new Vec3(Math.cos(i * Math.PI / 4), 0, Math.sin(i * Math.PI / 4));
            LegendaryFx.pillar(level, Palette.TEAL, at.add(out.scale(ReplyTuning.SEND_RADIUS)), 0.3, 5 + count * 0.3, 20);
            LegendaryFx.bolt(level, Palette.TEAL, at.add(out.scale(ReplyTuning.SEND_RADIUS)).add(0, 14, 0), at.add(out.scale(ReplyTuning.SEND_RADIUS)).add(0, 0.2, 0), 0.18, 8);
        }
        var random = player.getRandom();
        int letters = 50 + 2 * count;
        for (int i = 0; i < letters; i++) {
            double a = random.nextDouble() * Math.PI * 2, d = 3 + Math.sqrt(random.nextDouble()) * 17;
            Vec3 foot = at.add(Math.cos(a) * d, 0.3, Math.sin(a) * d);
            LegendaryFx.fly(level, Palette.TEAL, foot.add(2, 7 + random.nextDouble() * 9, 1), foot, 0.45, 10 + random.nextInt(22), MAIL);
        }
    }
}
