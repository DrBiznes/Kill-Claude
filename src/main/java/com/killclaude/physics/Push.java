package com.killclaude.physics;

import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

/**
 * Whatever hits a loose thing moves it (docs/GAME_DESIGN.md §1b). Everything that hits, shoots, slams or bursts goes through
 * here, so a crate answers to all of it by the same rules, and the last player who pushed it gets the kill.
 *
 * <p>A strength is mass times blocks per second: 6 sends a body of mass 1 off at 6 blocks a second and one of mass 3 at 2.
 * Platforms never move. Hinged things do. Server thread only.
 */
public final class Push {
    private Push() {}

    /**
     * Pushes one body where it was hit. Off its middle, it turns as well.
     *
     * @param point   in the world. For a raycast that hit a body, {@link SableBridge#toWorld} of what it reported
     * @param impulse direction times strength
     * @param by      who gets the kill, or null
     * @return false if there is nothing to push
     */
    public static boolean at(ServerLevel level, @Nullable UUID body, Vec3 point, Vec3 impulse, @Nullable ServerPlayer by) {
        SableBridge.Body info = SableBridge.info(level, body);
        if (info == null || KinematicMover.isPlatform(level, info.id())) return false;
        double strength = impulse.length();
        if (strength < 1.0e-6) return false;
        Vec3 way = impulse.scale(1 / strength);
        // Many small hits add up, but only to a speed at which nothing flies through a wall.
        double room = PhysicsTuning.HIT_MAX_SPEED - info.velocity().dot(way);
        if (room <= 0) return false;
        if (by != null) PhysicsDamage.credit(level, info.id(), by);
        return SableBridge.push(level, info.id(), point, way.scale(Math.min(strength, room * info.mass())));
    }

    /**
     * Pushes every body in reach away from a point, and a little up. Half as hard at the edge, not at all through a wall.
     *
     * @return how many moved
     */
    public static int blast(ServerLevel level, Vec3 centre, double radius, double strength, @Nullable ServerPlayer by) {
        int moved = 0;
        for (SableBridge.Body body : SableBridge.bodies(level)) {
            Vec3 near = nearest(body.box(), centre);
            double distance = near.distanceTo(centre);
            if (distance > radius || walled(level, centre, body.position())) continue;
            Vec3 away = body.position().subtract(centre);
            Vec3 way = (away.lengthSqr() < 0.01 ? new Vec3(0, 1, 0) : away.normalize()).add(0, 0.4, 0).normalize();
            // Between the near side and the middle: it tumbles, without spinning like a top.
            if (at(level, body.id(), near.lerp(body.position(), 0.6), way.scale(strength * (1 - 0.5 * distance / radius)), by)) moved++;
        }
        return moved;
    }

    /**
     * Draws every loose body in reach towards a point, gently: for one tick. Not platforms, hinged ones or what somebody holds.
     *
     * @param speed blocks per second at most
     * @return how many are drawn
     */
    public static int draw(ServerLevel level, Vec3 centre, double radius, double speed, @Nullable ServerPlayer by) {
        int moved = 0;
        for (SableBridge.Body body : SableBridge.bodies(level)) {
            Vec3 to = centre.subtract(body.position());
            double far = to.length();
            if (far > radius || body.pinned() || GrabController.isHeld(body.id()) || KinematicMover.isPlatform(level, body.id()) || walled(level, centre, body.position())) continue;
            if (by != null) PhysicsDamage.credit(level, body.id(), by);
            SableBridge.steer(level, body.id(), to.scale(Math.min(speed, far * 3) / Math.max(far, 1.0e-3)), 0.3, true, 0.1);
            moved++;
        }
        return moved;
    }

    /**
     * Pushes every body in front of somebody the way they look: for a blade, which has no ray.
     *
     * @param reach   measured to the nearest side of the body
     * @param degrees half the angle of the cone, to the body's middle or its nearest point
     * @return how many moved
     */
    public static int cone(ServerLevel level, Vec3 eye, Vec3 look, double reach, double degrees, double strength, @Nullable ServerPlayer by) {
        int moved = 0;
        double least = Math.cos(Math.toRadians(degrees));
        for (SableBridge.Body body : SableBridge.bodies(level)) {
            Vec3 near = nearest(body.box(), eye);
            Vec3 side = near.subtract(eye), middle = body.position().subtract(eye);
            if (side.length() > reach) continue;
            boolean ahead = side.lengthSqr() < 1.0e-4 || side.normalize().dot(look) >= least || middle.normalize().dot(look) >= least;
            if (!ahead || by != null && body.id().equals(SableBridge.bodyUnder(by)) || walled(level, eye, body.position())) continue;
            if (at(level, body.id(), near.lerp(body.position(), 0.6), look.scale(strength), by)) moved++;
        }
        return moved;
    }

    private static Vec3 nearest(AABB box, Vec3 to) {
        return new Vec3(Math.clamp(to.x, box.minX, box.maxX), Math.clamp(to.y, box.minY, box.maxY), Math.clamp(to.z, box.minZ, box.maxZ));
    }

    /** Whether a block of the world stands between. Other bodies don't count. */
    private static boolean walled(ServerLevel level, Vec3 from, Vec3 to) {
        BlockHitResult hit = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, CollisionContext.empty()));
        return hit.getType() != HitResult.Type.MISS && SableBridge.bodyAt(level, hit.getBlockPos()) == null;
    }
}
