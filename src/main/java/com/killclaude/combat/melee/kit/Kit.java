package com.killclaude.combat.melee.kit;

import com.killclaude.KcIds;
import com.killclaude.combat.DamageEvent;
import com.killclaude.combat.melee.MeleeItem;
import com.killclaude.combat.melee.Stasis;
import com.killclaude.combat.status.Statuses;
import com.killclaude.combat.weapon.KitTargeting;
import com.killclaude.enemy.KcEnemy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** What a weapon's skill does to the world, with the limits built in: a boss is never held, thrown or dragged. Server thread only. */
public final class Kit {
    private Kit() {}

    // --- who ------------------------------------------------------------------------------------

    /** Everyone within {@code radius} of a point along the floor, up to 4 blocks above and 3 below it, with no wall between. */
    public static List<LivingEntity> around(ServerPlayer player, Vec3 middle, double radius) {
        List<LivingEntity> out = new ArrayList<>();
        Vec3 from = middle.add(0, 1, 0);
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class, new AABB(middle, middle).inflate(radius + 2, 5, radius + 2),
                e -> KitTargeting.isValidTarget(player, e))) {
            double dx = target.getX() - middle.x, dz = target.getZ() - middle.z, dy = target.getY() - middle.y;
            if (Math.hypot(dx, dz) - target.getBbWidth() / 2 > radius || dy > 4 || dy < -3) continue;
            if (clear(player, from, target.getBoundingBox().getCenter()) || clear(player, player.getEyePosition(), target.getBoundingBox().getCenter())) out.add(target);
        }
        return out;
    }

    /** Everyone on the straight way from one point to another, {@code width} wide. */
    public static List<LivingEntity> line(ServerPlayer player, Vec3 from, Vec3 to, double width) {
        Vec3 way = to.subtract(from);
        return way.lengthSqr() < 1e-6 ? List.of() : KitTargeting.lane(player, from, way.normalize(), way.length(), width);
    }

    /** The floor ahead: {@code distance} along where the player looks, or the wall or floor in the way, at most that far. */
    public static Vec3 aim(ServerPlayer player, double distance) {
        Vec3 eye = player.getEyePosition(), end = eye.add(player.getLookAngle().scale(distance));
        var hit = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        Vec3 at = hit.getType() == HitResult.Type.MISS ? end : hit.getLocation().subtract(player.getLookAngle().scale(0.2));
        return ground(player, at);
    }

    /** The floor under a point, or the point itself where there is none within 8 blocks. */
    public static Vec3 ground(ServerPlayer player, Vec3 at) {
        var down = player.level().clip(new ClipContext(at.add(0, 0.5, 0), at.add(0, -8, 0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return down.getType() == HitResult.Type.MISS ? at : down.getLocation();
    }

    private static boolean clear(ServerPlayer player, Vec3 from, Vec3 to) {
        return player.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }

    // --- what -----------------------------------------------------------------------------------

    /** A blow of a skill: an area hit by the weapon's name, pushed away from the player. */
    public static void hurt(ServerPlayer player, MeleeItem weapon, LivingEntity target, double damage, double push, double lift, int hitStop) {
        weapon.strike(player, target, DamageEvent.Kind.AREA, damage, isBoss(target) ? 0 : push, isBoss(target) ? 0 : lift, hitStop);
    }

    public static boolean isBoss(LivingEntity target) {
        return Stasis.onlySlows(target);
    }

    /** Light enough to be thrown about. */
    public static boolean isLight(LivingEntity target) {
        return !isBoss(target) && target instanceof KcEnemy enemy && enemy.isLaunchable();
    }

    /** Drags towards a point: light ones quickly, heavy ones a little, a boss not at all. Call it every tick of a pull. */
    public static void pull(LivingEntity target, Vec3 to, double speed) {
        if (isBoss(target)) return;
        Vec3 way = to.subtract(target.position());
        double length = way.horizontalDistance();
        if (length < 0.6) return;
        double s = Math.min(isLight(target) ? speed : speed * 0.2, length);
        target.setDeltaMovement(way.x / length * s, Math.min(target.getDeltaMovement().y, 0.1), way.z / length * s);
        target.hurtMarked = true;
    }

    /** Throws a light one into the air. */
    public static void launch(LivingEntity target, double up) {
        if (!isLight(target)) return;
        target.setDeltaMovement(target.getDeltaMovement().x * 0.3, up, target.getDeltaMovement().z * 0.3);
        target.hurtMarked = true;
    }

    /** Until which server tick somebody can't be stunned again. */
    private static final Map<LivingEntity, Integer> RESTED = new WeakHashMap<>();

    /**
     * Holds an enemy still for up to 40 ticks. Then it can't be held again for three times as long, and a boss is only slowed by a
     * third, so nothing is ever locked down.
     */
    public static void stun(ServerPlayer by, LivingEntity target, int ticks) {
        ticks = Math.min(40, ticks);
        if (isBoss(target)) {
            Statuses.slow(by, target, 0.3, ticks);
            return;
        }
        int now = by.server.getTickCount();
        if (RESTED.getOrDefault(target, 0) > now) return;
        RESTED.put(target, now + ticks * 4);
        Stasis.hold(target.getUUID(), target, ticks);
    }

    // --- the player -----------------------------------------------------------------------------

    private static final net.minecraft.resources.ResourceLocation WALK = KcIds.id("melee_kit_walk");

    /** Walks {@code by} faster or slower (-0.5 is half speed) until {@link #walkAsUsual}. Undo it in the special's {@code end}. */
    public static void walk(ServerPlayer player, double by) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) return;
        speed.removeModifier(WALK);
        speed.addTransientModifier(new AttributeModifier(WALK, by, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    public static void walkAsUsual(ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(WALK);
    }
}
