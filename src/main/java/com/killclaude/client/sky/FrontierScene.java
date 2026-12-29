package com.killclaude.client.sky;

import com.killclaude.rooms.content.frontier.Frontier;
import com.mojang.blaze3d.platform.GlStateManager;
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
 * Over The Frontier (docs/layers/frontier/README.md §1): the hour before sundown, and it stays. Orange low, violet high, and a big pale sun in the
 * west, which from the station's yard stands in the Eye. Every few minutes a dust storm: for half a minute the air goes thick and close.
 * A storm waits while a fight, a race or a round is on; the server says when ({@link com.killclaude.net.StormHoldPayload}).
 */
final class FrontierScene extends Scene {
    /** Set from the server. */
    static volatile boolean held;

    private static final Vec3 LOW_WEST = new Vec3(1.0, 0.63, 0.30), LOW_EAST = new Vec3(0.84, 0.56, 0.50), HIGH = new Vec3(0.36, 0.31, 0.60), CLOUD = new Vec3(1.0, 0.74, 0.58);
    private static final Vec3 HAZE = new Vec3(0.94, 0.68, 0.48), DUSTY = new Vec3(0.80, 0.52, 0.36), GRAINS = new Vec3(0.93, 0.70, 0.52);
    /** From the middle of the yard to the middle of the Eye's opening. */
    private static final Vec3 SUN = new Vec3(-112, 20, -35).normalize();
    private static final int SIDES = 32, RINGS = 10;
    private static final float FAR = 100;

    private final FarLevel level = new FarLevel(Frontier.ID, new Vector3f(1, 0.9f, 0.8f));
    private final HighClouds clouds = new HighClouds(0xF407, 420, 0.3f, 0.05f);
    private final Flakes sand = new Flakes(new Flakes.Kind(26, 0.045f, 0.32f, 0, true), 3600, 0xF408L);
    private final Dust dust = new Dust(0xF409L);
    /** How far a held storm has died down, 0 to 1, and when that was last worked out. */
    private double calm, last = Double.NaN;

    FrontierScene() {
        super(Frontier.ORIGIN, 420, 420);
    }

    /** 0 while it is clear, 1 in a storm. It dies down within three seconds when it has to wait, and comes back as slowly. */
    private double gust() {
        double now = Skies.time(), passed = Double.isNaN(last) ? 0 : Mth.clamp(now - last, 0, 20);
        last = now;
        calm = Mth.clamp(calm + (held ? passed : -passed) / 60, 0, 1);
        return Skies.strength(Weather.DUST) * (1 - calm);
    }

    @Override
    float[] reach(Vec3 eye, float seen) {
        double gust = gust();
        // Thick, and still the next building is there: what you find your way by stays in sight (docs/SKIES.md §1).
        return new float[] {(float) Mth.lerp(gust, 230, 5), (float) Mth.lerp(gust, 1400, 30)};
    }

    @Override
    Vec3 haze(Vec3 eye) {
        return HAZE.lerp(DUSTY, 0.9 * gust());
    }

    @Override
    boolean sunrise() {
        return false;
    }

    @Override
    boolean sky(Frame frame, Runnable setupFog) {
        Matrix4f pose = frame.turned();
        FogRenderer.setupNoFog();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        for (int ring = -RINGS; ring < RINGS; ring++) {
            float low = Mth.HALF_PI * ring / RINGS, high = Mth.HALF_PI * (ring + 1) / RINGS;
            for (int side = 0; side < SIDES; side++) {
                float a = Mth.TWO_PI * side / SIDES, b = Mth.TWO_PI * (side + 1) / SIDES;
                dome(out, pose, a, low);
                dome(out, pose, b, low);
                dome(out, pose, b, high);
                dome(out, pose, a, high);
            }
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
        RenderSystem.enableBlend();
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        disc(pose, 34, 0.42f, 0.30f, 0.16f, 0.55f);
        disc(pose, 17, 0.75f, 0.52f, 0.28f, 0.7f);
        RenderSystem.defaultBlendFunc();
        disc(pose, 9.5f, 1, 0.95f, 0.78f, 1);
        RenderSystem.disableBlend();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        setupFog.run();
        return true;
    }

    /** Warm round the sun, rose away from it, violet overhead. Below the horizon it is the haze. */
    private static void dome(BufferBuilder out, Matrix4f pose, float around, float up) {
        Vec3 way = new Vec3(Mth.cos(around) * Mth.cos(up), Mth.sin(up), Mth.sin(around) * Mth.cos(up));
        double toSun = Mth.clamp((way.x * SUN.x + way.z * SUN.z) / Math.hypot(SUN.x, SUN.z) * 0.5 + 0.5, 0, 1);
        Vec3 low = LOW_EAST.lerp(LOW_WEST, toSun * toSun);
        Vec3 color = up <= 0 ? HAZE.lerp(low, Mth.clamp(1 + Mth.sin(up) * 6, 0, 1)) : low.lerp(HIGH, Mth.smoothstep(Mth.clamp((Mth.sin(up) - 0.04) / (0.5 + 0.3 * toSun), 0, 1)));
        out.addVertex(pose, (float) way.x * FAR, (float) way.y * FAR, (float) way.z * FAR).setColor((float) color.x, (float) color.y, (float) color.z, 1);
    }

    /** A round patch of light where the sun is, bright in the middle and gone at its edge. */
    private static void disc(Matrix4f pose, float radius, float red, float green, float blue, float alpha) {
        Vec3 right = SUN.cross(new Vec3(0, 1, 0)).normalize(), up = right.cross(SUN).normalize(), mid = SUN.scale(FAR * 0.9);
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
        out.addVertex(pose, (float) mid.x, (float) mid.y, (float) mid.z).setColor(red, green, blue, alpha);
        for (int i = 0; i <= 28; i++) {
            double a = Math.PI * 2 * i / 28;
            Vec3 at = mid.add(right.scale(Math.cos(a) * radius)).add(up.scale(Math.sin(a) * radius));
            out.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(red, green, blue, alpha == 1 ? 1 : 0);
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
    }

    @Override
    void behind(Frame frame) {
        Backdrop drop = Backdrop.behind(frame, HighClouds.REACH);
        clouds.draw(drop, frame, CLOUD, 0.9);
        drop.done();
        Dust.sky(frame, gust(), DUSTY);
        level.draw(frame, reach(frame.eye(), 0));
    }

    @Override
    void veil(Frame frame) {
        double gust = gust();
        // Out of the west, with the sun behind it.
        Vec3 wind = new Vec3(0.3 + 0.5 * gust, -0.02, 0.12 + 0.1 * gust);
        dust.draw(frame, gust, wind, DUSTY);
        sand.draw(frame, 0.02 + 0.98 * gust, wind, GRAINS, (float) (0.35 + 0.5 * gust));
    }

    /** Evening light on everything the sky reaches: less blue, a little less green. */
    @Override
    void light(Vec3 eye, float skyLight, int block, Vector3f colors) {
        colors.sub(0, skyLight * 0.07f, skyLight * 0.2f);
    }
}
