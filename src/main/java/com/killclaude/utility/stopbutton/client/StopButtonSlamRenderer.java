package com.killclaude.utility.stopbutton.client;

import com.killclaude.enemy.client.KcRenderTypes;
import com.killclaude.utility.stopbutton.StopButtonSlamEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;

/** A stand-in of boxes until the button has a model: a dark housing and a red cap that drops into it. */
public class StopButtonSlamRenderer extends EntityRenderer<StopButtonSlamEntity> {
    private static final int HOUSING = 0x3A3936, RIM = 0x9C9890, RED = 0xCE3E3A, SHINE = 0xF69E8E;
    /** Blocks in front of whoever pressed it. */
    private static final float AHEAD = 1.5f;

    public StopButtonSlamRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(StopButtonSlamEntity slam, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = slam.tickCount + partialTick;
        float down = Mth.clamp(age / StopButtonSlamEntity.DOWN, 0, 1);
        // At the end it shrinks into the floor.
        float size = Mth.clamp((StopButtonSlamEntity.LASTS - age) / 4, 0, 1);
        float lift = Mth.lerp(down * down, 0.75f, 0);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-slam.getYRot()));
        pose.translate(0, 0, AHEAD);
        pose.scale(size, size, size);
        VertexConsumer buffer = buffers.getBuffer(KcRenderTypes.SOLID);
        PoseStack.Pose last = pose.last();
        KcRenderTypes.box(buffer, last, -0.6f, 0.01f, -0.6f, 0.6f, 0.18f, 0.6f, HOUSING, 255);
        KcRenderTypes.box(buffer, last, -0.48f, 0.18f, -0.48f, 0.48f, 0.26f, 0.48f, RIM, 255);
        KcRenderTypes.box(buffer, last, -0.36f, 0.26f + lift, -0.36f, 0.36f, 0.48f + lift, 0.36f, RED, 255);
        KcRenderTypes.box(buffer, last, -0.28f, 0.48f + lift, -0.28f, 0.28f, 0.56f + lift, 0.28f, RED, 255);
        KcRenderTypes.box(buffer, last, -0.2f, 0.561f + lift, 0.06f, 0.0f, 0.565f + lift, 0.2f, SHINE, 255);
        pose.popPose();
        super.render(slam, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(StopButtonSlamEntity slam) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
