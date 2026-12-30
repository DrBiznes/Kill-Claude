package com.killclaude.client.sky;

import com.killclaude.rooms.content.parked.kraken.KrakenDeep;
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
 * The light in the deep that the parked elevator sinks into ({@link KrakenDeep}): blue and close. Above it, on the landing, a green
 * haze as in a cavern under the sea. Motes drift in both.
 */
final class DeepScene extends Scene {
    private static final Vec3 HAZE = new Vec3(0.24, 0.46, 0.42), DEEP_HAZE = new Vec3(0.03, 0.11, 0.24);
    /** What the darkest corner still gets. */
    private static final Vec3 GLOW = new Vec3(0.42, 0.56, 0.52), DEEP_GLOW = new Vec3(0.28, 0.40, 0.58);

    /** The deep's middle, in the site, how far its water goes, and the world heights between which one becomes the other. */
    private static final double DEEP_X = 56, DEEP_Z = -88, DEEP_WIDE = 42, DEEP_TOP = 70, DEEP_FROM = 58;
    private static final float FAR = 100;

    private final Flakes motes = new Flakes(new Flakes.Kind(18, 0.045f, 0, 0.6f, false), 420, 0x5EAL);

    DeepScene() {
        super(KrakenDeep.ORIGIN, 200, 200);
    }

    /** 0 on the landing, 1 in the deep. */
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

    /** Haze all round: there is rock or sea in every direction, loaded or not. */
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
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        setupFog.run();
        return true;
    }

    @Override
    void veil(Frame frame) {
        // Slowly up and along, as the water would carry them.
        motes.draw(frame, 1, new Vec3(0.004, 0.003, -0.002), new Vec3(0.72, 0.95, 0.88).lerp(new Vec3(0.5, 0.75, 1), deep(frame.eye())), 0.5f);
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
