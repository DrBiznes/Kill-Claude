package com.killclaude.camera;

import com.killclaude.physics.SableBridge;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Where somebody aims (docs/CAMERA.md §3c). In every view of ours it is the line from their eyes along their look: seen from behind and
 * from the side each client turns its player's look onto what its crosshair is on, before every tick, and the server is sent that
 * look as always. So this is all anybody has to ask, on either side, and nothing here knows which view a player has.
 */
public final class Aim {
    private Aim() {}

    /** Where the line starts. */
    public static Vec3 from(LivingEntity who) {
        return who.getEyePosition();
    }

    /** The way it goes, one long. */
    public static Vec3 way(LivingEntity who) {
        return who.getLookAngle();
    }

    /**
     * What the crosshair is on: the first thing on the line that stops a shot, or somebody, and {@code far} along it with nothing there.
     * For what does not fly from the player's own eyes and still has to end where they aim: a pet's shot, a mark on the ground.
     */
    public static Vec3 point(LivingEntity who, double far) {
        Vec3 from = from(who), to = from.add(way(who).scale(far));
        BlockHitResult stops = SableBridge.clip(who.level(), from, to, who, body -> false);
        Vec3 end = SableBridge.toWorld(who.level(), stops.getLocation());
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(who, from, end, new AABB(from, end).inflate(1), entity -> !entity.isSpectator() && entity.isPickable(), from.distanceToSqr(end));
        return hit == null ? end : hit.getLocation();
    }
}
