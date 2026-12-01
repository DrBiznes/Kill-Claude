package com.killclaude.combat.arsenal.client;

import com.killclaude.combat.thrown.ChakramEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * A Chakram in flight, any tier: the item it was thrown from, lying almost flat, banked into its
 * course, spinning fast and drawn full-bright so it reads against dark rooms. It grows a little with
 * every bounce and pulses while it's in the catch window. Placeholder until each tier has a model.
 */
final class ChakramRenderer extends EntityRenderer<ChakramEntity> {
    private final ItemRenderer items;

    ChakramRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.items = context.getItemRenderer();
    }

    @Override
    public void render(ChakramEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        ItemStack stack = entity.stack();
        if (stack.isEmpty()) return;
        pose.pushPose();
        pose.translate(0, 0.12, 0);
        Vec3 v = entity.getDeltaMovement();
        if (v.horizontalDistanceSqr() > 1e-4) {
            // Face the course, then tip the leading edge up a touch: a thrown disc, not a coaster.
            pose.mulPose(Axis.YP.rotationDegrees((float) (Mth.atan2(v.x, v.z) * Mth.RAD_TO_DEG)));
            pose.mulPose(Axis.XP.rotationDegrees(-12f));
        }
        pose.mulPose(Axis.XP.rotationDegrees(90));
        float t = entity.tickCount + partialTick;
        pose.mulPose(Axis.ZP.rotationDegrees(t * (entity.isReturning() ? -62f : 62f)));
        float scale = 0.95f + 0.08f * Math.min(entity.bounces(), 4);
        if (entity.inCatchWindow()) scale *= 1.15f + 0.1f * Mth.sin(t * 1.6f);
        pose.scale(scale, scale, scale);
        items.renderStatic(stack, ItemDisplayContext.FIXED, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, pose, buffers,
                entity.level(), entity.getId());
        pose.popPose();
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ChakramEntity entity) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
