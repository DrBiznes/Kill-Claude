package com.killclaude.client.sky;

import com.killclaude.rooms.content.cold_storage.ColdStorage;
import com.killclaude.rooms.sculpt.Noise;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Cold Storage at night (docs/SKIES.md §4): a snowstorm stands round it on every side, with headlands and masts in it, and lighter snow falls
 * where people live. Up to about 150 blocks from the middle the air stays clear enough to find the way by the big landmarks.
 */
final class ColdScene extends Scene {
    /** What is left of the daylight. Bluish, and enough to see the ground by; lamps do the rest. */
    private static final Vector3f MOONLIGHT = new Vector3f(0.20f, 0.28f, 0.48f);
    /** The lighthouse's lamp, in the site. Its beam turns from there. */
    private static final Vec3 LAMP = new Vec3(114.5, 182.5, -43.5);
    private static final double BEAM = 170, TURN = 0.012;

    private static final Vec3 HAZE = new Vec3(0.21, 0.24, 0.3), CLOUD = new Vec3(0.17, 0.2, 0.27), SNOW = new Vec3(0.8, 0.87, 1);
    /** From this far out the storm is all round whoever goes there. */
    private static final double EDGE = 150, IN_IT = 215;
    /** A flash inside the storm: at most one in this many ticks, and how long it glows. */
    private static final int FLASH_EVERY = 420, FLASH = 16;

    private final NightSky sky = new NightSky();
    private final HighClouds clouds = new HighClouds(0xC01D, 330, 0.44f, 0.12f);
    private final StormWall storm = new StormWall();
    private final Flakes snow = new Flakes(new Flakes.Kind(26, 0.11f, 0, 0.5f, true), 4200, 0x5E0L);
    private final FarLevel level = new FarLevel("cold_storage", new Vector3f(MOONLIGHT).mul(1.35f));
    private @Nullable VertexBuffer figures;

    ColdScene() {
        super(ColdStorage.ORIGIN, 300, 300);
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
        double inside = Noise.step(EDGE, IN_IT, Math.hypot(eye.x - origin.x, eye.z - origin.z)), gust = Skies.strength(Weather.SNOW);
        return new float[] {(float) Mth.lerp(inside, 95 - 15 * gust, 3), (float) Mth.lerp(inside, 390 - 50 * gust, 34)};
    }

    @Override
    boolean sky(Frame frame, Runnable setupFog) {
        sky.render((float) (frame.time() % 1_000_000), frame.modelView(), setupFog);
        return true;
    }

    @Override
    void behind(Frame frame) {
        Backdrop drop = Backdrop.behind(frame, HighClouds.REACH);
        clouds.draw(drop, frame, CLOUD, 0.94);
        drop.done();
        level.draw(frame, reach(frame.eye(), 0));
    }

    @Override
    void veil(Frame frame) {
        double strength = Skies.strength(Weather.SNOW);
        if (figures == null) figures = figures();
        long beat = (long) Math.floor(frame.time() / FLASH_EVERY);
        double since = frame.time() - beat * FLASH_EVERY - 40;
        // Soft and seldom: it glows up in the storm and never lights the town.
        boolean flashes = Noise.at(0xF1A5, beat, 0, 0) > 0.55 && since > 0 && since < FLASH && !Minecraft.getInstance().options.hideLightningFlash().get();
        double flash = flashes ? Math.min(since / 3, 1 - since / FLASH) * strength : 0;
        // The storm stands behind the mountain and the ship, also where they are only drawn from afar.
        level.depth(frame, reach(frame.eye(), 0));
        storm.draw(frame, origin, figures, haze(frame.eye()), strength, flash, (float) (Noise.at(0xF1A6, beat * 3, 0, 0) * Mth.TWO_PI * 2));
        beam(frame, origin.add(LAMP));
        // The wind comes from the sea in the north.
        snow.draw(frame, 0.22 + 0.78 * strength, new Vec3(-0.03 - 0.16 * strength, -0.07 - 0.05 * strength, 0.02 + 0.13 * strength), SNOW, 0.85f);
    }

