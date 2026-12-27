package com.killclaude.rooms.hook.client;

import com.killclaude.rooms.hook.HandleEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** A thick bar on two feet, put together from blocks until it has a model of its own. Orange and lit while it can be pulled, gray while it can't. */
public class HandleRenderer extends EntityRenderer<HandleEntity> {
    private static final BlockState ON = Blocks.ORANGE_CONCRETE.defaultBlockState(), OFF = Blocks.GRAY_CONCRETE.defaultBlockState(), PLATE = Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState();
    private final BlockRenderDispatcher blocks;

    public HandleRenderer(EntityRendererProvider.Context context) {
        super(context);
        blocks = context.getBlockRenderDispatcher();
    }

    @Override
    public void render(HandleEntity handle, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0, handle.getBbHeight() / 2, 0);
        // Its front is +z from here on.
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        BlockState bar = handle.isReady() ? ON : OFF;
        int lit = handle.isReady() ? LightTexture.FULL_BRIGHT : light;
        box(pose, buffers, PLATE, light, -0.75f, -0.4f, -0.5f, 1.5f, 0.8f, 0.12f);
        box(pose, buffers, bar, lit, -0.6f, -0.14f, -0.4f, 0.26f, 0.28f, 0.5f);
        box(pose, buffers, bar, lit, 0.34f, -0.14f, -0.4f, 0.26f, 0.28f, 0.5f);
        box(pose, buffers, bar, lit, -0.6f, -0.14f, 0.1f, 1.2f, 0.28f, 0.28f);
        pose.popPose();
        super.render(handle, yaw, partialTick, pose, buffers, light);
    }

    private void box(PoseStack pose, MultiBufferSource buffers, BlockState look, int light, float x, float y, float z, float w, float h, float d) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale(w, h, d);
        blocks.renderSingleBlock(look, pose, buffers, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    @Override
    protected boolean shouldShowName(HandleEntity handle) {
        return false;
    }

    @Override
    public ResourceLocation getTextureLocation(HandleEntity handle) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
