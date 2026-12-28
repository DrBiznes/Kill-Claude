package com.killclaude.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The light in The Cache (docs/layers/cache/README.md §1): a big closed cavern that is green and quiet, not dark.
 * No ground needs lamps to be seen, so lamps can stand where somebody would put one.
 * It goes by where the camera is, as {@link NightSky} does.
 */
final class SeaLight {
    /** The Cache's place in the run world (docs/layers/NEW_WORLD.md §1), with room around its cavern. */
    private static final AABB PLACE = new AABB(-200, -64, -3272, 200, 400, -2872);

    private static final Vec3 HAZE = new Vec3(0.24, 0.46, 0.42);
    /** What the darkest corner still gets. */
    private static final Vector3f GLOW = new Vector3f(0.42f, 0.56f, 0.52f);

    /** Just over the hole in the ceiling, and a little wider than it. */
    private static final Vec3 HOLE = new Vec3(0.5, 48 + 176, -3071.5);
    private static final float HOLE_RADIUS = 46, FAR = 100;

    boolean here() {
        return PLACE.contains(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
    }

    Vec3 fog() {
        return HAZE;
    }

    /**
     * Haze all round, and the noon only where the cavern's ceiling has its hole. Else whoever sees less far than
     * the cavern is wide would see open sky where its walls aren't loaded.
     */
    void render(Matrix4f modelView, Vec3 camera, Runnable setupFog) {
        PoseStack stack = new PoseStack();
        stack.mulPose(modelView);
        Matrix4f pose = stack.last().pose();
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
        Vec3 hole = HOLE.subtract(camera);
        BufferBuilder disc = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        disc.addVertex(pose, (float) hole.x, (float) hole.y, (float) hole.z).setColor(0.93f, 0.98f, 1, 1);
        for (int i = 0; i <= 32; i++) {
            float a = Mth.TWO_PI * i / 32;
            disc.addVertex(pose, (float) hole.x + Mth.cos(a) * HOLE_RADIUS, (float) hole.y, (float) hole.z + Mth.sin(a) * HOLE_RADIUS).setColor(0.58f, 0.82f, 0.97f, 1);
        }
        BufferUploader.drawWithShader(disc.buildOrThrow());
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        setupFog.run();
    }

    /** Added in full where it is dark and hardly at all in the sun, so that shapes keep their shadows. */
    void light(Vector3f colors) {
        colors.set(lift(colors.x, GLOW.x), lift(colors.y, GLOW.y), lift(colors.z, GLOW.z));
    }

    private static float lift(float color, float glow) {
        float dark = Math.max(0, Math.min(1, color));
        return Math.max(color, glow + dark * (1 - glow));
    }
}
