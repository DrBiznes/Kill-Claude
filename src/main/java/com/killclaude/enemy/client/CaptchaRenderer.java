package com.killclaude.enemy.client;

import com.killclaude.enemy.CaptchaEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;

/** Its panels are lit until they are hit in their turn. */
public class CaptchaRenderer extends KcEnemyRenderer<CaptchaEntity> {
    public CaptchaRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    @Override
    public void preRender(PoseStack poseStack, CaptchaEntity captcha, BakedGeoModel model, @Nullable MultiBufferSource buffers, @Nullable VertexConsumer buffer, boolean isReRender,
                          float partialTick, int light, int overlay, int colour) {
        super.preRender(poseStack, captcha, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
        for (int i = 0; i < CaptchaEntity.PANELS; i++) {
            boolean lit = i >= captcha.solved();
            model.getBone("panel_" + (i + 1) + "_lit").ifPresent(bone -> bone.setHidden(!lit));
        }
    }
}
