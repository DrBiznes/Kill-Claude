package com.killclaude.client.sky;

import com.killclaude.rooms.content.cache.Cache;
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
 * The light in The Cache (docs/layers/cache/README.md §1): a big closed cavern that is green and quiet, not dark. Shafts of it fall through the
 * hole in the ceiling, and motes drift in it. No ground needs lamps to be seen, so lamps can stand where somebody would put one.
 * Under the grotto lies the deep, which is blue and close.
 */
final class CacheScene extends Scene {
    private static final Vec3 HAZE = new Vec3(0.24, 0.46, 0.42), DEEP_HAZE = new Vec3(0.03, 0.11, 0.24);
    /** What the darkest corner still gets. */
    private static final Vec3 GLOW = new Vec3(0.42, 0.56, 0.52), DEEP_GLOW = new Vec3(0.28, 0.40, 0.58);

    /** The deep's middle, in the site, how far its water goes, and the world heights between which one becomes the other. */
    private static final double DEEP_X = 56, DEEP_Z = -88, DEEP_WIDE = 42, DEEP_TOP = 70, DEEP_FROM = 58;

    /** Just over the hole in the ceiling, and a little wider than it. */
    private static final Vec3 HOLE = new Vec3(0.5, 176, 0.5);
    private static final float HOLE_RADIUS = 46, FAR = 100;
    /** Shafts of light: where each comes through the hole, where it ends, and how broad it is. All of it stays under the hole. */
    private static final double[][] SHAFTS = {{-20, -14, -6, 4, 9}, {-4, -26, 3, -8, 6}, {14, -18, 16, 6, 12}, {24, 4, 9, 14, 5}, {2, 12, -10, 20, 8}, {-26, 8, -20, 22, 6}};
    private static final double SHAFT_FOOT = 4;

    private final FarLevel level = new FarLevel(Cache.ID, new Vector3f(0.5f, 0.64f, 0.6f));
    private final Flakes motes = new Flakes(new Flakes.Kind(18, 0.045f, 0, 0.6f, false), 420, 0x5EAL);

    CacheScene() {
        super(Cache.ORIGIN, 200, 200);
    }

    /** 0 in the cavern, 1 in the deep. */
    private double deep(Vec3 eye) {
        if (Math.hypot(eye.x - origin.x - DEEP_X, eye.z - origin.z - DEEP_Z) > DEEP_WIDE) return 0;
        return Noise.step(DEEP_TOP, DEEP_FROM, eye.y);
    }

    @Override
    Vec3 haze(Vec3 eye) {
        return HAZE.lerp(DEEP_HAZE, deep(eye));
    }

    @Override
    boolean sunrise() {
        return false;
    }

    @Override
    float[] reach(Vec3 eye, float seen) {
        double deep = deep(eye);
        return new float[] {(float) Mth.lerp(deep, 70, 6), (float) Mth.lerp(deep, 460, 48)};
    }

    /**
     * Haze all round, and the noon only where the cavern's ceiling has its hole. Else whoever sees less far than
     * the cavern is wide would see open sky where its walls aren't loaded.
     */
    @Override
    boolean sky(Frame frame, Runnable setupFog) {
        Matrix4f pose = frame.turned();
        FogRenderer.setupNoFog();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        // The game mixes its sky's blue into the haze, and distant ground fades into that. So ask it for the result.
        FogRenderer.levelFogColor();
        float[] haze = RenderSystem.getShaderFogColor();
        BufferBuilder box = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int axis = 0; axis < 3; axis++) {
            for (int side = -1; side <= 1; side += 2) {
                for (int c = 0; c < 4; c++) {
                    float u = c == 0 || c == 3 ? -FAR : FAR, v = c < 2 ? -FAR : FAR, w = side * FAR;
                    float x = axis == 0 ? w : u, y = axis == 1 ? w : axis == 0 ? u : v, z = axis == 2 ? w : v;
                    box.addVertex(pose, x, y, z).setColor(haze[0], haze[1], haze[2], 1);
                }
            }
        }
        BufferUploader.drawWithShader(box.buildOrThrow());
        if (deep(frame.eye()) == 0) {
            Vec3 hole = origin.add(HOLE).subtract(frame.eye());
            BufferBuilder disc = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
            disc.addVertex(pose, (float) hole.x, (float) hole.y, (float) hole.z).setColor(0.93f, 0.98f, 1, 1);
            for (int i = 0; i <= 32; i++) {
                float a = Mth.TWO_PI * i / 32;
                disc.addVertex(pose, (float) hole.x + Mth.cos(a) * HOLE_RADIUS, (float) hole.y, (float) hole.z + Mth.sin(a) * HOLE_RADIUS).setColor(0.58f, 0.82f, 0.97f, 1);
            }
            BufferUploader.drawWithShader(disc.buildOrThrow());
        }
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        setupFog.run();
        return true;
    }

    @Override
    void behind(Frame frame) {
        if (deep(frame.eye()) < 1) level.draw(frame, reach(frame.eye(), 0));
    }

    @Override
    void veil(Frame frame) {
        double deep = deep(frame.eye());
        if (deep < 1) shafts(frame, 1 - deep);
        // Slowly up and along, as the water would carry them.
        motes.draw(frame, 1, new Vec3(0.004, 0.003, -0.002), new Vec3(0.72, 0.95, 0.88).lerp(new Vec3(0.5, 0.75, 1), deep), 0.5f);
    }

    private void shafts(Frame frame, double share) {
        Paint.start(true);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f pose = frame.turned();
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < SHAFTS.length; i++) {
            double[] s = SHAFTS[i];
            // The sea above moves, so each wanders a little and comes and goes.
            double wander = Math.sin(frame.time() * 0.004 + i * 2.1) * 3, glow = (0.6 + 0.4 * Math.sin(frame.time() * 0.007 + i * 1.7)) * share;
            Vec3 top = origin.add(s[0] + wander, HOLE.y - 4, s[1]).subtract(frame.eye()), foot = origin.add(s[2] + wander, SHAFT_FOOT + 40, s[3]).subtract(frame.eye());
            Vec3 across = foot.subtract(top).cross(top.add(foot).scale(0.5)).normalize().scale(s[4]);
            float bright = (float) (0.13 * glow);
            for (int side = -1; side <= 1; side += 2) {
                corner(out, pose, top, Vec3.ZERO, bright);
                corner(out, pose, foot, Vec3.ZERO, bright * 0.25f);
                corner(out, pose, foot, across.scale(side * 1.3), 0);
                corner(out, pose, top, across.scale(side), 0);
            }
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
        Paint.end();
    }

    private static void corner(BufferBuilder out, Matrix4f pose, Vec3 at, Vec3 off, float alpha) {
        out.addVertex(pose, (float) (at.x + off.x), (float) (at.y + off.y), (float) (at.z + off.z)).setColor(0.75f, 1, 0.92f, alpha);
    }

    /** Added in full where it is dark and hardly at all in the sun, so that shapes keep their shadows. */
    @Override
    void light(Vec3 eye, float skyLight, int block, Vector3f colors) {
        Vec3 glow = GLOW.lerp(DEEP_GLOW, deep(eye));
        colors.set(lift(colors.x, (float) glow.x), lift(colors.y, (float) glow.y), lift(colors.z, (float) glow.z));
    }

    private static float lift(float color, float glow) {
        float dark = Math.max(0, Math.min(1, color));
        return Math.max(color, glow + dark * (1 - glow));
    }
}
