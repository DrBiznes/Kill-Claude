package com.killclaude.rooms.chest.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/** The light of a chest: the shaft that shows a shut one from far off, and what breaks out of it when it opens. Square and in steps, like a beacon's. */
final class ChestLight {
    private ChestLight() {}

    private static final int STEPS = 16;
    /** The shaft is gone when we stand before the chest, and whole from here on. */
    private static final double GONE = 5, WHOLE = 20;
    private static final int RAYS = 9;

    /** One over every chest that calls. After the clouds: they don't write depth, so anything drawn before them ends up behind. */
    static void shafts(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_WEATHER || mc.level == null) return;
        Vec3 eye = event.getCamera().getPosition();
        double now = ChestViews.now();
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        for (ChestView view : ChestViews.all()) {
            // Without its chunk there is nothing in front of it either, and it would shine through a mountain.
            if (!view.calls() || view.friendOpens(now) || !mc.level.isLoaded(view.pos)) continue;
            Vec3 at = Vec3.atBottomCenterOf(view.pos);
            pose.pushPose();
            pose.translate(at.x - eye.x, at.y - eye.y, at.z - eye.z);
            shaft(pose, buffers, view.kind.glow, at.distanceTo(eye), now);
            pose.popPose();
        }
        buffers.endBatch(RenderType.beaconBeam(BeaconRenderer.BEAM_LOCATION, true));
    }

    /** From the floor of a chest nobody has opened yet. It is wider far off, so that it never gets thinner than a few pixels. */
    private static void shaft(PoseStack pose, MultiBufferSource buffers, int colour, double far, double now) {
        float strong = (float) Mth.clamp((far - GONE) / (WHOLE - GONE), 0, 1);
        if (strong <= 0) return;
        float breath = 0.9f + 0.1f * (float) Math.sin(now * 0.08), wide = (float) (0.16 + 0.004 * Math.min(far, 100));
        // Something that moves catches the eye: every few seconds a brighter piece runs up it.
        float runs = (float) (now % 60 / 30);
        column(pose, buffers, colour, 0.85f * strong * breath, runs, 0, 20, wide, wide, wide);
        column(pose, buffers, colour, 0.32f * strong * breath, runs, 0, 14, wide * 2.4f, wide * 2.4f, wide * 2.4f);
    }

    /** Fades towards its top in steps. It reaches {@code x} and {@code z} from its middle at the bottom, and {@code top} instead of {@code x} at the top. @param runs how far up the brighter piece is, over 1 for none */
    static void column(PoseStack pose, MultiBufferSource buffers, int colour, float alpha, float runs, float from, float height, float x, float z, float top) {
        VertexConsumer out = buffers.getBuffer(RenderType.beaconBeam(BeaconRenderer.BEAM_LOCATION, true));
        PoseStack.Pose at = pose.last();
        float grow = top / x - 1;
        for (int i = 0; i < STEPS; i++) {
            float low = i / (float) STEPS, high = (i + 1) / (float) STEPS, a = alpha * (float) Math.pow(1 - low, 1.4) * (1 + Math.max(0, 1 - 6 * Math.abs(low - runs))), y = from + low * height, y2 = from + high * height;
            float x1 = x * (1 + grow * low), z1 = z * (1 + grow * low), x2 = x * (1 + grow * high), z2 = z * (1 + grow * high);
            quad(out, at, colour, a, a, -x1, y, -z1, x1, y, -z1, x2, y2, -z2, -x2, y2, -z2);
            quad(out, at, colour, a, a, x1, y, -z1, x1, y, z1, x2, y2, z2, x2, y2, -z2);
            quad(out, at, colour, a, a, x1, y, z1, -x1, y, z1, -x2, y2, z2, x2, y2, z2);
            quad(out, at, colour, a, a, -x1, y, z1, -x1, y, -z1, -x2, y2, -z2, -x2, y2, z2);
        }
    }

    /** A fan of rays behind what comes up, turned towards us. */
    static void rays(PoseStack pose, MultiBufferSource buffers, int colour, Vec3 from, float length, float alpha, double now) {
        pose.pushPose();
        pose.translate(from.x, from.y, from.z);
        pose.mulPose(Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
        pose.translate(0, 0, -0.35);
        VertexConsumer out = buffers.getBuffer(RenderType.beaconBeam(BeaconRenderer.BEAM_LOCATION, true));
        for (int i = 0; i < RAYS; i++) {
            double way = Math.toRadians((i - (RAYS - 1) / 2.0) * 20 + 9 * Math.sin(now * 0.05 + i * 1.7));
            float far = length * (0.75f + 0.25f * (float) Math.sin(now * 0.11 + i * 2.3)), half = 0.05f + 0.045f * (i % 3);
            float dx = (float) Math.sin(way), dy = (float) Math.cos(way);
            quad(out, pose.last(), colour, alpha, 0, -dy * 0.03f, dx * 0.03f, 0, dy * 0.03f, -dx * 0.03f, 0, dx * far + dy * half * far, dy * far - dx * half * far, 0, dx * far - dy * half * far, dy * far + dx * half * far, 0);
        }
        pose.popPose();
    }

    /** A flat band through these points, turned towards us: whole at the first, gone at the last. */
    static void ribbon(PoseStack pose, MultiBufferSource buffers, int colour, List<Vec3> way, float half, Vec3 origin) {
        VertexConsumer out = buffers.getBuffer(RenderType.beaconBeam(BeaconRenderer.BEAM_LOCATION, true));
        Vec3 eye = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().subtract(origin);
        int all = way.size();
        for (int i = 0; i + 1 < all; i++) {
            Vec3 a = way.get(i), b = way.get(i + 1);
            if (a.distanceToSqr(b) < 1e-7) continue;
            Vec3 side = b.subtract(a).cross(eye.subtract(a)).normalize();
            float from = 1 - i / (float) all, to = 1 - (i + 1) / (float) all;
            Vec3 wide = side.scale(half * from), thin = side.scale(half * to);
            for (float in : new float[] {1, 0.4f}) {
                // The colour, and a white heart in it.
                int shade = in == 1 ? colour : 0xFFFFFF;
                float strong = in == 1 ? 0.75f : 0.6f;
                quad(out, pose.last(), shade, strong * from, strong * to, f(a.x - wide.x * in), f(a.y - wide.y * in), f(a.z - wide.z * in), f(a.x + wide.x * in), f(a.y + wide.y * in), f(a.z + wide.z * in),
                        f(b.x + thin.x * in), f(b.y + thin.y * in), f(b.z + thin.z * in), f(b.x - thin.x * in), f(b.y - thin.y * in), f(b.z - thin.z * in));
            }
        }
    }

    private static float f(double d) {
        return (float) d;
    }

    private static void quad(VertexConsumer out, PoseStack.Pose at, int colour, float near, float far, float... p) {
        for (int i = 0; i < 4; i++) {
            int alpha = (int) (255 * Mth.clamp(i < 2 ? near : far, 0, 1));
            // From the middle of the beam's picture, where it is white.
            out.addVertex(at, p[i * 3], p[i * 3 + 1], p[i * 3 + 2]).setColor(alpha << 24 | colour & 0xFFFFFF).setUv(0.5f, 0.5f).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(at, 0, 1, 0);
        }
    }
}
