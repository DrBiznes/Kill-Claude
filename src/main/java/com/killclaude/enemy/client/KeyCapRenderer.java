package com.killclaude.enemy.client;

import com.killclaude.enemy.boss.KeyCapEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;

/** A keyboard key drawn in code until its model is made: a white shadow that fills up, then the key with its letter on all sides. */
final class KeyCapRenderer extends EntityRenderer<KeyCapEntity> {
    private static final int SKIRT = 0xB9B2A4, CAP = 0xF2ECDF, INK = 0xFF3A3531;
    private static final float HALF = KeyCapEntity.SIZE / 2, TOP = KeyCapEntity.HEIGHT, INSET = 0.18f, DROP = 15;

    KeyCapRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(KeyCapEntity key, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = key.tickCount + partialTick;
        float left = key.isDown() ? 0 : Mth.clamp((KeyCapEntity.LANDS - age) / KeyCapEntity.FALL, 0, 1);
        if (!key.isDown()) shadow(buffers.getBuffer(KcRenderTypes.FLOOR), pose.last(), Mth.clamp(age / KeyCapEntity.LANDS, 0, 1));
        if (left >= 1) return;
        pose.pushPose();
        pose.translate(0, left * DROP, 0);
        VertexConsumer solid = buffers.getBuffer(KcRenderTypes.SOLID);
        Glyphs.box(solid, pose.last(), -HALF, 0, -HALF, HALF, 0.45f, HALF, SKIRT, 255, true);
        Glyphs.box(solid, pose.last(), -HALF + INSET, 0.45f, -HALF + INSET, HALF - INSET, TOP, HALF - INSET, CAP, 255, true);
        String legend = key.legend();
        for (int side = 0; side < 4; side++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(side * 90));
            pose.translate(0, (TOP + 0.45f) / 2, HALF - INSET + 0.01f);
            letter(legend, pose, buffers, 0.55f, 1.5f);
            pose.popPose();
        }
        pose.translate(0, TOP + 0.01f, 0);
        pose.mulPose(Axis.XP.rotationDegrees(-90));
        letter(legend, pose, buffers, 1.3f, 1.6f);
        pose.popPose();
    }

    /** @param high and wide: the most room there is for it */
    private void letter(String text, PoseStack pose, MultiBufferSource buffers, float high, float wide) {
        Font font = getFont();
        float scale = Math.min(high / 8, wide / font.width(text));
        pose.scale(scale, -scale, scale);
        font.drawInBatch(text, -(font.width(text) - 1) / 2f, -3.5f, INK, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
    }

    private static void shadow(VertexConsumer floor, PoseStack.Pose pose, float progress) {
        square(floor, pose, 0.02f, HALF + 0.08f, 12, 12, 20, 125);
        square(floor, pose, 0.025f, HALF, 255, 255, 255, 60);
        square(floor, pose, 0.03f, HALF * progress, 255, 255, 255, 175);
    }

    private static void square(VertexConsumer floor, PoseStack.Pose pose, float y, float half, int r, int g, int b, int a) {
        KcRenderTypes.quad(floor, pose, -half, y, -half, -half, y, half, half, y, half, half, y, -half, r, g, b, a);
    }

    @Override
    public ResourceLocation getTextureLocation(KeyCapEntity key) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
