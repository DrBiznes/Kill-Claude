package com.killclaude.client.sky;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** A lighthouse's light: two beams from its lamp, opposite each other, going round. It stands in the world, and real blocks hide it. */
final class Beam {
    private Beam() {}

    private static final double TURN = 0.012;

    /**
     * @param lamp   where it starts, in the world
     * @param length in blocks
     * @param bright 0 to 1
     */
    static void draw(Frame frame, Vec3 lamp, double length, double bright) {
        if (bright <= 0) return;
        Paint.start(true);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f pose = frame.turned();
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Vec3 from = lamp.subtract(frame.eye());
        for (int which = 0; which < 2; which++) {
            double a = frame.time() * TURN % Mth.TWO_PI + which * Math.PI;
            Vec3 way = new Vec3(Math.cos(a), -0.05, Math.sin(a)), to = from.add(way.scale(length)), across = way.cross(from.add(to).scale(0.5)).normalize();
            for (int side = -1; side <= 1; side += 2) {
                corner(out, pose, from, (float) (0.3 * bright));
                corner(out, pose, to, 0);
                corner(out, pose, to.add(across.scale(side * length * 0.076)), 0);
                corner(out, pose, from.add(across.scale(side * 1.2)), 0);
            }
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
        Paint.end();
    }

    private static void corner(BufferBuilder out, Matrix4f pose, Vec3 at, float alpha) {
        out.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(1, 0.9f, 0.65f, alpha);
    }
}
