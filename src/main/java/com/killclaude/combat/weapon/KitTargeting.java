package com.killclaude.combat.weapon;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Who a player attack may hit, and the melee hit shapes. Server side. */
public final class KitTargeting {
    private KitTargeting() {}

    /** Something with one place to hit that sticks out of its box, or hides behind what it hangs on. */
    public interface WeakSpot {
        /** The middle of the place in the world, or null if hitting it does nothing for this attacker now. */
        @Nullable Vec3 weakSpot(LivingEntity attacker);

        /** How far from there still counts, so that a swing doesn't have to be exact. */
        double weakSpotRadius();

        /** The same for a shot, which is aimed: what you see of it, and a little more because it moves. */
        default double shotRadius() {
            return 1;
        }
    }

    /** A weak spot in the way of a shot, and where the shot meets it. */
    public record SpotHit(LivingEntity target, Vec3 at) {}

    /** How far the middle of something may be from its weak spot. */
    private static final double SPOT_FROM_MIDDLE = 4;
    private static final double LANE_HALF_HEIGHT = 1.1;

    /** Where one player's attack may land on another. Nowhere, until the hub's arena says so ({@code world/hub/arena}). */
    public static java.util.function.BiPredicate<Entity, Player> duel = (attacker, target) -> false;

    /** Any living thing in the attacker's level that isn't on the players' side. A player only where {@link #duel} allows it. */
    public static boolean isValidTarget(@Nullable Entity attacker, Entity candidate) {
        if (!(candidate instanceof LivingEntity living)) return false;
        if (candidate == attacker || candidate instanceof ArmorStand) return false;
        if (candidate instanceof Player player && !duel.test(attacker, player)) return false;
        if (candidate instanceof com.killclaude.combat.PlayerAlly ally && !ally.wantsHit()) return false;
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
        spots(attacker, range, down, up, forward, halfArc, hits);
        return hits;
    }

    /** Everyone on a line where the attacker looks, {@code width} wide. */
    public static List<LivingEntity> lane(LivingEntity attacker, double range, double width) {
        return lane(attacker, attacker.getEyePosition(), attacker.getLookAngle(), range, width);
    }

    /** It is higher than it is wide, so that somebody small on the floor is hit without looking down at them. */
    public static List<LivingEntity> lane(LivingEntity attacker, Vec3 from, Vec3 way, double range, double width) {
        Vec3 to = from.add(way.scale(range));
        List<LivingEntity> hits = new ArrayList<>();
        for (LivingEntity target : attacker.level().getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(width + SPOT_FROM_MIDDLE), e -> isValidTarget(attacker, e))) {
            AABB box = target.getBoundingBox().inflate(width / 2, LANE_HALF_HEIGHT, width / 2);
            if ((box.contains(from) || box.clip(from, to).isPresent()) && hasLineOfSight(attacker, target)) {
                hits.add(target);
            } else if (target instanceof WeakSpot weak && weak.weakSpot(attacker) instanceof Vec3 spot) {
                double radius = weak.weakSpotRadius() + width / 2;
                AABB around = new AABB(spot, spot).inflate(radius, weak.weakSpotRadius() + LANE_HALF_HEIGHT, radius);
                if ((around.contains(from) || around.clip(from, to).isPresent()) && clear(attacker, from, spot)) hits.add(target);
            }
        }
        return hits;
    }

    /** Adds whoever's weak spot is in reach, though the rest of them is not. */
    private static void spots(LivingEntity attacker, double range, double down, double up, Vec3 forward, double halfArc, List<LivingEntity> hits) {
        for (LivingEntity target : attacker.level().getEntitiesOfClass(LivingEntity.class, attacker.getBoundingBox().inflate(range + SPOT_FROM_MIDDLE),
                e -> e instanceof WeakSpot && isValidTarget(attacker, e) && !hits.contains(e))) {
            Vec3 spot = ((WeakSpot) target).weakSpot(attacker);
            if (spot == null) continue;
            double radius = ((WeakSpot) target).weakSpotRadius();
            Vec3 to = spot.subtract(attacker.position());
            double dist = Math.hypot(to.x, to.z);
            if (dist - radius > range || to.y + radius < -down || to.y - radius > up) continue;
            if (dist > radius) {
                double angle = Math.toDegrees(Math.acos(Mth.clamp((to.x * forward.x + to.z * forward.z) / dist, -1.0, 1.0)));
                if (angle > halfArc + Math.toDegrees(Math.asin(radius / dist))) continue;
            }
            if (clear(attacker, attacker.getEyePosition(), spot)) hits.add(target);
        }
    }

    /**
     * The first weak spot on a shot's way. Whatever flies has to ask, because the spot is not in its owner's box.
     *
     * @param to   where the shot ends or a wall stops it, so nothing is hit through one
     * @param wide half the width of the shot
     */
    public static @Nullable SpotHit spotOnTheWay(@Nullable Entity attacker, Level level, Vec3 from, Vec3 to, double wide) {
        if (!(attacker instanceof LivingEntity shooter)) return null;
        SpotHit first = null;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, to).inflate(SPOT_FROM_MIDDLE), e -> e instanceof WeakSpot && isValidTarget(shooter, e))) {
            WeakSpot weak = (WeakSpot) target;
            Vec3 spot = weak.weakSpot(shooter);
            if (spot == null) continue;
            AABB box = new AABB(spot, spot).inflate(weak.shotRadius() + wide);
            Vec3 at = box.contains(from) ? from : box.clip(from, to).orElse(null);
            if (at != null && (first == null || from.distanceToSqr(at) < from.distanceToSqr(first.at))) first = new SpotHit(target, at);
        }
        return first;
    }

    /** Where to send something that finds its own way: the weak spot, or else the middle. */
    public static Vec3 aimPoint(LivingEntity attacker, LivingEntity target) {
        Vec3 spot = target instanceof WeakSpot weak ? weak.weakSpot(attacker) : null;
        return spot != null ? spot : target.getBoundingBox().getCenter();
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
        spots(attacker, radius, down, up, horizontalLook(attacker), 180, hits);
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

    /** Which way the Blade's third swing leaps: a full step where the movement keys point, nowhere with none held. */
    public static Vec3 cleaveStep(Vec3 wish) {
        // Sneaking shrinks the wish, not the leap.
        return wish.normalize().scale(KitTuning.BLADE_CLEAVE_STEP);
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