    /** Two headlands in the sea, and ships that wait for the storm to end. */
    private static VertexBuffer figures() {
        FarMesh out = new FarMesh();
        int plain = 0xFFFFFF;
        headland(out, -150, -148, 58, 64, 1);
        headland(out, 158, -140, 46, 48, 2);
        for (double[] ship : new double[][] {{-52, -200, 1}, {28, -209, 0.8}, {84, -192, 0.65}}) {
            double x = ship[0], z = ship[1], k = ship[2], y = 58;
            out.box(x - 20 * k, y, z - 2, x + 20 * k, y + 7 * k, z + 2, plain).box(x - 24 * k, y + 5 * k, z - 2, x - 16 * k, y + 11 * k, z + 2, plain).box(x + 17 * k, y + 6 * k, z - 1, x + 32 * k, y + 8 * k, z + 1, plain);
            for (int mast = -1; mast <= 1; mast++) {
                double mx = x + mast * 12 * k, high = (mast == 0 ? 56 : 46) * k;
                out.box(mx - 0.7, y, z - 0.7, mx + 0.7, y + high, z + 0.7, plain);
                for (int yard = 1; yard <= 3; yard++) out.box(mx - (8 - yard * 1.4) * k, y + high * (0.25 + yard * 0.2), z - 0.5, mx + (8 - yard * 1.4) * k, y + high * (0.25 + yard * 0.2) + 1.6 * k, z + 0.5, plain);
            }
        }
        return out.done();
    }

    private static void headland(FarMesh out, double cx, double cz, double wide, double high, int seed) {
        for (double x = -wide; x < wide; x += 6) for (double z = -wide; z < wide; z += 6) {
            double r = Math.hypot(cx + x, cz + z), d = Math.hypot(x, z) / wide + (Noise.fbm(seed, x / 20, z / 20, 2) - 0.5) * 0.7;
            // Only where it stands among the sheets.
            if (r < 199 || r > 222 || d > 1) continue;
            double y = 56 + Math.round(high * Math.sqrt(1 - d) * (0.7 + 0.6 * Noise.at(seed, x / 14, 0, z / 14)) / 4) * 4;
            out.box(cx + x, 30, cz + z, cx + x + 6, y, cz + z + 6, 0xFFFFFF);
        }
    }

    /** Two beams, opposite each other, going round. */
    private static void beam(Frame frame, Vec3 lamp) {
        Paint.start(true);
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        Matrix4f pose = frame.turned();
        BufferBuilder out = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        Vec3 from = lamp.subtract(frame.eye());
        for (int which = 0; which < 2; which++) {
            double a = frame.time() * TURN % Mth.TWO_PI + which * Math.PI;
            Vec3 way = new Vec3(Math.cos(a), -0.05, Math.sin(a)), to = from.add(way.scale(BEAM)), across = way.cross(from.add(to).scale(0.5)).normalize();
            for (int side = -1; side <= 1; side += 2) {
                corner(out, pose, from, 0.3f);
                corner(out, pose, to, 0);
                corner(out, pose, to.add(across.scale(side * 13)), 0);
                corner(out, pose, from.add(across.scale(side * 1.2)), 0);
            }
        }
        BufferUploader.drawWithShader(out.buildOrThrow());
        Paint.end();
    }

    private static void corner(BufferBuilder out, Matrix4f pose, Vec3 at, float alpha) {
        out.addVertex(pose, (float) at.x, (float) at.y, (float) at.z).setColor(1, 0.9f, 0.65f, alpha);
    }

    @Override
    void light(Vec3 eye, float skyLight, int block, Vector3f colors) {
        colors.sub(skyLight * (1 - MOONLIGHT.x), skyLight * (1 - MOONLIGHT.y), skyLight * (1 - MOONLIGHT.z));
        colors.max(new Vector3f(0.03f, 0.04f, 0.07f));
    }
}
