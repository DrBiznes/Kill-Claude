package com.killclaude.client;

import com.mojang.blaze3d.platform.GlStateManager;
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
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The night over Cold Storage (docs/layers/cold_storage/README.md §1): stars, and a green aurora that moves slowly.
 * The run dimension has one fixed time of day for all its worlds, so this one paints its own sky and takes
 * the daylight out of the light. It goes by where the camera is, because a client doesn't know the level it stands in.
 */
final class NightSky {
    /** Cold Storage's place in the run world (docs/layers/NEW_WORLD.md §1), with room around its bowl. */
    private static final AABB PLACE = new AABB(-220, -64, -2268, 220, 400, -1828);

    /** What is left of the daylight. Bluish, and enough to see the ground by; lamps do the rest. */
    static final Vector3f MOONLIGHT = new Vector3f(0.20f, 0.28f, 0.48f);
    private static final Vec3 HORIZON = new Vec3(0.07, 0.13, 0.23);
    private static final Vec3 ZENITH = new Vec3(0.015, 0.025, 0.08);

    private static final int STARS = 900, SIDES = 24, RINGS = 6, COLUMNS = 72;
    private static final float FAR = 100;

    boolean here() {
        return isHere();
    }

    /** Whether the camera is in this world. */
    static boolean isHere() {
        return Minecraft.getInstance().level != null && Minecraft.getInstance().level.dimension().equals(com.killclaude.KcIds.RUN) && PLACE.contains(Minecraft.getInstance().gameRenderer.getMainCamera().getPosition());
    }

    Vec3 fog() {
        return HORIZON;
    }

    /** @param skyLight how much daylight the game has put into {@code colors} */
    void light(float skyLight, Vector3f colors) {
        colors.sub(skyLight * (1 - MOONLIGHT.x), skyLight * (1 - MOONLIGHT.y), skyLight * (1 - MOONLIGHT.z));
        colors.max(new Vector3f(0.03f, 0.04f, 0.07f));
    }

    void render(float time, Matrix4f modelView, Runnable setupFog) {
        PoseStack stack = new PoseStack();
        stack.mulPose(modelView);
        Matrix4f pose = stack.last().pose();
        FogRenderer.setupNoFog();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        dome(pose);
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        stars(pose, time);
        curtain(pose, time, 0, -0.5f, 2.3f, 24, 30, 0.42f);
        curtain(pose, time, 1, 0.35f, 1.9f, 40, 26, 0.32f);
        curtain(pose, time, 2, -1.7f, 1.5f, 34, 22, 0.24f);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        setupFog.run();
    }

    /** From the horizon's haze to nearly black overhead. Below the horizon it stays haze. */
    private static void dome(Matrix4f pose) {
        // The game mixes its day sky into the haze, and distant ground fades into that. So ask it for the result.
        FogRenderer.levelFogColor();
        float[] fog = RenderSystem.getShaderFogColor();
        Vec3 haze = new Vec3(fog[0], fog[1], fog[2]);
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int ring = -RINGS; ring < RINGS; ring++) {
            float low = Mth.HALF_PI * ring / RINGS, high = Mth.HALF_PI * (ring + 1) / RINGS;
            for (int side = 0; side < SIDES; side++) {
                float a = Mth.TWO_PI * side / SIDES, b = Mth.TWO_PI * (side + 1) / SIDES;
                dome(out, pose, haze, a, low);
                dome(out, pose, haze, b, low);
                dome(out, pose, haze, b, high);
                dome(out, pose, haze, a, high);
            }
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
    }

    private static void dome(BufferBuilder out, Matrix4f pose, Vec3 haze, float around, float up) {
        Vec3 color = haze.lerp(ZENITH, Math.sqrt(Math.max(0, Mth.sin(up))));
        out.addVertex(pose, Mth.cos(around) * Mth.cos(up) * FAR, Mth.sin(up) * FAR, Mth.sin(around) * Mth.cos(up) * FAR)
                .setColor((float) color.x, (float) color.y, (float) color.z, 1);
    }

