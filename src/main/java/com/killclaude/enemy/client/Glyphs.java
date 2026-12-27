package com.killclaude.enemy.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

/** Signs built from small bright cubes, 5 wide and 7 high, for shots that are a letter. Drawn upright round the middle, facing +Z. */
final class Glyphs {
    private Glyphs() {}

    static final String[] QUESTION = {".###.", "#...#", "....#", "..##.", "..#..", ".....", "..#.."};
    static final String[] EXCLAMATION = {".###.", ".###.", ".###.", ".###.", "..#..", ".....", ".###."};

    private static final float[] SHADE = {0.70f, 0.70f, 0.55f, 1f, 0.90f, 0.90f};

    /** @param pixel edge of one cube in blocks */
    static void draw(String[] glyph, VertexConsumer solid, PoseStack.Pose pose, float pixel, int rgb) {
        for (int row = 0; row < glyph.length; row++) {
            for (int column = 0; column < glyph[row].length(); column++) {
                if (glyph[row].charAt(column) != '#') continue;
                float x = (column - glyph[row].length() / 2f) * pixel, y = (glyph.length / 2f - row - 1) * pixel;
                box(solid, pose, x, y, -pixel / 2, x + pixel, y + pixel, pixel / 2, rgb, 255, true);
            }
        }
    }

    static void box(VertexConsumer buffer, PoseStack.Pose pose, float x0, float y0, float z0, float x1, float y1, float z1, int rgb, int alpha, boolean shaded) {
        side(buffer, pose, 0, shaded, rgb, alpha, x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0);
        side(buffer, pose, 1, shaded, rgb, alpha, x1, y0, z0, x1, y1, z0, x1, y1, z1, x1, y0, z1);
        side(buffer, pose, 2, shaded, rgb, alpha, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        side(buffer, pose, 3, shaded, rgb, alpha, x0, y1, z0, x0, y1, z1, x1, y1, z1, x1, y1, z0);
        side(buffer, pose, 4, shaded, rgb, alpha, x0, y0, z0, x0, y1, z0, x1, y1, z0, x1, y0, z0);
        side(buffer, pose, 5, shaded, rgb, alpha, x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1);
    }

    private static void side(VertexConsumer buffer, PoseStack.Pose pose, int side, boolean shaded, int rgb, int alpha, float... p) {
        float shade = shaded ? SHADE[side] : 1;
        KcRenderTypes.quad(buffer, pose, p[0], p[1], p[2], p[3], p[4], p[5], p[6], p[7], p[8], p[9], p[10], p[11],
                (int) ((rgb >> 16 & 255) * shade), (int) ((rgb >> 8 & 255) * shade), (int) ((rgb & 255) * shade), alpha);
    }
}
