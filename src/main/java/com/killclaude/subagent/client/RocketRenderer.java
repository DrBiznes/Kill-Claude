package com.killclaude.subagent.client;

import com.killclaude.KcIds;
import com.killclaude.ranch.sewing.client.GrandLook;
import com.killclaude.subagent.RocketEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.Color;

/** The Rocket's rocket, nose first. */
final class RocketRenderer extends GeoEntityRenderer<RocketEntity> {
    private static final ShapeSkins SKINS = new ShapeSkins("rocket");

    RocketRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(KcIds.id("subagent_rocket")));
    }

    @Override
    public Color getRenderColor(RocketEntity rocket, float partialTick, int light) {
        return Color.ofOpaque(GrandLook.tint(rocket));
    }

    @Override
    public ResourceLocation getTextureLocation(RocketEntity rocket) {
        return SKINS.of(rocket.skin());
    }

    @Override
    protected void applyRotations(RocketEntity rocket, PoseStack pose, float age, float yaw, float partialTick, float scale) {
        pose.mulPose(Axis.YP.rotationDegrees(180 - Mth.rotLerp(partialTick, rocket.yRotO, rocket.getYRot())));
        pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partialTick, rocket.xRotO, rocket.getXRot())));
    }
}
