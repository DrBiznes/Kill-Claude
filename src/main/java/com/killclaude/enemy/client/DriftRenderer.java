package com.killclaude.enemy.client;

import com.killclaude.enemy.DriftEntity;
import com.killclaude.enemy.EnemyState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Lays the stand-in on its belly. The penguin's own animations do that, so this goes when its model comes (docs/ENEMIES.md §8). */
public class DriftRenderer extends KcEnemyRenderer<DriftEntity> {
    public DriftRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    @Override
    protected void applyRotations(DriftEntity drift, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        super.applyRotations(drift, poseStack, ageInTicks, rotationYaw, partialTick, nativeScale);
        if (drift.getEnemyState() != EnemyState.ATTACK && drift.getEnemyState() != EnemyState.STUNNED) return;
        poseStack.translate(0, 0.3, drift.getBbHeight() * 0.4);
        poseStack.mulPose(Axis.XP.rotationDegrees(-90));
    }
}
