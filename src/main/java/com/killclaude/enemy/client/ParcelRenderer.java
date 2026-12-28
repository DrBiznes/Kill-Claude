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
    private static final int PAPER = 0xC09355, TAPE = 0xE9DCC3, RIM = 0x33220F, SAND = 0xC9AE74, WET = 0x9C8250;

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
        if (parcel.isSand()) {
            // A ball: a cube with its corners cut by a thinner, wider one each way.
            VertexConsumer sand = buffers.getBuffer(KcRenderTypes.SOLID);
            float cut = HALF * 0.65f;
            box(sand, pose, HALF, cut, cut, WET, 255);
            box(sand, pose, cut, HALF, cut, WET, 255);
            box(sand, pose, cut, cut, HALF, WET, 255);
            box(sand, pose, HALF * 0.85f, HALF * 0.85f, HALF * 0.85f, SAND, 255);
            poseStack.popPose();
            return;
        }
        box(buffers.getBuffer(KcRenderTypes.GLOW), pose, HALF + 0.04f, HALF + 0.04f, HALF + 0.04f, RIM, 220);
        VertexConsumer solid = buffers.getBuffer(KcRenderTypes.SOLID);
        box(solid, pose, HALF, HALF, HALF, PAPER, 255);
        box(solid, pose, HALF + 0.01f, HALF + 0.01f, 0.06f, TAPE, 255);
        box(solid, pose, 0.06f, HALF + 0.015f, HALF + 0.015f, TAPE, 255);
        poseStack.popPose();
    }

    private static void box(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, int rgb, int alpha) {
        KcRenderTypes.box(buffer, pose, -x, -y, -z, x, y, z, rgb, alpha);
    }

    @Override
    public ResourceLocation getTextureLocation(ParcelEntity parcel) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
