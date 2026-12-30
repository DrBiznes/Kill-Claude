package com.killclaude.world.hub.gate.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;

/**
 * What is inside the gate: three arms of light turning round a bright middle, in flat squares of a few colours. The portal in the world and
 * the picture over the screen are the same one, so going through looks like coming closer. A world that loads has it too
 * ({@code client/loading}).
 */
public final class Swirl {
    private Swirl() {}

    /** Squares of the screen's height. */
    private static final int ROWS = 34;

    /** From the edge to the middle: the violet of every portal, and Claude's own light behind it. */
    private static final int[] COLOURS = {0x1A1024, 0x2F1A47, 0x553077, 0x8A4A86, 0xD97757, 0xF0A283, 0xFAF1E4};
    private static final int ARMS = 3;

    /**
     * @param x     from the middle, 1 at the side
     * @param y     from the middle, 1 at the top
     * @param time  in seconds
     * @param power 0 as it stands there, 1 when it is all light
     * @return rgb, one of a few colours
     */
    static int colour(double x, double y, int cell, double time, double power) {
        double r = Math.sqrt(x * x + y * y), turn = Math.atan2(y, x) * ARMS + 5.5 * Math.log(r + 0.12) + time * 2.4;
        double arms = Math.sin(turn), fine = Math.sin(turn * 2 + r * 9 - time * 1.7);
        double light = 0.66 - r * 0.58 + 0.22 * arms + 0.07 * fine + 0.05 * noise(cell, (int) (time * 5)) + power * 0.75;
        return COLOURS[Mth.clamp((int) (light * COLOURS.length), 0, COLOURS.length - 1)];
    }

    /**
     * Over the screen, from its edges to a hole in the middle with a bright rim.
     *
     * @param shut  0 nothing covered, 1 all of it
     * @param power as in {@link #colour}
     */
    public static void cover(GuiGraphics g, double shut, double power) {
        if (shut <= 0) return;
        double time = Util.getMillis() % 1_000_000 / 1000.0;
        int w = g.guiWidth(), h = g.guiHeight(), columns = (int) Math.ceil((double) ROWS * w / h);
        // Beyond this from the middle it is covered; 1 is a corner.
        double hole = (1 - shut) * 1.15 - 0.08;
        VertexConsumer quads = g.bufferSource().getBuffer(RenderType.gui());
        Matrix4f matrix = g.pose().last().pose();
        double aspect = (double) w / h, corner = Math.sqrt(aspect * aspect + 1);
        for (int i = 0; i < columns; i++) {
            for (int k = 0; k < ROWS; k++) {
                double x = ((i + 0.5) / columns * 2 - 1) * aspect / corner, y = ((k + 0.5) / ROWS * 2 - 1) / corner, d = Math.sqrt(x * x + y * y);
                int cell = i * 131 + k;
                double edge = hole + 0.05 * noise(cell, (int) (time * 8));
                if (d < edge) continue;
                int rgb = shut < 1 && d < edge + 0.06 ? rim(cell, time) : colour(x * 1.3, y * 1.3, cell, time, power);
                float x0 = (float) i * w / columns, x1 = (float) (i + 1) * w / columns, y0 = (float) k * h / ROWS, y1 = (float) (k + 1) * h / ROWS;
                quads.addVertex(matrix, x0, y0, 0).setColor(0xFF000000 | rgb);
                quads.addVertex(matrix, x0, y1, 0).setColor(0xFF000000 | rgb);
                quads.addVertex(matrix, x1, y1, 0).setColor(0xFF000000 | rgb);
                quads.addVertex(matrix, x1, y0, 0).setColor(0xFF000000 | rgb);
            }
        }
        g.flush();
    }

    /** The colour of the rim while it opens or closes. */
    static int rim(int cell, double time) {
        return COLOURS[noise(cell, (int) (time * 9)) > 0.2 ? 6 : 4 + (cell & 1)];
    }

    /** -1 to 1, always the same for the same two numbers. */
    static double noise(int a, int b) {
        int h = a * 0x1F1F1F1F ^ b * 0x27D4EB2D;
        h = (h ^ h >>> 15) * 0x2C1B3C6D;
        h ^= h >>> 13;
        return (h & 0xFFFF) / 32767.5 - 1;
    }
}
