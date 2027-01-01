package com.killclaude.rooms.text.client;

import com.killclaude.client.hud.Ui;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/** The box all floating text hangs in: one of the UI's own (docs/HUD_AND_UI.md §1), turned to whoever looks. Full bright, hidden behind walls. */
public final class FloatingBox {
    private FloatingBox() {}

    /** Blocks per font pixel, close by. */
    private static final float PIXEL = 1 / 48f;
    /** It keeps its size on screen from this distance on, until it is {@code GROWN} times as big. */
    private static final double GROW_FROM = 7;
    private static final float GROWN = 1.8f;

    /**
     * How solid it is from {@code far} blocks away: it goes from {@code fadeFrom} to {@code gone}, and right before the eyes.
     *
     * @return 0 if it should not be drawn at all
     */
    public static float alpha(double far, double fadeFrom, double gone) {
        float alpha = (float) (Mth.clamp((gone - far) / (gone - fadeFrom), 0, 1) * Mth.clamp((far - 0.5) / 0.7, 0, 1));
        // The font draws anything fainter than this at full strength.
        return alpha < 0.05f ? 0 : alpha;
    }

    /** Turns the pose to whoever looks, in font pixels, {@code top} of them down from the point it is at. */
    static Matrix4f face(PoseStack pose, double far, float top) {
        pose.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        float scale = PIXEL * Mth.clamp((float) (far / GROW_FROM), 1, GROWN);
        pose.scale(scale, -scale, scale);
        pose.translate(0, top, 0);
        return pose.last().pose();
    }

    /**
     * Draws the box round the point the pose is at, in font pixels: x to the right from its middle, y down from {@code top}.
     *
     * @param inside draws what is in it, with y down from the box's own upper edge
     */
    public static void draw(PoseStack pose, MultiBufferSource buffers, double far, int halfWide, float top, int high, float alpha, Consumer<Matrix4f> inside) {
        pose.pushPose();
        Matrix4f at = face(pose, far, top);
        VertexConsumer box = buffers.getBuffer(RenderType.textBackground());
        int edge = fade(Ui.EDGE, alpha), fill = fade(Ui.SLATE, alpha * 0.92f);
        fill(box, at, -halfWide, 0, halfWide, high, fill);
        fill(box, at, -halfWide - 1, -1, halfWide + 1, 0, edge);
        fill(box, at, -halfWide - 1, high, halfWide + 1, high + 1, edge);
        fill(box, at, -halfWide - 1, 0, -halfWide, high, edge);
        fill(box, at, halfWide, 0, halfWide + 1, high, edge);
        inside.accept(at);
        pose.popPose();
    }

    /** One line. The offset mode lifts the letters off the box, as vanilla's own text displays do. */
    public static void write(Font font, Component line, float x, float y, int argb, Matrix4f at, MultiBufferSource buffers) {
        font.drawInBatch(line, x, y, argb, false, at, buffers, Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
    }

    public static int fade(int argb, float alpha) {
        return Math.round((argb >>> 24) * alpha) << 24 | argb & 0xFFFFFF;
    }

    /** How much the first rows of a bubble are shorter on each side: its round corners. */
    private static final int[] ROUND = {3, 2, 1};

    /** The paper of a chat bubble, with round corners. */
    public static void rounded(VertexConsumer box, Matrix4f at, int x, int y, int wide, int high, int argb) {
        for (int i = 0; i < ROUND.length; i++) {
            fill(box, at, x + ROUND[i], y + i, x + wide - ROUND[i], y + i + 1, argb);
            fill(box, at, x + ROUND[i], y + high - i - 1, x + wide - ROUND[i], y + high - i, argb);
        }
        fill(box, at, x, y + ROUND.length, x + wide, y + high - ROUND.length, argb);
    }

    /** Claude's star, seven by seven. */
    public static final String[] STAR = {"...#...", ".#.#.#.", "..###..", "#######", "..###..", ".#.#.#.", "...#..."};

    /** A small drawing in one colour, a pixel for each {@code #}. */
    public static void pixels(VertexConsumer box, Matrix4f at, String[] drawing, int x, int y, int argb) {
        for (int row = 0; row < drawing.length; row++) for (int i = 0; i < drawing[row].length(); i++) {
            if (drawing[row].charAt(i) == '#') fill(box, at, x + i, y + row, x + i + 1, y + row + 1, argb);
        }
    }

    public static void fill(VertexConsumer box, Matrix4f at, float x0, float y0, float x1, float y1, int argb) {
        box.addVertex(at, x0, y0, 0).setColor(argb).setLight(LightTexture.FULL_BRIGHT);
        box.addVertex(at, x0, y1, 0).setColor(argb).setLight(LightTexture.FULL_BRIGHT);
        box.addVertex(at, x1, y1, 0).setColor(argb).setLight(LightTexture.FULL_BRIGHT);
        box.addVertex(at, x1, y0, 0).setColor(argb).setLight(LightTexture.FULL_BRIGHT);
    }
}
