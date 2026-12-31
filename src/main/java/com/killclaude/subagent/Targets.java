package com.killclaude.subagent;

import com.killclaude.combat.Combat;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.summon.SummonModule;
import com.killclaude.combat.summon.SummonTuning;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemy;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.SpellFxPayload;
import com.killclaude.net.SpellFxPayload.School;
import com.killclaude.net.SpellFxPayload.Shape;
import com.killclaude.world.hub.PracticeDummy;
import java.util.Comparator;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Whom the ones that fight go for, and how they hurt them: the owner is the attacker, so what they carry works on these hits too. */
final class Targets {
    private Targets() {}

    private static final double FX_RANGE = 96;

    /** An enemy that can be hurt now. A boss that is shut only clinks, so it is left to the players. */
    static boolean open(ServerPlayer owner, Entity e) {
        return (e instanceof KcEnemy || e instanceof PracticeDummy) && KitTargeting.isValidTarget(owner, e) && !(e instanceof BossEntity boss && !boss.isDown());
    }

    static boolean worth(SubagentEntity pet, ServerPlayer owner, LivingEntity enemy, double range) {
        return open(owner, enemy) && enemy.distanceTo(pet) <= range + enemy.getBbWidth() / 2 && pet.sees(enemy);
    }

    /** The one the whip has tagged, or else the nearest. */
    static @Nullable LivingEntity pick(SubagentEntity pet, ServerPlayer owner, double range) {
        LivingEntity tagged = SummonModule.tagged(owner);
        if (tagged != null && worth(pet, owner, tagged, range)) return tagged;
        return pet.level().getEntitiesOfClass(LivingEntity.class, pet.getBoundingBox().inflate(range), e -> worth(pet, owner, e, range)).stream()
                .min(Comparator.comparingDouble(pet::distanceToSqr)).orElse(null);
    }

    /** How far beside a line still counts as on it. */
    static final double WIDE = 0.3;

    /** Where a player's look ends: on a wall, or this far off. */
    static Vec3 lookEnd(ServerPlayer owner, double range) {
        Vec3 eye = owner.getEyePosition();
        return owner.level().clip(new net.minecraft.world.level.ClipContext(eye, eye.add(owner.getLookAngle().scale(range)),
                net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, owner)).getLocation();
    }

    /** The first enemy on a line that can be hurt now. */
    static @Nullable LivingEntity onLine(ServerPlayer owner, Vec3 from, Vec3 to) {
        return owner.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(1),
                        e -> open(owner, e) && (e.getBoundingBox().inflate(WIDE).contains(from) || e.getBoundingBox().inflate(WIDE).clip(from, to).isPresent()))
                .stream().min(Comparator.comparingDouble(e -> e.distanceToSqr(from))).orElse(null);
    }

    /** The enemy a player's crosshair is on, or null. */
    static @Nullable LivingEntity aimed(ServerPlayer owner, double range) {
        return onLine(owner, owner.getEyePosition(), lookEnd(owner, range));
    }

    /** The enemy the crosshair is on, or else the nearest one to its owner that they can see. */
    static @Nullable LivingEntity aimedOrNear(ServerPlayer owner, double range) {
        LivingEntity aimed = aimed(owner, range);
        return aimed != null ? aimed : near(owner, owner.position(), range).stream().filter(owner::hasLineOfSight)
                .min(Comparator.comparingDouble(owner::distanceToSqr)).orElse(null);
    }

    static List<LivingEntity> near(ServerPlayer owner, Vec3 at, double range) {
        return owner.level().getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(range),
                e -> open(owner, e) && e.getBoundingBox().distanceToSqr(at) <= range * range);
    }

    /** @param proc how much of an ordinary hit it is for items that work by chance */
    static void hit(Entity by, ServerPlayer owner, LivingEntity enemy, ResourceLocation source, DamageEvent.Kind kind, double damage, double proc, Vec3 push) {
        double tagged = SummonModule.isTagged(owner, enemy) ? 1 + SummonTuning.TAG_COMPANION_BONUS : 1;
        Combat.api().damage(DamageEvent.of(owner, enemy, source, kind, damage * tagged).direct(by).proc(proc, 0).knockback(push).hitStop(0));
    }

    static void fx(ServerLevel level, Shape shape, School school, Vec3 a, Vec3 b, double size, int ticks) {
        SpellFxPayload payload = new SpellFxPayload(shape, school, -1, a, b, (float) size, ticks);
        for (ServerPlayer viewer : level.players()) if (viewer.distanceToSqr(a) < FX_RANGE * FX_RANGE) KcNetwork.sendToPlayer(viewer, payload);
    }
}
