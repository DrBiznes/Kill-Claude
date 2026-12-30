package com.killclaude.rooms.content.frontier.hidden.short_fuse.client;

import com.killclaude.rooms.content.frontier.hidden.short_fuse.FuseStick;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.TntMinecartRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Blocks;

/** A stand-in until the stick has a model: a small block of TNT that flashes, faster as the fuse runs out. */
public class StickRenderer extends EntityRenderer<FuseStick> {
    private final BlockRenderDispatcher blocks;

    public StickRenderer(EntityRendererProvider.Context context) {
        super(context);
        blocks = context.getBlockRenderDispatcher();
        shadowRadius = 0.2f;
    }

    @Override
    public void render(FuseStick stick, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        float size = 0.45f;
        pose.translate(0, size / 2, 0);
        pose.scale(size, size, size);
        pose.mulPose(Axis.YP.rotationDegrees(-90));
        pose.translate(-0.5f, -0.5f, 0.5f);
        pose.mulPose(Axis.YP.rotationDegrees(90));
        int fuse = stick.fuse();
        TntMinecartRenderer.renderWhiteSolidBlock(blocks, Blocks.TNT.defaultBlockState(), pose, buffers, light, fuse / (fuse < 20 ? 2 : 5) % 2 == 0);
        pose.popPose();
        super.render(stick, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(FuseStick stick) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
