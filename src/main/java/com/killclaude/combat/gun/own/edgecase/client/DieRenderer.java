package com.killclaude.combat.gun.own.edgecase.client;

import com.killclaude.combat.gun.own.client.GunModel;
import com.killclaude.combat.gun.own.edgecase.DieShot;
import com.killclaude.combat.gun.own.edgecase.EdgeCase;
import com.killclaude.combat.gun.shot.client.ShotRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A die that tumbles, and the line it is drawing behind it. */
final class DieRenderer extends ShotRenderer<DieShot> {
    private final GunModel die = new GunModel(EdgeCase.GUN, "die");

    DieRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /** Its line ends somewhere else, so it is drawn in its true size and the die made small here. */
    @Override
    protected boolean small(DieShot shot) {
        return false;
    }

    /** The line may be seen when the die isn't. */
    @Override
    public boolean shouldRender(DieShot shot, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    protected void draw(DieShot shot, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        Vec3 at = shot.getPosition(partial), eye = entityRenderDispatcher.camera.getPosition().subtract(at), leg = shot.leg();
        if (leg.lengthSqr() > 0) EdgeCaseClient.beam(pose, buffers, leg.subtract(at), Vec3.ZERO, eye, 1.3f, 1);
        // It leaves the gun, not the eye.
        if (age < 0.7f && eye.length() < 3) return;
        float size = (float) Mth.clamp(eye.length() / 9, 0.1, 1);
        pose.scale(size, size, size);
        pose.mulPose(Axis.YP.rotationDegrees(age * 47));
        pose.mulPose(Axis.XP.rotationDegrees(age * 71));
        die.draw(pose, buffers, LightTexture.FULL_BRIGHT);
    }
}
