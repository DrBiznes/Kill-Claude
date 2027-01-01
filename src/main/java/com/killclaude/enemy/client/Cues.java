package com.killclaude.enemy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** How a boss shows what to do with it (docs/BOSSES.md §1): teal on what counts, and a few words over it. */
final class Cues {
    private Cues() {}

    static final int R = 70, G = 235, B = 215;
    private static final int TEXT_NOW = 0xFF6DF5E0, TEXT = 0xFFF4EBD6, TEXT_BACK = 0x90101418;
    private static final int SEGMENTS = 40;

    /** @param now it can be done this moment: bigger, teal, and beating */
    static void words(Component text, boolean now, float time, double up, PoseStack pose, MultiBufferSource buffers, EntityRenderDispatcher dispatcher, Font font) {
        pose.pushPose();
        pose.translate(0, up, 0);
        pose.mulPose(dispatcher.cameraOrientation());
        words(text, now, time, pose, buffers, font);
        pose.popPose();
    }

    /** The same in a space that faces the camera already, its middle at 0. */
    static void words(Component text, boolean now, float time, PoseStack pose, MultiBufferSource buffers, Font font) {
        float scale = 0.055f * (now ? 1.25f + 0.08f * Mth.sin(time * 0.35f) : 1);
        pose.pushPose();
        pose.scale(scale, -scale, scale);
        float left = -font.width(text) / 2f;
        int colour = now ? TEXT_NOW : TEXT;
        // Faint through walls, and then the full colour, as name tags do it.
        font.drawInBatch(text, left, -4, colour, false, pose.last().pose(), buffers, Font.DisplayMode.SEE_THROUGH, TEXT_BACK, LightTexture.FULL_BRIGHT);
        font.drawInBatch(text, left, -4, colour, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        pose.popPose();
    }

    /** A teal ring lying on the floor. @param slopeZ how much the floor rises for each block south */
    static void ring(float x, float y, float z, float inner, float outer, float slopeZ, int alpha, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer out = buffers.getBuffer(KcRenderTypes.FLOOR);
        for (int i = 0; i < SEGMENTS; i++) {
            float a = Mth.TWO_PI * i / SEGMENTS, b = Mth.TWO_PI * (i + 1) / SEGMENTS;
            float ca = Mth.cos(a), sa = Mth.sin(a), cb = Mth.cos(b), sb = Mth.sin(b);
            KcRenderTypes.quad(out, pose.last(),
                    x + ca * inner, y + sa * inner * slopeZ, z + sa * inner, x + ca * outer, y + sa * outer * slopeZ, z + sa * outer,
                    x + cb * outer, y + sb * outer * slopeZ, z + sb * outer, x + cb * inner, y + sb * inner * slopeZ, z + sb * inner, R, G, B, alpha);
        }
    }
}
