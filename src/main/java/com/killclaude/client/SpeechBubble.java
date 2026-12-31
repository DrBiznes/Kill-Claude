package com.killclaude.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.KeyCaps;
import com.killclaude.client.hud.Ui;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** What somebody says, over their head: the shopkeepers and the hub's people. In the look of our HUD (HUD_AND_UI §1): near-black, one pixel of clay round it, ivory letters that come one after another. */
public final class SpeechBubble {
    private SpeechBubble() {}

    /** How wide a line may be, and one that brings its own rows. */
    private static final int WIDTH = 124, WIDE = 190;
    /** How big a letter's pixel is for each block of distance, and between which distances: further off it shrinks like anything else. */
    private static final float PIXEL = 0.0055f, NEAR = 2, FAR = 8;
    /** How far towards the camera the bubble hangs, so that no price tag or gun on the counter covers it. */
    private static final float CLOSER = 0.45f;
    private static final double SEEN = 20;
    /** How far in front of a wall it stops. */
    private static final double WALL = 0.3;

    /**
     * Call it from the entity's renderer, after the entity itself.
     *
     * @param top  how high above the entity's feet its head ends
     * @param line nothing is drawn while it is empty
     * @param age  ticks since the line began
     */
    public static void draw(Entity entity, double top, String line, float age, float partialTick, PoseStack pose, MultiBufferSource buffers, EntityRenderDispatcher dispatcher, Font font) {
        draw(entity, top, line, Style.EMPTY, age, partialTick, pose, buffers, dispatcher, font);
    }

    /** Claude's own bubble: the same, in the font only he speaks in ({@link Fonts#VOICE}). */
    public static void claude(Entity entity, double top, String line, float age, float partialTick, PoseStack pose, MultiBufferSource buffers, EntityRenderDispatcher dispatcher, Font font) {
        draw(entity, top, line, Fonts.VOICE_STYLE, age, partialTick, pose, buffers, dispatcher, font);
    }

    private static void draw(Entity entity, double top, String line, Style style, float age, float partialTick, PoseStack pose, MultiBufferSource buffers, EntityRenderDispatcher dispatcher, Font font) {
        if (line.isEmpty() || dispatcher.distanceToSqr(entity) >= SEEN * SEEN) return;
        line = KeyCaps.fill(line);
        List<String> rows = font.getSplitter().splitLines(KeyCaps.glyphs(line, style), line.indexOf('\n') < 0 ? WIDTH : WIDE, Style.EMPTY).stream().map(FormattedText::getString).toList();
        int w = rows.stream().mapToInt(row -> font.width(KeyCaps.glyphs(row, style))).max().orElse(0) + 8, h = rows.size() * 10 + 6;
        pose.pushPose();
        Vec3 over = entity.getPosition(partialTick).add(0, top + 0.22, 0);
        Vec3 to = dispatcher.camera.getPosition().subtract(over);
        float closer = closer(entity, over, to);
        Vec3 at = to.scale(closer);
        float pixel = PIXEL * (1 - closer) * Mth.clamp((float) to.length(), NEAR, FAR);
        pose.translate(at.x, top + 0.22 + at.y, at.z);
        pose.mulPose(dispatcher.cameraOrientation());
        pose.scale(pixel, -pixel, pixel);
        pose.translate(-w / 2f, -h, 0);
        VertexConsumer box = buffers.getBuffer(RenderType.textBackground());
        rect(box, pose, 0, 0, w, h, 0, Ui.EDGE);
        rect(box, pose, 1, 1, w - 1, h - 1, 0.4f, Ui.SLATE);
        pose.translate(0, 0, 0.8f);
        int shown = (int) (age * 2.2f), y = 4;
        for (String row : rows) {
            if (shown <= 0) break;
            font.drawInBatch(KeyCaps.glyphs(row.substring(0, Math.min(row.length(), shown)), style), 4, y, Ui.IVORY, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
            shown -= row.length();
            y += 10;
        }
        pose.popPose();
    }

    /**
     * How far towards the camera the bubble may hang. A wall between the speaker and whoever looks stops it on the speaker's
     * side, where the wall then covers it: before, it hung in front of the wall and was read from outside the house.
     */
    private static float closer(Entity entity, Vec3 over, Vec3 to) {
        if (to.length() < 1.0e-3) return CLOSER;
        // From the head, not from over it: under a low ceiling the spot over the head is inside a block already.
        Vec3 head = over.add(0, -0.5, 0), want = over.add(to.scale(CLOSER));
        HitResult hit = entity.level().clip(new ClipContext(head, want, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, entity));
        if (hit.getType() == HitResult.Type.MISS) return CLOSER;
        return (float) (CLOSER * Mth.clamp((hit.getLocation().distanceTo(head) - WALL) / head.distanceTo(want), 0, 1));
    }

    private static void rect(VertexConsumer box, PoseStack pose, float x0, float y0, float x1, float y1, float z, int colour) {
        for (float[] p : new float[][] {{x0, y0}, {x0, y1}, {x1, y1}, {x1, y0}})
            box.addVertex(pose.last(), p[0], p[1], z).setColor(colour).setLight(LightTexture.FULL_BRIGHT);
    }
}