    private static void stars(Matrix4f pose, float time) {
        RandomSource random = RandomSource.create(0xC01D);
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int i = 0; i < STARS; i++) {
            float up = 0.06f + random.nextFloat() * 0.94f, around = random.nextFloat() * Mth.TWO_PI, flat = Mth.sqrt(1 - up * up);
            Vector3f at = new Vector3f(Mth.cos(around) * flat, up, Mth.sin(around) * flat);
            Vector3f right = new Vector3f(-Mth.sin(around), 0, Mth.cos(around)), top = new Vector3f(at).cross(right);
            float size = 0.14f + random.nextFloat() * random.nextFloat() * 0.34f;
            float glow = (0.45f + random.nextFloat() * 0.55f) * (0.85f + 0.15f * Mth.sin(time * 0.05f + i));
            // A few warm ones among the cold.
            float blue = random.nextInt(6) == 0 ? 0.72f : 1;
            at.mul(FAR * 0.98f);
            right.mul(size);
            top.mul(size);
            for (int c = 0; c < 4; c++) {
                float r = c == 0 || c == 3 ? -1 : 1, t = c < 2 ? -1 : 1;
                out.addVertex(pose, at.x + right.x * r + top.x * t, at.y + right.y * r + top.y * t, at.z + right.z * r + top.z * t)
                        .setColor(0.92f, 0.95f, blue, glow);
            }
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
    }

    /**
     * One hanging sheet of light, in upright columns like everything here is in blocks.
     *
     * @param middle where its middle is, in radians from north
     * @param foot   how high above the horizon it starts, on a sky {@link #FAR} away
     */
    private static void curtain(Matrix4f pose, float time, int which, float middle, float width, float foot, float tall, float strength) {
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        float slow = time * 0.0035f + which * 37;
        for (int i = 0; i < COLUMNS; i++) {
            float u = (i + 0.5f) / COLUMNS, u1 = (i + 1f) / COLUMNS, u0 = (float) i / COLUMNS;
            float fold = Mth.sin(u * 19 + slow * 1.7f) * 0.5f + Mth.sin(u * 47 - slow * 2.3f) * 0.3f + Mth.sin(u * 7 + slow) * 0.6f;
            float glow = strength * Mth.sin(u * Mth.PI) * Mth.clamp(0.62f + fold * 0.38f, 0.08f, 1);
            float low = foot + Mth.sin(u * 5 + slow) * 7 + Mth.sin(u * 13 - slow * 1.3f) * 2.5f;
            float high = low + tall * (0.75f + 0.25f * Mth.sin(u * 31 + slow * 2.1f)), knee = low + tall * 0.18f;
            float a = middle + (u0 - 0.5f) * width, b = middle + (u1 - 0.5f) * width;
            band(out, pose, a, b, low, knee, 0.25f, 1.0f, 0.55f, 0, glow);
            band(out, pose, a, b, knee, high, 0.15f, 0.85f, 0.60f, glow, 0);
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
    }

    private static void band(BufferBuilder out, Matrix4f pose, float a, float b, float low, float high, float red, float green, float blue, float alphaLow, float alphaHigh) {
        float r = FAR * 0.9f;
        out.addVertex(pose, Mth.sin(a) * r, low, -Mth.cos(a) * r).setColor(red, green, blue, alphaLow);
        out.addVertex(pose, Mth.sin(b) * r, low, -Mth.cos(b) * r).setColor(red, green, blue, alphaLow);
        out.addVertex(pose, Mth.sin(b) * r, high, -Mth.cos(b) * r).setColor(red, green, blue, alphaHigh);
        out.addVertex(pose, Mth.sin(a) * r, high, -Mth.cos(a) * r).setColor(red, green, blue, alphaHigh);
    }
}
