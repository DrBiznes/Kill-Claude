package com.killclaude.rooms.sand.client;

import com.killclaude.rooms.sand.SandModule;
import com.killclaude.rooms.sand.SandWheel;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;

/** The wheel is a block's model (art/blocks/sand_wheel.py), turned about its own middle. */
public class SandWheelRenderer extends EntityRenderer<SandWheel> {
    private final BlockRenderDispatcher blocks;

    public SandWheelRenderer(EntityRendererProvider.Context context) {
        super(context);
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(SandWheel wheel, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0, wheel.getBbHeight() / 2, 0);
        // The model looks north.
        pose.mulPose(Axis.YP.rotationDegrees(180 - wheel.getYRot()));
        pose.mulPose(Axis.ZP.rotationDegrees(wheel.angle(partialTick)));
        pose.translate(-0.5, -0.5, -0.5);
        blocks.renderSingleBlock(SandModule.WHEEL_LOOK.get().defaultBlockState(), pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(wheel, yaw, partialTick, pose, buffers, light);
    }

    @Override
    protected boolean shouldShowName(SandWheel wheel) {
        return false;
    }

    @Override
    public ResourceLocation getTextureLocation(SandWheel wheel) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
