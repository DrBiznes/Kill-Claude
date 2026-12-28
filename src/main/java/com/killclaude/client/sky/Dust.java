package com.killclaude.client.sky;

import com.killclaude.rooms.sculpt.Noise;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Wind you can see: big thin drifts of dust that sweep past the camera, and a sky gone the same colour. {@link Flakes} are the grains in it. */
final class Dust {
    private static final double BOX = 46, HIGH = 15;
    private static final int MOST = 170;
    private static @Nullable DynamicTexture puff;

    private final float[] at = new float[MOST * 4];
    private double x, y, z, last = Double.NaN;

    Dust(long seed) {
        RandomSource random = RandomSource.create(seed);
        for (int i = 0; i < at.length; i++) at[i] = random.nextFloat();
    }

    /** @param way where the wind goes, in blocks a tick */
    void draw(Frame frame, double strength, Vec3 way, Vec3 color) {
        double passed = Double.isNaN(last) ? 0 : Mth.clamp(frame.time() - last, 0, 20), size = BOX * 2;
        last = frame.time();
        x = (x + way.x * passed) % size;
        y = (y + way.y * passed) % (HIGH * 2);
        z = (z + way.z * passed) % size;
        int count = (int) (MOST * strength);
        if (count == 0) return;
        if (puff == null) puff = new DynamicTexture(image());
        Vec3 eye = frame.eye();
        Vector3f left = frame.camera().getLeftVector();
        Matrix4f pose = frame.turned();
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (int i = 0; i < count; i++) {
            float turn = at[i * 4 + 3];
            double px = Mth.positiveModulo(at[i * 4] * size + x - eye.x, size) - BOX, py = Mth.positiveModulo(at[i * 4 + 1] * HIGH * 2 + y - eye.y, HIGH * 2) - HIGH, pz = Mth.positiveModulo(at[i * 4 + 2] * size + z - eye.z, size) - BOX;
            double off = Math.sqrt(px * px + py * py + pz * pz);
            // One that fills the picture would blink out in it.
            if (off > BOX || off < 5) continue;
            int ground = frame.level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(eye.x + px), Mth.floor(eye.z + pz));
            double over = eye.y + py - ground;
            // None of it is under a roof.
            if (over < 0) continue;
            float alpha = (float) (0.55 * strength * Math.min(1, Math.min((off - 5) / 8, (1 - off / BOX) * 2.5)) * Math.min(1, (1 - Math.abs(py) / HIGH) * 3)), wide = 5 + turn * 8, high = 1.6f + turn * 2.4f;
            float shade = 0.88f + 0.12f * at[i * 4], r = (float) color.x * shade, g = (float) color.y * shade, b = (float) color.z * shade, u = i % 2, lift = high * 0.6f;
            for (int c = 0; c < 4; c++) {
                float s = c == 0 || c == 3 ? -1 : 1, t = c < 2 ? -1 : 1;
                out.addVertex(pose, (float) px + left.x * wide * s, (float) py + lift + high * t, (float) pz + left.z * wide * s).setUv(s < 0 ? u : 1 - u, t < 0 ? 1 : 0).setColor(r, g, b, alpha);
            }
        }
        MeshData made = out.build();
        if (made == null) return;
        Paint.start(false);
        RenderSystem.setShaderTexture(0, puff.getId());
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        BufferUploader.drawWithShader(made);
        Paint.end();
    }

    /** Over the sky and all that is far away: thickest at the horizon, thin overhead. */
    static void sky(Frame frame, double strength, Vec3 color) {
        if (strength <= 0) return;
        float[] up = {-90, -8, 6, 24, 50, 90}, thick = {0.72f, 0.72f, 0.66f, 0.48f, 0.34f, 0.28f};
        Matrix4f pose = frame.turned();
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int sides = 16;
        for (int k = 0; k + 1 < up.length; k++) for (int side = 0; side < sides; side++) for (int c = 0; c < 4; c++) {
            int h = k + (c >= 2 ? 1 : 0);
            float a = Mth.TWO_PI * (side + (c == 1 || c == 2 ? 1 : 0)) / sides, e = up[h] * Mth.DEG_TO_RAD;
            out.addVertex(pose, Mth.cos(a) * Mth.cos(e) * 60, Mth.sin(e) * 60, Mth.sin(a) * Mth.cos(e) * 60).setColor((float) color.x, (float) color.y, (float) color.z, (float) (thick[h] * strength));
        }
        Paint.start(false);
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(out.buildOrThrow());
        RenderSystem.enableDepthTest();
        Paint.end();
    }

    /** One drift: thin at its edges, torn by the wind. */
    private static NativeImage image() {
        int wide = 48, high = 24;
        NativeImage image = new NativeImage(wide, high, false);
        for (int i = 0; i < wide; i++) for (int j = 0; j < high; j++) {
            double u = (i + 0.5) / wide * 2 - 1, v = (j + 0.5) / high * 2 - 1, body = Math.max(0, 1 - u * u) * Math.max(0, 1 - v * v), torn = Noise.fbm(0xD057, i / 9.0, j / 2.6, 3);
            image.setPixelRGBA(i, j, (int) (255 * Noise.step(0.12, 0.85, body * (0.35 + torn * 1.1))) << 24 | 0xFFFFFF);
        }
        return image;
    }
}
