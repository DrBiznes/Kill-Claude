package com.killclaude.enemy.client;

import com.killclaude.enemy.CrawlerEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Turned with its belly to the wall it hangs on, head down. On its back once it fell off. */
public class CrawlerRenderer extends KcEnemyRenderer<CrawlerEntity> {
    public CrawlerRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    @Override
    protected void applyRotations(CrawlerEntity crawler, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        super.applyRotations(crawler, poseStack, ageInTicks, rotationYaw, partialTick, nativeScale);
        if (crawler.wall() != null) {
            // It faces away from the wall, so the wall is behind it.
            poseStack.translate(0, crawler.getBbHeight() * 0.5, crawler.getBbWidth() * 0.5);
            poseStack.mulPose(Axis.XP.rotationDegrees(-90));
        } else if (crawler.isOnItsBack()) {
            poseStack.translate(0, crawler.getBbHeight(), 0);
            poseStack.mulPose(Axis.ZP.rotationDegrees(180));
        }
    }
}
