package com.killclaude.enemy.client;

import com.killclaude.enemy.ParcelEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;

/** A brown paper parcel with two strips of tape, turning over as it flies. Its circle on the floor is a telegraph like any other. */
public class ParcelRenderer extends EntityRenderer<ParcelEntity> {
    private static final float HALF = ParcelEntity.SIZE * 0.5f;
    private static final int PAPER = 0xC09355, TAPE = 0xE9DCC3, RIM = 0x33220F;

    public ParcelRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.shadowRadius = 0.3f;
    }

    @Override
    public void render(ParcelEntity parcel, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float age = parcel.tickCount + partialTick;
        poseStack.pushPose();
        poseStack.translate(0, HALF, 0);
        poseStack.mulPose(Axis.YP.rotationDegrees(age * 9));
        poseStack.mulPose(Axis.XP.rotationDegrees(age * 14));
        PoseStack.Pose pose = poseStack.last();
        box(buffers.getBuffer(KcRenderTypes.GLOW), pose, HALF + 0.04f, HALF + 0.04f, HALF + 0.04f, RIM, 220);
        VertexConsumer solid = buffers.getBuffer(KcRenderTypes.SOLID);
        box(solid, pose, HALF, HALF, HALF, PAPER, 255);
        box(solid, pose, HALF + 0.01f, HALF + 0.01f, 0.06f, TAPE, 255);
        box(solid, pose, 0.06f, HALF + 0.015f, HALF + 0.015f, TAPE, 255);
        poseStack.popPose();
    }

    private static void box(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, int rgb, int alpha) {
        side(buffer, pose, rgb, 0.8f, alpha, -x, -y, -z, -x, -y, z, -x, y, z, -x, y, -z);
        side(buffer, pose, rgb, 0.8f, alpha, x, -y, -z, x, y, -z, x, y, z, x, -y, z);
        side(buffer, pose, rgb, 0.62f, alpha, -x, -y, -z, x, -y, -z, x, -y, z, -x, -y, z);
        side(buffer, pose, rgb, 1f, alpha, -x, y, -z, -x, y, z, x, y, z, x, y, -z);
        side(buffer, pose, rgb, 0.9f, alpha, -x, -y, -z, -x, y, -z, x, y, -z, x, -y, -z);
        side(buffer, pose, rgb, 0.9f, alpha, -x, -y, z, x, -y, z, x, y, z, -x, y, z);
    }

    private static void side(VertexConsumer buffer, PoseStack.Pose pose, int rgb, float shade, int alpha, float x0, float y0, float z0, float x1, float y1, float z1,
                             float x2, float y2, float z2, float x3, float y3, float z3) {
        KcRenderTypes.quad(buffer, pose, x0, y0, z0, x1, y1, z1, x2, y2, z2, x3, y3, z3,
                (int) ((rgb >> 16 & 0xFF) * shade), (int) ((rgb >> 8 & 0xFF) * shade), (int) ((rgb & 0xFF) * shade), alpha);
    }

    @Override
    public ResourceLocation getTextureLocation(ParcelEntity parcel) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
