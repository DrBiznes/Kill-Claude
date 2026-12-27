package com.killclaude.enemy.client;

import com.killclaude.enemy.RaceConditionEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/** One model for both halves: the second is turned inside out, left for right. */
public class RaceConditionRenderer extends KcEnemyRenderer<RaceConditionEntity> {
    public RaceConditionRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    @Override
    protected void applyRotations(RaceConditionEntity half, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        super.applyRotations(half, poseStack, ageInTicks, rotationYaw, partialTick, nativeScale);
        if (half.isMirrored()) poseStack.scale(-1, 1, 1);
    }

    /** Mirrored, its faces run the other way round, so both sides are drawn. */
    @Override
    public @Nullable RenderType getRenderType(RaceConditionEntity half, ResourceLocation texture, @Nullable MultiBufferSource buffers, float partialTick) {
        return ghost ? super.getRenderType(half, texture, buffers, partialTick) : RenderType.entityCutoutNoCull(texture);
    }
}
