package com.killclaude.enemy.client;

import com.killclaude.enemy.ColdStartEntity;
import com.killclaude.enemy.EnemyState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;

/** With the block of ice round it, which shakes harder and harder before it breaks. */
public class ColdStartRenderer extends KcEnemyRenderer<ColdStartEntity> {
    private static final float WIDE = 1.15f, HIGH = 2.0f;

    public ColdStartRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    @Override
    public void render(ColdStartEntity cold, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        super.render(cold, yaw, partialTick, poseStack, buffers, light);
        if (!cold.isFrozen() || !cold.isAlive()) return;
        poseStack.pushPose();
        poseStack.mulPose(Axis.YP.rotationDegrees(-Mth.lerp(partialTick, cold.yRotO, cold.getYRot())));
        if (cold.getEnemyState() == EnemyState.TELEGRAPH) {
            float shake = cold.telegraphProgress(partialTick) * 0.05f, t = cold.tickCount + partialTick;
            poseStack.translate(Mth.sin(t * 2.9f) * shake, 0, Mth.cos(t * 3.7f) * shake);
        }
        poseStack.scale(WIDE, HIGH, WIDE);
        poseStack.translate(-0.5, 0, -0.5);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(Blocks.ICE.defaultBlockState(), poseStack, buffers, light, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
    }
}
