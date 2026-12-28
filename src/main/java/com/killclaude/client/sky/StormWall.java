package com.killclaude.client.sky;

import com.killclaude.rooms.sculpt.Noise;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * A snowstorm that stands in a ring round a world and hides where it ends. Sheets of driving snow, one behind the other, up to the last one,
 * which nothing is seen through. It stands between the real blocks, so land may simply run into it.
 */
final class StormWall {
    /** How far out the sheets stand, from the last to the first. */
    private static final float[] SHEETS = {238, 226, 214, 203, 192, 181, 170};
    private static final int SIDES = 64, TILE = 128;
    /** Local heights: from under the water up to where it is all there, and up to where it has gone over into the sky. */
    private static final float FOOT = 20, WHOLE = 150, TOP = 290;
    private static final float[] RISE = {FOOT, WHOLE, 185, 220, 255, TOP}, STAYS = {1, 1, 0.85f, 0.5f, 0.18f, 0};

    private static @Nullable DynamicTexture snow;

    /**
     * @param middle of the world, at local height 0
     * @param inside what stands in the storm: it is behind the outer sheets' snow and in front of the last ones
     * @param color  of the haze
     * @param flash  how bright it is lit from within, and where, as an angle
     */
    void draw(Frame frame, Vec3 middle, VertexBuffer inside, Vec3 color, double strength, double flash, float where) {
        if (snow == null) snow = new DynamicTexture(image());
        for (int i = 0; i < SHEETS.length; i++) {
            // The figures stand at 200 to 222 from the middle.
            if (i == 2) Backdrop.among(frame).haze(1e6f, 2e6f).tint(color.x * 0.62, color.y * 0.62, color.z * 0.66, 1).draw(inside, middle.x, middle.y, middle.z).done();
            sheet(frame, middle, i, color, strength, flash, where);
        }
    }

    private void sheet(Frame frame, Vec3 middle, int which, Vec3 color, double strength, double flash, float where) {
        float r = SHEETS[which];
        boolean last = which == 0;
        Paint.start(false);
        RenderSystem.setShaderTexture(0, snow.getId());
        // The last one has no holes, so it needs no picture.
        RenderSystem.setShader(last ? GameRenderer::getPositionColorShader : GameRenderer::getPositionTexColorShader);
        Matrix4f pose = frame.turned();
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, last ? DefaultVertexFormat.POSITION_COLOR : DefaultVertexFormat.POSITION_TEX_COLOR);
        // Nearer sheets are a little lighter, so that there is depth in it.
        double light = 1 + 0.07 * which;
        // Each blows at a speed of its own. The picture repeats, so its place is kept small.
        double blow = frame.time() * (0.0011 + 0.0003 * which) % 1, fall = frame.time() * (0.0016 + 0.0002 * which) % 1;
        float around = Math.round(r * Mth.TWO_PI / TILE), alpha = last ? 1 : (float) (0.4 + 0.35 * strength);
        for (int side = 0; side < SIDES; side++) for (int k = 0; k + 1 < RISE.length; k++) {
            for (int c = 0; c < 4; c++) {
                int s = side + (c == 1 || c == 2 ? 1 : 0), h = k + (c >= 2 ? 1 : 0);
                float a = Mth.TWO_PI * s / SIDES, y = RISE[h];
                double lit = light + flash * Math.pow(Math.max(0, Mth.cos(a - where)), 6) * 1.6;
                out.addVertex(pose, (float) (middle.x + Mth.cos(a) * r - frame.eye().x), (float) (middle.y + y - frame.eye().y), (float) (middle.z + Mth.sin(a) * r - frame.eye().z));
                if (!last) out.setUv((float) (around * s / SIDES + blow), (float) (-y / TILE - fall));
                out.setColor((float) Math.min(1, color.x * lit), (float) Math.min(1, color.y * lit), (float) Math.min(1, color.z * lit), STAYS[h] * alpha);
            }
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
        Paint.end();
    }

    /** Snow on the wind: long flat drifts, with open air between them. Repeats in both directions. */
    private static NativeImage image() {
        int size = 64;
        NativeImage image = new NativeImage(size, size, false);
        for (int x = 0; x < size; x++) for (int y = 0; y < size; y++) {
            double n = 0.6 * around(x, y, size, 4, 16) + 0.4 * around(x, y, size, 8, 32);
            int alpha = (int) (255 * Noise.step(0.3, 0.72, n));
            image.setPixelRGBA(x, y, alpha << 24 | 0xFFFFFF);
        }
        return image;
    }

    /** Noise with {@code across} by {@code up} waves that ends as it begins. */
    private static double around(int x, int y, int size, int across, int up) {
        double u = (double) x * across / size, v = (double) y * up / size, s = (double) x / size, t = (double) y / size;
        double low = Noise.lerp(s, Noise.at(77, u + across, v, across), Noise.at(77, u, v, across)), high = Noise.lerp(s, Noise.at(77, u + across, v + up, across), Noise.at(77, u, v + up, across));
        return Noise.lerp(t, high, low);
    }
}
