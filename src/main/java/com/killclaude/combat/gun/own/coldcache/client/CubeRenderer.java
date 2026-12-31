package com.killclaude.combat.gun.own.coldcache.client;

import com.killclaude.combat.gun.own.client.ModelShotRenderer;
import com.killclaude.combat.gun.own.coldcache.ColdCache;
import com.killclaude.combat.gun.own.coldcache.CubeShot;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;

/** The ice cube, tumbling end over end. */
final class CubeRenderer extends ModelShotRenderer<CubeShot> {
    CubeRenderer(EntityRendererProvider.Context context) {
        super(context, ColdCache.GUN, "cube", 1, 0);
    }

    @Override
    protected void draw(CubeShot shot, float age, float partial, PoseStack pose, MultiBufferSource buffers) {
        pose.mulPose(Axis.XP.rotationDegrees(age * 27));
        pose.mulPose(Axis.YP.rotationDegrees(age * 19 + shot.getId() * 40));
        pose.scale(2.4f, 2.4f, 2.4f);
        model.draw(pose, buffers, LightTexture.FULL_BRIGHT);
    }
}
