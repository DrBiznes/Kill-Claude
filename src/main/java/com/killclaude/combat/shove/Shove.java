package com.killclaude.combat.shove;

import com.killclaude.KcIds;
import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.LooseHits;
import com.killclaude.combat.arsenal.DelayedHits;
import com.killclaude.combat.weapon.KitFx;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemy;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/** What a shove does to those in front of it, and to whoever they fly into. */
public final class Shove {
    private Shove() {}

    public static final ResourceLocation ID = KcIds.id("force_push");

    /** @return how many enemies it reached */
    public static int shove(ServerPlayer player, boolean force) {
        double power = force ? ShoveTuning.FORCE_POWER : 1, speed = ShoveTuning.THROW * (force ? ShoveTuning.FORCE_THROW : 1);
        double range = force ? ShoveTuning.FORCE_RANGE : ShoveTuning.RANGE, arc = force ? ShoveTuning.FORCE_ARC : ShoveTuning.ARC;
        wave(player, range, arc);
        KitFx.sound(player, SoundEvents.PISTON_EXTEND, 0.7f, force ? 0.6f : 1.1f);
        KitFx.sound(player, SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f, force ? 0.6f : 0.8f);

        List<LivingEntity> targets = KitTargeting.cone(player, range, arc);
        LooseHits.swing(player, range, arc, LooseHits.FORCE_PUSH * power);
        // One set for the whole shove, so that a tight group doesn't hit itself over and over.
        Set<UUID> crashed = new HashSet<>();
        Vec3 look = KitTargeting.horizontalLook(player);
        for (LivingEntity target : targets) {
            // Mostly where you aim, so you can throw a group at a wall or an edge.
            Vec3 way = look.scale(2).add(KitTargeting.away(player, target)).normalize();
            boolean light = target instanceof KcEnemy enemy && enemy.isLaunchable();
            double damage = (ShoveTuning.DAMAGE + (light ? 0 : ShoveTuning.HEAVY_BONUS)) * power;
            Vec3 push = light ? way.scale(speed).add(0, ShoveTuning.LIFT, 0) : way.scale(ShoveTuning.NUDGE * power * (1 - resistance(target)));
            Combat.api().damage(DamageEvent.of(player, target, ID, DamageEvent.Kind.MELEE, damage).knockback(push).hitStop(light ? 1 : 3));
            if (light && target.isAlive()) fly(player, target, power, 0, crashed);
        }
        if (!targets.isEmpty()) KitFx.sound(player, SoundEvents.ANVIL_LAND, force ? 0.45f : 0.3f, force ? 0.9f : 1.3f);
        return targets.size();
    }

    private static double resistance(LivingEntity target) {
        return target.getAttributes().hasAttribute(Attributes.KNOCKBACK_RESISTANCE) ? Math.min(1, target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)) : 0;
    }

    /** Follows someone who was thrown until they hit something, land or slow down. */
    private static void fly(ServerPlayer player, LivingEntity thrown, double power, int passes, Set<UUID> crashed) {
        ServerLevel level = player.serverLevel();
        Vec3[] last = {Vec3.ZERO};
        DelayedHits.repeat(1, ShoveTuning.FLIGHT, i -> {
            if (!thrown.isAlive() || !player.isAlive() || thrown.level() != level || player.level() != level) return false;
            if (Combat.api().isHitStopped(thrown)) return true;
            Vec3 before = last[0], now = thrown.getDeltaMovement();
            last[0] = now;
            if (before.horizontalDistance() < ShoveTuning.CRASH_SPEED) return i < 6 || now.horizontalDistance() >= ShoveTuning.CRASH_SPEED;
            KitFx.particles(level, KitFx.TEAL_SMALL, thrown.getBoundingBox().getCenter(), 2, 0.15, 0);
            if (thrown.horizontalCollision) {
                crash(player, thrown, ShoveTuning.CRASH_WALL * power, Vec3.ZERO, crashed);
                return false;
            }
            for (LivingEntity other : level.getEntitiesOfClass(LivingEntity.class, thrown.getBoundingBox().inflate(0.15).expandTowards(now.x, 0, now.z),
                    e -> e != thrown && !crashed.contains(e.getUUID()) && KitTargeting.isValidTarget(player, e))) {
                boolean light = other instanceof KcEnemy enemy && enemy.isLaunchable();
                Vec3 on = light ? new Vec3(before.x, 0, before.z).scale(ShoveTuning.PASS_ON).add(0, ShoveTuning.LIFT * 0.8, 0) : Vec3.ZERO;
                crash(player, other, ShoveTuning.CRASH_ENEMY * power, on, crashed);
                if (light && other.isAlive() && passes < ShoveTuning.MAX_PASSES) fly(player, other, power, passes + 1, crashed);
                crash(player, thrown, ShoveTuning.CRASH_ENEMY * power, Vec3.ZERO, crashed);
                if (thrown.isAlive()) thrown.setDeltaMovement(thrown.getDeltaMovement().multiply(0.3, 1, 0.3));
                return false;
            }
            return true;
        });
    }

    private static void crash(ServerPlayer player, LivingEntity who, double damage, Vec3 push, Set<UUID> crashed) {
        crashed.add(who.getUUID());
        Vec3 at = who.getBoundingBox().getCenter();
        KitFx.particles(player.serverLevel(), KitFx.TEAL_BIG, at, 10, 0.35, 0);
        KitFx.particles(player.serverLevel(), ParticleTypes.CRIT, at, 8, 0.3, 0.3);
        KitFx.sound(player.serverLevel(), at, SoundEvents.ANVIL_LAND, 0.35f, 0.7f);
        Combat.api().damage(DamageEvent.of(player, who, ID, DamageEvent.Kind.AREA, damage).knockback(push).hitStop(2).proc(0.5, 1));
    }

    /** Teal rings of air that run out over the whole reach. */
    private static void wave(ServerPlayer player, double range, double arc) {
        ServerLevel level = player.serverLevel();
        Vec3 from = player.position().add(0, 0.9, 0);
        float yaw = player.getYRot();
        DelayedHits.repeat(1, 4, i -> {
            double radius = range * (i + 1) / 4;
            int points = (int) (arc / 9);
            for (int p = 0; p <= points; p++) {
                double a = Math.toRadians(yaw + arc * (p / (double) points - 0.5));
                KitFx.particles(level, i == 3 ? KitFx.TEAL : KitFx.TEAL_SMALL, from.add(-Math.sin(a) * radius, 0, Math.cos(a) * radius), 1, 0.04, 0);
            }
            return true;
        });
    }
}
