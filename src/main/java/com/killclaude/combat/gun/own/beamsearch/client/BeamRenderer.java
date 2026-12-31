package com.killclaude.combat.gun.own.beamsearch.client;

import com.killclaude.combat.gun.own.beamsearch.BeamSearchTuning;
import com.killclaude.combat.gun.shot.client.ShotRenderer;
import com.killclaude.combat.gun.own.beamsearch.BeamShot;
import com.killclaude.enemy.client.KcRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Beam Search's light: a bright thread in a shell of our colour, from the gun to the first thing in its shooter's line of sight. It is worked out
 * here, each frame, from where the shooter looks now, so it never lags behind the hand. What it hurts is the server's business.
 */
final class BeamRenderer extends EntityRenderer<BeamShot> {
    BeamRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @Override
    public boolean shouldRender(BeamShot shot, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(BeamShot shot, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || !(mc.level.getEntity(shot.shooterId()) instanceof LivingEntity shooter)) return;
        Vec3 eye = shooter.getEyePosition(partial), look = shooter.getViewVector(partial), far = eye.add(look.scale(BeamSearchTuning.BEAM_RANGE));
        HitResult wall = mc.level.clip(new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, shooter));
        Vec3 end = wall.getType() == HitResult.Type.MISS ? far : wall.getLocation();
        double nearest = end.distanceToSqr(eye);
        for (Entity e : mc.level.getEntities(shooter, new AABB(eye, end).inflate(1), e -> e instanceof LivingEntity && !(e instanceof Player) && e.isAlive())) {
            Vec3 met = e.getBoundingBox().inflate(BeamSearchTuning.BEAM_WIDE).clip(eye, end).orElse(null);
            if (met != null && met.distanceToSqr(eye) < nearest) {
                nearest = met.distanceToSqr(eye);
                end = met;
            }
        }
        // Out of the gun, not out of the eye: lower right in one's own view, at the hand for everybody else.
        boolean own = shooter == mc.player && mc.options.getCameraType().isFirstPerson();
        Vec3 side = look.cross(new Vec3(0, 1, 0)).normalize(), up = side.cross(look);
        Vec3 muzzle = eye.add(look.scale(own ? 0.9 : 1)).add(side.scale(own ? 0.26 : 0.35)).add(up.scale(own ? -0.2 : -0.35));
        Vec3 line = end.subtract(muzzle), from = muzzle.subtract(shot.getPosition(partial));
        float length = (float) line.length(), age = shot.tickCount + partial;
        float thin = 0.022f, wide = 0.06f + 0.02f * Mth.sin(age * 1.9f);

        pose.pushPose();
        pose.translate(from.x, from.y, from.z);
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(line.x, line.z)));
        pose.mulPose(Axis.XP.rotation((float) -Mth.atan2(line.y, line.horizontalDistance())));
        pose.mulPose(Axis.ZP.rotationDegrees(age * 20));
        KcRenderTypes.box(buffers.getBuffer(KcRenderTypes.SOLID), pose.last(), -thin, -thin, 0, thin, thin, length, 0xD8FFFA, 255);
        var glow = buffers.getBuffer(KcRenderTypes.GLOW);
        KcRenderTypes.box(glow, pose.last(), -wide, -wide, 0, wide, wide, length, ShotRenderer.TEAL, 120);
        float spark = 0.16f + 0.05f * Mth.sin(age * 2.7f);
        KcRenderTypes.box(glow, pose.last(), -spark, -spark, length - spark, spark, spark, length + spark, ShotRenderer.TEAL, 170);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(BeamShot shot) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
