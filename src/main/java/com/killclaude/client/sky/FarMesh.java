package com.killclaude.client.sky;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;

/** Big plain boxes that stand for something far away. In blocks, coloured 0xRRGGBB. */
final class FarMesh {
    /** How bright each side is: up, down, south, north, east, west. */
    private static final float[] LIT = {1, 0.55f, 0.86f, 0.74f, 0.92f, 0.78f};

    private final BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR_NORMAL);
    private float alpha = 1;

    /** Of everything after this. */
    FarMesh alpha(float alpha) {
        this.alpha = alpha;
        return this;
    }

    FarMesh box(double x0, double y0, double z0, double x1, double y1, double z1, int color) {
        top(x0, z0, x1, z1, y1, color);
        quad(color, LIT[1], 0, -1, 0, x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1);
        south(x0, x1, y0, y1, z1, color);
        north(x0, x1, y0, y1, z0, color);
        east(x1, y0, y1, z0, z1, color);
        west(x0, y0, y1, z0, z1, color);
        return this;
    }

    void top(double x0, double z0, double x1, double z1, double y, int color) {
        quad(color, LIT[0], 0, 1, 0, x0, y, z0, x0, y, z1, x1, y, z1, x1, y, z0);
    }

    /** From below, as bright as the colour says. */
    void under(double x0, double z0, double x1, double z1, double y, int color) {
        quad(color, 1, 0, -1, 0, x0, y, z0, x1, y, z0, x1, y, z1, x0, y, z1);
    }

    void south(double x0, double x1, double y0, double y1, double z, int color) {
        quad(color, LIT[2], 0, 0, 1, x0, y1, z, x0, y0, z, x1, y0, z, x1, y1, z);
    }

    void north(double x0, double x1, double y0, double y1, double z, int color) {
        quad(color, LIT[3], 0, 0, -1, x1, y1, z, x1, y0, z, x0, y0, z, x0, y1, z);
    }

    void east(double x, double y0, double y1, double z0, double z1, int color) {
        quad(color, LIT[4], 1, 0, 0, x, y1, z1, x, y0, z1, x, y0, z0, x, y1, z0);
    }

    void west(double x, double y0, double y1, double z0, double z1, int color) {
        quad(color, LIT[5], -1, 0, 0, x, y1, z0, x, y0, z0, x, y0, z1, x, y1, z1);
    }

    /** Something round, out of flat layers. */
    FarMesh ball(double x, double y, double z, double wide, double high, double step, int color) {
        for (double h = -high; h < high; h += step) {
            double r = wide * Math.sqrt(Math.max(0, 1 - Math.pow((h + step / 2) / high, 2)));
            // A square with its corners cut off.
            box(x - r, y + h, z - r * 0.55, x + r, y + h + step, z + r * 0.55, color);
            box(x - r * 0.55, y + h, z - r, x + r * 0.55, y + h + step, z + r, color);
        }
        return this;
    }

    private void quad(int color, float lit, float nx, float ny, float nz, double... p) {
        float r = (color >> 16 & 255) / 255f * lit, g = (color >> 8 & 255) / 255f * lit, b = (color & 255) / 255f * lit;
        for (int i = 0; i < 12; i += 3) out.addVertex((float) p[i], (float) p[i + 1], (float) p[i + 2]).setUv(0.5f, 0.5f).setColor(r, g, b, alpha).setNormal(nx, ny, nz);
    }

    /** Sends it to the graphics card. Empty is allowed. */
    VertexBuffer done() {
        VertexBuffer buffer = new VertexBuffer(VertexBuffer.Usage.STATIC);
        MeshData made = out.build();
        if (made == null) return new FarMesh().box(0, 0, 0, 0, 0, 0, 0).done();
        buffer.bind();
        buffer.upload(made);
        VertexBuffer.unbind();
        return buffer;
    }
}
