package com.killclaude.combat.gun.own.ducklauncher.client;

import com.killclaude.combat.gun.own.client.GunModel;
import com.killclaude.combat.gun.own.ducklauncher.DuckLauncher;
import com.killclaude.combat.gun.own.ducklauncher.DuckShot;
import com.killclaude.combat.gun.shot.client.ShotRenderer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A bath duck, beak first, that tumbles a little and looks where it goes. */
final class DuckRenderer extends ShotRenderer<DuckShot> {
    private final GunModel duck = new GunModel(DuckLauncher.GUN, "duck");

    DuckRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void draw(DuckShot shot, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        // As it leaves it is inside the shooter's own eyes, and would fill them.
        if (shot.getPosition(partial).distanceToSqr(entityRenderDispatcher.camera.getPosition()) < 2.2) return;
        Vec3 way = shot.getDeltaMovement();
        pose.mulPose(Axis.YP.rotation((float) Mth.atan2(-way.x, -way.z)));
        pose.mulPose(Axis.XP.rotation((float) Mth.atan2(way.y, way.horizontalDistance()) * 0.6f));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(age * 0.9f) * 16));
        duck.draw(pose, buffers, LightTexture.FULL_BRIGHT);
    }
}
