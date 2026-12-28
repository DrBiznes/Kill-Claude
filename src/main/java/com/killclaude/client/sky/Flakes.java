package com.killclaude.client.sky;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Small square things in the air round the camera: snow, rain, sand, petals, motes. They fill a box that goes along with it and come in again
 * on the other side, so there are always the same few, and nothing is made or thrown away.
 */
final class Flakes {
    /** @param box how far they reach from the camera @param wide of one, in blocks @param long how long, along its way @param sway how far one strays sideways */
    record Kind(double box, float wide, float length, float sway, boolean roofed) {}

    private final Kind kind;
    private final float[] at;
    private double x, y, z, last = Double.NaN;

    Flakes(Kind kind, int most, long seed) {
        this.kind = kind;
        at = new float[most * 4];
        RandomSource random = RandomSource.create(seed);
        for (int i = 0; i < at.length; i++) at[i] = random.nextFloat();
    }

    /**
     * @param share of all of them, 0 to 1
     * @param way   where they go, in blocks a tick
     */
    void draw(Frame frame, double share, Vec3 way, Vec3 color, float alpha) {
        double passed = Double.isNaN(last) ? 0 : Mth.clamp(frame.time() - last, 0, 20), size = kind.box * 2;
        last = frame.time();
        x = (x + way.x * passed) % size;
        y = (y + way.y * passed) % size;
        z = (z + way.z * passed) % size;
        int count = (int) (at.length / 4 * share * switch (Minecraft.getInstance().options.particles().get()) {
            case ALL -> 1;
            case DECREASED -> 0.5;
            case MINIMAL -> 0.15;
        });
        if (count <= 0 || alpha <= 0) return;
        Vec3 eye = frame.eye();
        Vector3f left = frame.camera().getLeftVector(), up = frame.camera().getUpVector();
        // Long ones lie along their way, square ones face the camera.
        boolean streak = kind.length > kind.wide;
        Vec3 ahead = way.normalize();
        Matrix4f pose = frame.turned();
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float r = (float) color.x, g = (float) color.y, b = (float) color.z;
        for (int i = 0; i < count; i++) {
            float turn = at[i * 4 + 3];
            double sway = frame.time() * (0.03 + turn * 0.04) + turn * 40;
            double px = in(at[i * 4] * size + x - eye.x + Math.sin(sway) * kind.sway, size), py = in(at[i * 4 + 1] * size + y - eye.y, size),
                    pz = in(at[i * 4 + 2] * size + z - eye.z + Math.cos(sway * 0.8) * kind.sway, size);
            double off = Math.sqrt(px * px + py * py + pz * pz);
            if (off > kind.box || off < 0.6) continue;
            if (kind.roofed && eye.y + py < frame.level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(eye.x + px), Mth.floor(eye.z + pz))) continue;
            float a = alpha * (float) Math.min(1, Math.min((off - 0.6) / 2, (1 - off / kind.box) * 3)), wide = kind.wide * (0.7f + turn * 0.6f) / 2;
            float sx, sy, sz, tx, ty, tz;
            if (streak) {
                // Across the way, as broad as it looks from here.
                double cx = ahead.y * pz - ahead.z * py, cy = ahead.z * px - ahead.x * pz, cz = ahead.x * py - ahead.y * px, c = Math.sqrt(cx * cx + cy * cy + cz * cz);
                if (c < 1e-4) continue;
                sx = (float) (cx / c) * wide;
                sy = (float) (cy / c) * wide;
                sz = (float) (cz / c) * wide;
                tx = (float) ahead.x * kind.length / 2;
                ty = (float) ahead.y * kind.length / 2;
                tz = (float) ahead.z * kind.length / 2;
            } else {
                sx = left.x * wide;
                sy = left.y * wide;
                sz = left.z * wide;
                tx = up.x * wide;
                ty = up.y * wide;
                tz = up.z * wide;
            }
            float fx = (float) px, fy = (float) py, fz = (float) pz;
            out.addVertex(pose, fx - sx - tx, fy - sy - ty, fz - sz - tz).setColor(r, g, b, a);
            out.addVertex(pose, fx + sx - tx, fy + sy - ty, fz + sz - tz).setColor(r, g, b, a);
            out.addVertex(pose, fx + sx + tx, fy + sy + ty, fz + sz + tz).setColor(r, g, b, a);
            out.addVertex(pose, fx - sx + tx, fy - sy + ty, fz - sz + tz).setColor(r, g, b, a);
        }
        MeshData made = out.build();
        if (made == null) return;
        Paint.start(false);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferUploader.drawWithShader(made);
        Paint.end();
    }

    private static double in(double at, double size) {
        double t = at % size;
        return (t < 0 ? t + size : t) - size / 2;
    }
}
