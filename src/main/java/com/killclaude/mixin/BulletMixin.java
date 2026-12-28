package com.killclaude.mixin;

import com.killclaude.combat.weapon.KitTargeting;
import io.redspace.irons_artifice.entity.Bullet;
import java.util.function.Predicate;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A bullet of Iron's Arms only knows boxes, so it flew right through a boss's weak spot that sticks out of its own. Here it
 * hits one like anything else: with its damage, its effects and its sound. {@code to} is already cut short by walls.
 */
@Mixin(value = Bullet.class, remap = false)
public abstract class BulletMixin {
    @Inject(method = "getEntityHitResult", at = @At("RETURN"), cancellable = true)
    private static void killclaude$weakSpots(Level level, Entity source, Vec3 from, Vec3 to, AABB area, Predicate<Entity> matching, float entityMargin, float motionMargin,
            CallbackInfoReturnable<EntityHitResult> cir) {
        if (level.isClientSide || !(source instanceof Bullet bullet)) return;
        KitTargeting.SpotHit spot = KitTargeting.spotOnTheWay(bullet.getOwner(), level, from, to, entityMargin);
        if (spot == null || !matching.test(spot.target())) return;
        EntityHitResult box = cir.getReturnValue();
        if (box == null || from.distanceToSqr(spot.at()) < from.distanceToSqr(box.getLocation())) cir.setReturnValue(new EntityHitResult(spot.target(), spot.at()));
    }
}
