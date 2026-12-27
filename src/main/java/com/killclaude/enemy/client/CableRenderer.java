package com.killclaude.enemy.client;

import com.killclaude.enemy.DaemonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * The cables between a Daemon and its friends, with a light that runs along each towards the friend. Drawn from the level, like
 * the telegraphs: whoever sees only one end still sees where the cable goes.
 */
final class CableRenderer {
    private CableRenderer() {}

    private static final double MAX_DISTANCE = 64;
    private static final int PIECES = 14;
    private static final double SAG = 0.5;
    private static final float DARK = 0.085f, LIGHT = 0.055f;

    static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        PoseStack poseStack = event.getPoseStack();
        if (mc.level == null || poseStack == null) return;
        Vec3 camera = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer buffer = null;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof DaemonEntity daemon) || daemon.distanceToSqr(camera) > MAX_DISTANCE * MAX_DISTANCE) continue;
            for (Entity friend : daemon.friends()) {
                if (buffer == null) buffer = buffers.getBuffer(KcRenderTypes.GLOW);
                cable(buffer, poseStack.last(), middle(daemon, partial).subtract(camera), middle(friend, partial).subtract(camera), (daemon.tickCount + partial) / 16f);
            }
        }
        if (buffer != null) buffers.endBatch(KcRenderTypes.GLOW);
    }

    private static Vec3 middle(Entity entity, float partial) {
        return entity.getPosition(partial).add(0, entity.getBbHeight() * 0.5, 0);
    }

    /** Points are relative to the camera, so a point is also the way it is looked at. */
    private static void cable(VertexConsumer buffer, PoseStack.Pose pose, Vec3 from, Vec3 to, float time) {
        Vec3 last = from;
        for (int i = 1; i <= PIECES; i++) {
            double t = i / (double) PIECES;
            Vec3 next = from.lerp(to, t).add(0, -SAG * 4 * t * (1 - t), 0);
            Vec3 side = next.subtract(last).cross(next);
            if (side.lengthSqr() > 1.0e-6) {
                side = side.normalize();
                double pulse = t - time;
                pulse -= Math.floor(pulse);
                int bright = pulse > 0.85 ? 255 : 175;
                piece(buffer, pose, last, next, side.scale(DARK), 14, 14, 22, 170);
                piece(buffer, pose, last, next, side.scale(pulse > 0.85 ? LIGHT * 1.7 : LIGHT), bright, bright, bright, 235);
            }
            last = next;
        }
    }

    private static void piece(VertexConsumer buffer, PoseStack.Pose pose, Vec3 a, Vec3 b, Vec3 side, int red, int green, int blue, int alpha) {
        KcRenderTypes.quad(buffer, pose,
                (float) (a.x - side.x), (float) (a.y - side.y), (float) (a.z - side.z), (float) (a.x + side.x), (float) (a.y + side.y), (float) (a.z + side.z),
                (float) (b.x + side.x), (float) (b.y + side.y), (float) (b.z + side.z), (float) (b.x - side.x), (float) (b.y - side.y), (float) (b.z - side.z),
                red, green, blue, alpha);
    }
}
