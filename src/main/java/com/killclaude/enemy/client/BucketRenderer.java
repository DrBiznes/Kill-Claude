package com.killclaude.enemy.client;

import com.killclaude.enemy.BucketEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;

/** Without its bucket once that is knocked off: there is a whole crab under it. */
public class BucketRenderer extends KcEnemyRenderer<BucketEntity> {
    public BucketRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    @Override
    public void preRender(PoseStack poseStack, BucketEntity crab, BakedGeoModel model, @Nullable MultiBufferSource buffers, @Nullable VertexConsumer buffer, boolean isReRender,
                          float partialTick, int light, int overlay, int colour) {
        super.preRender(poseStack, crab, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
        model.getBone("bucket").ifPresent(bone -> bone.setHidden(crab.isBare()));
    }
}
