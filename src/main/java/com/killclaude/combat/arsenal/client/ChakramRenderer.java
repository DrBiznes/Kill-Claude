package com.killclaude.combat.arsenal.client;

import com.killclaude.combat.thrown.ChakramEntity;
import com.killclaude.combat.thrown.ThrownModule;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** The Chakram in flight: its item, lying flat and spinning fast. Placeholder until it has a model. */
final class ChakramRenderer extends EntityRenderer<ChakramEntity> {
    private final ItemRenderer items;

    ChakramRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.items = context.getItemRenderer();
    }

    @Override
    public void render(ChakramEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.translate(0, 0.1, 0);
        pose.mulPose(Axis.XP.rotationDegrees(90));
        float spin = (entity.tickCount + partialTick) * (entity.isReturning() ? -50f : 50f);
        pose.mulPose(Axis.ZP.rotationDegrees(spin));
        pose.scale(0.9f, 0.9f, 0.9f);
        items.renderStatic(new ItemStack(ThrownModule.CHAKRAM.get()), ItemDisplayContext.FIXED, light,
                OverlayTexture.NO_OVERLAY, pose, buffers, entity.level(), entity.getId());
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ChakramEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
