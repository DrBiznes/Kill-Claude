package com.killclaude.world.hub.gate.client;

import com.killclaude.net.GatePayload.Phase;
import com.killclaude.rooms.content.hub.HubLayout;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * The light in the frame. It starts as a spark when a run is called and grows as the levels are built, so how far it is shows from all over
 * the island. Once they stand it bursts out of the frame and settles into a funnel, and when the party leaves it burns white.
 */
final class GateLight {
    private GateLight() {}

    /** Squares to a block. */
    private static final int FINE = 2;
    private static final double SEEN_FROM = 260;
    /** How wide the spark is before anything stands, and the light once it reaches every corner. */
    private static final double SPARK = 0.16, FULL = 1.5;
    private static final int BURST_TICKS = 26;

    private static double radius, before, power, powerBefore;
    /** Ticks since it reached the frame, or -1. */
    private static int stands = -1;
    private static int ticks;

    static void reset() {
        radius = before = power = powerBefore = 0;
        stands = -1;
    }

    static void tick(ClientLevel level) {
        ticks++;
        before = radius;
        powerBefore = power;
        Phase phase = GateClient.now().phase();
        boolean here = HubLayout.of(level) != null, on = here && phase != Phase.QUIET, full = on && GateClient.now().built() >= 100;
        Vec3 c = here ? HubLayout.LAND.world(HubLayout.LAND.gateMiddle()) : Vec3.ZERO;
        if (on && radius == 0) {
            sound(level, c, SoundEvents.BEACON_ACTIVATE, 3, 0.7f);
            sound(level, c, SoundEvents.FIRECHARGE_USE, 3, 0.6f);
        }
        double wants = !on ? 0 : full ? FULL : SPARK + 0.8 * GateClient.now().built() / 100;
        radius = on || radius > 0.02 ? Mth.lerp(full ? 0.22 : on ? 0.08 : 0.2, radius, wants) : 0;
        if (!on && radius < 0.02) radius = 0;
        power = Mth.lerp(0.06, power, phase == Phase.LEAVING ? 1 : 0);
        if (!full) stands = -1;
        else if (++stands == 2) {
            sound(level, c, SoundEvents.END_PORTAL_SPAWN, 1.2f, 1.25f);
            sound(level, c, SoundEvents.GENERIC_EXPLODE.value(), 2, 0.6f);
        }
        if (!on) return;
        if (ticks % 70 == 0) sound(level, c, SoundEvents.BEACON_AMBIENT, 2.5f, 1.1f);
        particles(level, c, full);
    }

    private static void sound(ClientLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playLocalSound(at.x, at.y, at.z, sound, SoundSource.BLOCKS, volume, pitch, false);
    }

    /** Embers off the platform into the light, and sparks out of it when it bursts. */
    private static void particles(ClientLevel level, Vec3 c, boolean full) {
        RandomSource random = level.random;
        double w = HubLayout.LAND.wide() / 2, h = HubLayout.LAND.tall() / 2;
        for (int i = 0; i < (full ? 3 : 5); i++) {
            // This kind flies to where it is put, from as far off as its speed says.
            double a = random.nextDouble() * Math.PI * 2, r = Math.min(1, radius) * random.nextDouble();
            level.addAlwaysVisibleParticle(ParticleTypes.PORTAL, true, c.x + Math.cos(a) * r * w, c.y + Math.sin(a) * r * h - 1, c.z + 0.5, Math.cos(a) * 5, Math.sin(a) * 4, 3 + random.nextDouble() * 5);
        }
        if (stands < 2 || stands > 8) return;
        for (int i = 0; i < 24; i++) {
            double a = random.nextDouble() * Math.PI * 2, r = random.nextDouble();
            level.addAlwaysVisibleParticle(i % 2 == 0 ? ParticleTypes.END_ROD : ParticleTypes.WAX_ON, true, c.x + Math.cos(a) * r * w, c.y + Math.sin(a) * r * h, c.z + 1,
                    Math.cos(a) * 0.12, Math.sin(a) * 0.12, 0.25 + random.nextDouble() * 0.35);
        }
    }

    static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || HubLayout.of(mc.level) == null || radius <= 0 && before <= 0) return;
        Vec3 c = HubLayout.LAND.world(HubLayout.LAND.gateMiddle()), camera = event.getCamera().getPosition();
        double w = HubLayout.LAND.wide(), h = HubLayout.LAND.tall();
        if (c.distanceToSqr(camera) > SEEN_FROM * SEEN_FROM || !event.getFrustum().isVisible(AABB.ofSize(c, w, h, 14))) return;
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double time = (ticks + partial) / 20, r = Mth.lerp(partial, before, radius), light = Mth.lerp(partial, powerBefore, power);
        double out = stands < 0 ? 0 : burst((stands + partial) / BURST_TICKS), in = Mth.clamp(r - 0.3, 0, 1) * (1.1 + light);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(c.x - camera.x, c.y - camera.y, c.z - camera.z);
        Matrix4f matrix = pose.last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer quads = buffers.getBuffer(RenderType.debugQuads());
        int across = (int) Math.round(w * FINE), up = (int) Math.round(h * FINE);
        for (int i = 0; i < across; i++) {
            for (int k = 0; k < up; k++) {
                double x = (i + 0.5) / across * 2 - 1, y = (k + 0.5) / up * 2 - 1, d = Math.sqrt(x * x + y * y);
                int cell = i * 131 + k;
                double edge = r + 0.07 * Swirl.noise(cell, (int) (time * 6));
                if (d > edge) continue;
                int rgb = r < FULL - 0.1 && d > edge - 0.09 ? Swirl.rim(cell, time) : Swirl.colour(x, y, cell, time, light + out * 0.5);
                corner(quads, matrix, i, k, across, up, w, h, in, out, rgb);
                corner(quads, matrix, i + 1, k, across, up, w, h, in, out, rgb);
                corner(quads, matrix, i + 1, k + 1, across, up, w, h, in, out, rgb);
                corner(quads, matrix, i, k + 1, across, up, w, h, in, out, rgb);
            }
        }
        buffers.endBatch(RenderType.debugQuads());
        pose.popPose();
    }

    /** Out at once, back slowly. */
    private static double burst(double t) {
        return t >= 1 ? 0 : Math.sin(Math.PI * Math.pow(t, 0.45));
    }

    private static void corner(VertexConsumer quads, Matrix4f matrix, int i, int k, int across, int up, double w, double h, double in, double out, int rgb) {
        double x = (double) i / across * 2 - 1, y = (double) k / up * 2 - 1, near = Math.max(0, 1 - Math.sqrt(x * x + y * y));
        // The platform with the way up is to the south.
        double z = near * near * out * 7 - near * in * 1.3;
        quads.addVertex(matrix, (float) (x * w / 2), (float) (y * h / 2), (float) z).setColor(0xFF000000 | rgb);
    }
}
