package com.killclaude.enemy.client;

import com.killclaude.KcIds;
import com.killclaude.enemy.boss.SuitcaseEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/** Turned the way it slides: GeckoLib only turns living things by itself. */
final class SuitcaseRenderer extends GeoEntityRenderer<SuitcaseEntity> {
    SuitcaseRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(KcIds.id("suitcase")));
        shadowRadius = 0.45f;
    }

    @Override
    public void render(SuitcaseEntity suitcase, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-suitcase.getYRot()));
        super.render(suitcase, yaw, partialTick, pose, buffers, light);
        pose.popPose();
    }
}
