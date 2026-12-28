package com.killclaude.client.sky;

import com.killclaude.rooms.content.fine_print.FinePrint;
import com.killclaude.rooms.sculpt.Noise;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Round The Fine Print (docs/layers/fine_print/README.md §1): early evening in a big room. The walls are lost in a warm dusk, the lamp makes the
 * pages glow, and high in the north-east is a window with a moon in it. Paper dust drifts through the light.
 */
final class PaperScene extends Scene {
    private static final Vec3 HAZE = new Vec3(0.40, 0.29, 0.30), CEILING = new Vec3(0.13, 0.11, 0.22);
    /** What the darkest corner still gets: the lamp's light, thrown back by paper. */
    private static final Vec3 GLOW = new Vec3(0.60, 0.51, 0.44);
    private static final float FAR = 100;

    /** The window's middle as a place far outside the book, and half its size. All of it is drawn nearer and smaller by {@link #NEAR}. */
    private static final Vec3 WINDOW = new Vec3(300, 330, -620);
    private static final double WIDE = 170, HIGH = 130, NEAR = 0.12;
    private static final int STARS = 60;

    private final FarLevel level = new FarLevel(FinePrint.ID, new Vector3f(0.86f, 0.76f, 0.68f));
    private final Flakes dust = new Flakes(new Flakes.Kind(22, 0.035f, 0, 0.4f, false), 260, 0xD057L);

    PaperScene() {
        super(FinePrint.ORIGIN, 250, 250);
    }

    @Override
    Vec3 haze(Vec3 eye) {
        return HAZE;
    }

    @Override
    boolean sunrise() {
        return false;
    }

    @Override
    float[] reach(Vec3 eye, float seen) {
        return new float[] {150, 560};
    }

    @Override
    boolean sky(Frame frame, Runnable setupFog) {
        Matrix4f pose = frame.turned();
        FogRenderer.setupNoFog();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        FogRenderer.levelFogColor();
        float[] haze = RenderSystem.getShaderFogColor();
        Vec3 low = new Vec3(haze[0], haze[1], haze[2]);
        // The walls: haze as high as the desk's edge, and from there darker up to the ceiling.
        BufferBuilder box = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float[] heights = {-FAR, 4, 45, FAR};
        Vec3[] colors = {low, low, low.lerp(CEILING, 0.6), CEILING};
        for (int side = 0; side < 4; side++) for (int row = 0; row < 3; row++) {
            float[][] ends = side == 0 ? new float[][] {{-FAR, -FAR}, {FAR, -FAR}} : side == 1 ? new float[][] {{FAR, -FAR}, {FAR, FAR}} : side == 2 ? new float[][] {{FAR, FAR}, {-FAR, FAR}} : new float[][] {{-FAR, FAR}, {-FAR, -FAR}};
            corner(box, pose, new Vec3(ends[0][0], heights[row], ends[0][1]), colors[row]);
            corner(box, pose, new Vec3(ends[1][0], heights[row], ends[1][1]), colors[row]);
            corner(box, pose, new Vec3(ends[1][0], heights[row + 1], ends[1][1]), colors[row + 1]);
            corner(box, pose, new Vec3(ends[0][0], heights[row + 1], ends[0][1]), colors[row + 1]);
        }
        for (int c = 0; c < 4; c++) corner(box, pose, new Vec3(c == 0 || c == 3 ? -FAR : FAR, FAR, c < 2 ? -FAR : FAR), CEILING);
        for (int c = 0; c < 4; c++) corner(box, pose, new Vec3(c == 0 || c == 3 ? -FAR : FAR, -FAR, c < 2 ? -FAR : FAR), low);
        BufferUploader.drawWithShader(box.buildOrThrow());
        window(frame, pose);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        setupFog.run();
        return true;
    }

    /** Two tall panes of night with a frame round them, some stars, and the moon in the right one. */
    private void window(Frame frame, Matrix4f pose) {
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Vec3 frameColor = new Vec3(0.20, 0.15, 0.20), top = new Vec3(0.12, 0.17, 0.42), foot = new Vec3(0.30, 0.42, 0.72);
        pane(out, pose, frame, -WIDE - 14, -HIGH - 14, WIDE + 14, HIGH + 14, frameColor, frameColor);
        pane(out, pose, frame, -WIDE, -HIGH, -7, HIGH, foot, top);
        pane(out, pose, frame, 7, -HIGH, WIDE, HIGH, foot, top);
        for (int i = 0; i < STARS; i++) {
            double x = (Noise.at(501, i * 3.7, 0, 1) * 2 - 1) * (WIDE - 6), y = (Noise.at(502, i * 5.3, 0, 1) * 2 - 1) * (HIGH - 6), size = 0.8 + Noise.at(503, i * 2.9, 0, 1) * 1.2;
            if (Math.abs(x) < 12) continue;
            float shine = 0.65f + 0.35f * Mth.sin((float) (frame.time() * 0.03 + i * 1.9));
            Vec3 star = new Vec3(0.92, 0.94, 1).scale(shine);
            pane(out, pose, frame, x - size, y - size, x + size, y + size, star, star);
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
        BufferBuilder moon = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        Vec3 light = new Vec3(1, 0.97, 0.86);
        corner(moon, pose, at(frame, 92, 48), light);
        for (int i = 0; i <= 28; i++) corner(moon, pose, at(frame, 92 + Mth.cos(Mth.TWO_PI * i / 28) * 27, 48 + Mth.sin(Mth.TWO_PI * i / 28) * 27), light.scale(0.95));
        BufferUploader.drawWithShader(moon.buildOrThrow());
        // The cross in each pane goes over the moon.
        BufferBuilder bars = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        pane(bars, pose, frame, -WIDE, -4, WIDE, 4, frameColor, frameColor);
        BufferUploader.drawWithShader(bars.buildOrThrow());
    }

    private Vec3 at(Frame frame, double x, double y) {
        return origin.add(WINDOW).add(x, y, 0).subtract(frame.eye()).scale(NEAR);
    }

    private void pane(BufferBuilder out, Matrix4f pose, Frame frame, double x0, double y0, double x1, double y1, Vec3 foot, Vec3 top) {
        corner(out, pose, at(frame, x0, y0), foot);
        corner(out, pose, at(frame, x1, y0), foot);
        corner(out, pose, at(frame, x1, y1), top);
        corner(out, pose, at(frame, x0, y1), top);
    }

    private static void corner(BufferBuilder out, Matrix4f pose, Vec3 at, Vec3 color) {
        out.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor((float) color.x, (float) color.y, (float) color.z, 1);
    }

    @Override
    void behind(Frame frame) {
        level.draw(frame, reach(frame.eye(), 0));
    }

    @Override
    void veil(Frame frame) {
        dust.draw(frame, 1, new Vec3(0.003, -0.002, 0.002), new Vec3(1, 0.92, 0.75), 0.45f);
    }

    /** In full where it is dark and hardly at all in the light, so that shapes keep their shadows. All of it a little warm, as under a lamp. */
    @Override
    void light(Vec3 eye, float skyLight, int block, Vector3f colors) {
        colors.set(lift(colors.x, (float) GLOW.x), lift(colors.y, (float) GLOW.y) * 0.96f, lift(colors.z, (float) GLOW.z) * 0.87f);
    }

    private static float lift(float color, float glow) {
        float dark = Math.max(0, Math.min(1, color));
        return Math.max(color, glow + dark * (1 - glow));
    }
}
