package com.killclaude.enemy.client;

import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.KiteEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Turned along its line while it dives. */
public class KiteRenderer extends KcEnemyRenderer<KiteEntity> {
    public KiteRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    @Override
    protected void applyRotations(KiteEntity kite, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        super.applyRotations(kite, poseStack, ageInTicks, rotationYaw, partialTick, nativeScale);
        if (kite.getEnemyState() != EnemyState.ATTACK) return;
        poseStack.translate(0, kite.getBbHeight() * 0.5, 0);
        poseStack.mulPose(Axis.XP.rotationDegrees(-kite.getXRot()));
        poseStack.translate(0, -kite.getBbHeight() * 0.5, 0);
    }
}
