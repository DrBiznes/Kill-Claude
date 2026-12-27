package com.killclaude.combat.weapon;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Who a player attack may hit, and the melee hit shapes. Server side. */
public final class KitTargeting {
    private KitTargeting() {}

    /** Any living non-player thing in the attacker's level that isn't on the players' side. No PvP. */
    public static boolean isValidTarget(@Nullable Entity attacker, Entity candidate) {
        if (!(candidate instanceof LivingEntity living)) return false;
        if (candidate == attacker || candidate instanceof Player || candidate instanceof ArmorStand) return false;
        if (candidate instanceof com.killclaude.combat.PlayerAlly) return false;
        if (candidate instanceof com.killclaude.enemy.KcEnemy enemy && enemy.isSpent()) return false;
        if (!living.isAlive() || living.isRemoved() || living.isSpectator()) return false;
        return attacker == null || attacker.level() == candidate.level();
    }

    /**
     * Flat cone in front of the player: yaw only, so looking up or down never shrinks it. The vertical
     * band is fixed around the player's body and stretches a little in the direction of the pitch.
     */
    public static List<LivingEntity> cone(LivingEntity attacker, double range, double arcDegrees) {
        float pitch = attacker.getXRot();
        double down = KitTuning.BLADE_REACH_DOWN + Math.max(0, pitch / 90.0) * KitTuning.BLADE_REACH_PITCH_BONUS;
        double up = KitTuning.BLADE_REACH_UP + Math.max(0, -pitch / 90.0) * KitTuning.BLADE_REACH_PITCH_BONUS;
        Vec3 forward = horizontalLook(attacker);
        double halfArc = arcDegrees / 2.0;

        List<LivingEntity> hits = new ArrayList<>();
        for (LivingEntity target : candidates(attacker, range, down, up)) {
            double dx = target.getX() - attacker.getX();
            double dz = target.getZ() - attacker.getZ();
            double dist = Math.sqrt(dx * dx + dz * dz);
            double half = target.getBbWidth() / 2.0;
            if (dist - half > range) continue;
            if (dist > KitTuning.BLADE_POINT_BLANK + half) {
                double cos = (dx * forward.x + dz * forward.z) / dist;
                double angle = Math.toDegrees(Math.acos(Mth.clamp(cos, -1.0, 1.0)));
                // A wide target counts if any part of it is inside the arc.
                double slack = Math.toDegrees(Math.atan2(half, dist));
                if (angle > halfArc + slack) continue;
            }
            if (hasLineOfSight(attacker, target)) hits.add(target);
        }
        return hits;
    }

    /** Upright cylinder around the player. */
    public static List<LivingEntity> cylinder(LivingEntity attacker, double radius, double down, double up) {
        List<LivingEntity> hits = new ArrayList<>();
        for (LivingEntity target : candidates(attacker, radius, down, up)) {
            double dx = target.getX() - attacker.getX();
            double dz = target.getZ() - attacker.getZ();
            if (Math.sqrt(dx * dx + dz * dz) - target.getBbWidth() / 2.0 > radius) continue;
            if (hasLineOfSight(attacker, target)) hits.add(target);
        }
        return hits;
    }

    private static List<LivingEntity> candidates(LivingEntity attacker, double range, double down, double up) {
        double minY = attacker.getY() - down;
        double maxY = attacker.getY() + up;
        // Padded horizontally because entity lookup is by bounding-box overlap and targets can be wide.
        AABB search = new AABB(attacker.getX() - range - 2, minY, attacker.getZ() - range - 2,
                attacker.getX() + range + 2, maxY, attacker.getZ() + range + 2);
        return attacker.level().getEntitiesOfClass(LivingEntity.class, search, e -> isValidTarget(attacker, e));
    }

    /** Melee must not reach through walls. Clear if the eye sees the target's middle or its top. */
    private static boolean hasLineOfSight(LivingEntity attacker, LivingEntity target) {
        Vec3 eye = attacker.getEyePosition();
        AABB box = target.getBoundingBox();
        Vec3 middle = box.getCenter();
        return clear(attacker, eye, middle) || clear(attacker, eye, new Vec3(middle.x, box.maxY, middle.z));
    }

    private static boolean clear(Entity attacker, Vec3 from, Vec3 to) {
        return attacker.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, attacker))
                .getType() == HitResult.Type.MISS;
    }

    public static Vec3 horizontalLook(Entity entity) {
        float yaw = entity.getYRot() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
    }

    /** Which way the Blade's third swing leaps: a full step where the movement keys point, forward with none held. */
    public static Vec3 cleaveStep(Vec3 wish, Vec3 look) {
        // Sneaking shrinks the wish, not the leap.
        return (wish.lengthSqr() < 1.0e-6 ? look : wish.normalize()).scale(KitTuning.BLADE_CLEAVE_STEP);
    }

    /** Unit horizontal direction from attacker to target, falling back to the attacker's facing. */
    public static Vec3 away(Entity attacker, Entity target) {
        double dx = target.getX() - attacker.getX();
        double dz = target.getZ() - attacker.getZ();
        double len = Math.sqrt(dx * dx + dz * dz);
        if (len < 1.0e-4) return horizontalLook(attacker);
        return new Vec3(dx / len, 0, dz / len);
    }
}
