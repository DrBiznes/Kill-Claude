package com.killclaude.enemy.client;

import com.killclaude.combat.ProjectileColor;
import com.killclaude.enemy.boss.MarkEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;

/** A big exclamation mark that looks at you: purple while it can be hit back, gold on its way home. */
final class MarkRenderer extends EntityRenderer<MarkEntity> {
    private static final int GOLD = 0xFFD23C;
    private static final float PIXEL = 0.18f;

    MarkRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(MarkEntity mark, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = mark.tickCount + partialTick;
        int rgb = mark.isGoingBack() ? GOLD : ProjectileColor.PURPLE.rgb;
        pose.pushPose();
        pose.translate(0, mark.getBbHeight() / 2, 0);
        pose.mulPose(Axis.YP.rotationDegrees(180 - entityRenderDispatcher.camera.getYRot()));
        pose.mulPose(Axis.ZP.rotationDegrees(mark.isGoingBack() ? age * 40 : Mth.sin(age * 0.35f) * 12));
        Glyphs.draw(Glyphs.EXCLAMATION, buffers.getBuffer(KcRenderTypes.SOLID), pose.last(), PIXEL, rgb);
        float glow = 0.75f + 0.06f * Mth.sin(age * 0.5f);
        Glyphs.box(buffers.getBuffer(KcRenderTypes.GLOW), pose.last(), -glow * 0.6f, -glow, -0.25f, glow * 0.6f, glow, 0.25f, rgb, 60, false);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(MarkEntity mark) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
