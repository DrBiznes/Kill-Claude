package com.killclaude.rooms.text.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.rooms.text.FloatingTextEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Matrix4f;

/** A request to Claude and his answer, as in a chat with him: what was asked on the right, and below it what he said, with his star. */
final class ChatBubbles {
    private ChatBubbles() {}

    /** The longest line, in font pixels. */
    private static final int WRAP = 112;
    private static final int LINE = 10, PAD_X = 6, PAD_Y = 5, GAP = 4, STAR = 7, STAR_GAP = 5;
    /** How far the two are pushed apart sideways when they are about as wide. */
    private static final int STAGGER = 12;
    /** What lies on a bubble hangs this far in front of it, so the two don't flicker. */
    private static final float ON_TOP = 0.35f;

    private record Bubble(List<FormattedCharSequence> lines, int indent, int wide, int high) {
        static Bubble of(Font font, Component text, int indent) {
            List<FormattedCharSequence> lines = font.split(text, WRAP);
            int longest = 0;
            for (FormattedCharSequence line : lines) longest = Math.max(longest, font.width(line));
            return new Bubble(lines, indent, longest + indent + PAD_X * 2, lines.size() * LINE - 1 + PAD_Y * 2);
        }

        void draw(Font font, int x, int y, int colour, float alpha, Matrix4f at, Matrix4f onTop, MultiBufferSource buffers) {
            FloatingBox.rounded(buffers.getBuffer(RenderType.textBackground()), at, x, y, wide, high, FloatingBox.fade(colour, alpha));
            for (int i = 0; i < lines.size(); i++) {
                font.drawInBatch(lines.get(i), x + PAD_X + indent, y + PAD_Y + i * LINE, FloatingBox.fade(Ui.SLATE, alpha), false, onTop, buffers, Font.DisplayMode.POLYGON_OFFSET, 0, LightTexture.FULL_BRIGHT);
            }
        }
    }

    /** Round the point the pose is at. */
    static void draw(Font font, FloatingTextEntity text, PoseStack pose, MultiBufferSource buffers, double far, float alpha) {
        Bubble ask = Bubble.of(font, text.ask(), 0), reply = Bubble.of(font, Fonts.voice(text.reply()), STAR + STAR_GAP);
        int wide = Math.max(Math.max(ask.wide, reply.wide), Math.min(ask.wide, reply.wide) + STAGGER), left = -wide / 2, below = ask.high + GAP;
        pose.pushPose();
        Matrix4f at = FloatingBox.face(pose, far, -(below + reply.high) / 2f), onTop = new Matrix4f(at).translate(0, 0, ON_TOP);
        ask.draw(font, left + wide - ask.wide, 0, Ui.OAT, alpha, at, onTop, buffers);
        reply.draw(font, left, below, Ui.IVORY, alpha, at, onTop, buffers);
        FloatingBox.pixels(buffers.getBuffer(RenderType.textBackground()), onTop, FloatingBox.STAR, left + PAD_X, below + PAD_Y, FloatingBox.fade(text.forged() ? Ui.PLATE : Ui.CLAY, alpha));
        pose.popPose();
    }
}
