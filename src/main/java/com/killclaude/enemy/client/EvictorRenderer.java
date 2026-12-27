package com.killclaude.enemy.client;

import com.killclaude.enemy.EvictorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;

/** The Sandbox's crab without its bucket, until the filing box is drawn (docs/ENEMIES.md §8). Then this goes. */
public class EvictorRenderer extends KcEnemyRenderer<EvictorEntity> {
    public EvictorRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    @Override
    public void preRender(PoseStack poseStack, EvictorEntity crab, BakedGeoModel model, @Nullable MultiBufferSource buffers, @Nullable VertexConsumer buffer, boolean isReRender,
                          float partialTick, int light, int overlay, int colour) {
        super.preRender(poseStack, crab, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
        model.getBone("bucket").ifPresent(bone -> bone.setHidden(true));
    }
}
