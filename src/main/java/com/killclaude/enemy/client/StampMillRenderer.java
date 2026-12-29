package com.killclaude.enemy.client;

import com.killclaude.enemy.boss.StampMillEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;

/** The Stamp Mill: of {@code crack_1} to {@code crack_5} only the cracked stamp's is seen, and none while every stamp lets a blast in. */
public class StampMillRenderer extends BossRenderer<StampMillEntity> {
    public StampMillRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    @Override
    public void preRender(PoseStack poseStack, StampMillEntity mill, BakedGeoModel model, @Nullable MultiBufferSource bufferSource, @Nullable VertexConsumer buffer,
            boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        int cracked = mill.cracked();
        for (int i = 0; i < StampMillEntity.STAMPS; i++) {
            boolean hidden = i != cracked;
            model.getBone("crack_" + (i + 1)).ifPresent(bone -> bone.setHidden(hidden));
        }
        super.preRender(poseStack, mill, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
    }
}
