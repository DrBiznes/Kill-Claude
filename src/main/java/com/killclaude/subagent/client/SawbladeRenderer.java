package com.killclaude.subagent.client;

import com.killclaude.KcIds;
import com.killclaude.ranch.sewing.client.GrandLook;
import com.killclaude.subagent.SawbladeEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.Color;

/** The Sawblade's saw, spinning upright with its face to the thrower. */
final class SawbladeRenderer extends GeoEntityRenderer<SawbladeEntity> {
    private static final ShapeSkins SKINS = new ShapeSkins("saw");

    SawbladeRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(KcIds.id("subagent_saw")));
    }

    @Override
    public Color getRenderColor(SawbladeEntity saw, float partialTick, int light) {
        return Color.ofOpaque(GrandLook.tint(saw));
    }

    @Override
    public ResourceLocation getTextureLocation(SawbladeEntity saw) {
        return SKINS.of(saw.skin());
    }

    @Override
    protected void applyRotations(SawbladeEntity saw, PoseStack pose, float age, float yaw, float partialTick, float scale) {
        // The disc stands upright and its own animation spins it. The model has its middle that high above its feet.
        pose.mulPose(Axis.YP.rotationDegrees(-saw.getYRot()));
        pose.scale(saw.big(), saw.big(), saw.big());
        pose.translate(0, -11 / 16.0, 0);
    }
}
