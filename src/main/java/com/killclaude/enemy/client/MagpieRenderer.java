package com.killclaude.enemy.client;

import com.killclaude.enemy.boss.MagpieEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;

/** The Magpie, with as many golden things in its cage ({@code gold_1} to {@code gold_3}) as it has grabbed. */
public class MagpieRenderer extends BossRenderer<MagpieEntity> {
    public MagpieRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    @Override
    public void preRender(PoseStack poseStack, MagpieEntity magpie, BakedGeoModel model, @Nullable MultiBufferSource bufferSource, @Nullable VertexConsumer buffer,
            boolean isReRender, float partialTick, int packedLight, int packedOverlay, int colour) {
        int gold = magpie.shownGold();
        for (int i = 1; i <= 3; i++) {
            boolean gone = i > gold;
            model.getBone("gold_" + i).ifPresent(bone -> bone.setHidden(gone));
        }
        super.preRender(poseStack, magpie, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, colour);
    }
}
