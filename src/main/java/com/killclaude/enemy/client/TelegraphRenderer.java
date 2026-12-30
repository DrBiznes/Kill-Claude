package com.killclaude.enemy.client;

import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.FloorMarks;
import com.killclaude.enemy.KcEnemyEntity;
import com.killclaude.enemy.ParcelEntity;
import com.killclaude.enemy.PatchEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * White floor telegraphs ("this area is about to be hit"), drawn in world space from a level render
 * stage rather than from the entity renderers, so a telegraph still draws when its enemy is
 * off-screen or frustum-culled. Everything needed comes from the enemy's synced data.
 *
 * Each telegraph is a dark underlay + faint white outline of the whole area + a bright white fill
 * that grows with telegraph progress + a flash over the last few ticks. The dark underlay is what
 * keeps a white telegraph readable on a white floor.
 */
final class TelegraphRenderer {
    private TelegraphRenderer() {}

    private static final double MAX_DISTANCE = 96;
    private static final float FLASH_TICKS = 5f;

    private static final float LINE_EDGE = 0.08f;

    private static final float RING_INNER = 1.0f;
    private static final float RING_OUTER = 2.2f;
    private static final float RING_EDGE = 0.12f;
    private static final int RING_SEGMENTS = 40;

    static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        PoseStack poseStack = event.getPoseStack();
        if (level == null || poseStack == null) return;

        Vec3 camera = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer buffer = null;

        for (Entity entity : level.entitiesForRendering()) {
            if (entity instanceof ParcelEntity parcel && parcel.landing().distanceToSqr(camera) <= MAX_DISTANCE * MAX_DISTANCE) {
                if (buffer == null) buffer = begin(poseStack, camera, buffers);
                Vec3 at = parcel.landing();
                float progress = parcel.progress(partial), left = (1 - progress) * ParcelEntity.FLIGHT_TICKS;
                drawFan(buffer, poseStack.last(), (float) at.x, (float) at.y, (float) at.z, 0, ParcelEntity.RADIUS, 180, progress, left <= FLASH_TICKS && (int) left % 3 != 0);
                continue;
            }
            if (entity instanceof PatchEntity patch && patch.distanceToSqr(camera) <= MAX_DISTANCE * MAX_DISTANCE) {
                if (buffer == null) buffer = begin(poseStack, camera, buffers);
                drawPatch(buffer, poseStack.last(), patch, partial);
                continue;
            }
            if (entity instanceof FloorMarks marked && entity.distanceToSqr(camera) <= MAX_DISTANCE * MAX_DISTANCE) {
                for (FloorMarks.Mark mark : marked.floorMarks(partial)) {
                    if (buffer == null) buffer = begin(poseStack, camera, buffers);
                    drawMark(buffer, poseStack, mark);
                }
            }
            if (!(entity instanceof KcEnemyEntity enemy)) continue;
            if (enemy.getEnemyState() != EnemyState.TELEGRAPH) continue;
            KcEnemyEntity.TelegraphShape shape = enemy.telegraphShape();
            if (shape == KcEnemyEntity.TelegraphShape.NONE) continue;
            if (enemy.distanceToSqr(camera) > MAX_DISTANCE * MAX_DISTANCE) continue;

            if (buffer == null) buffer = begin(poseStack, camera, buffers);
            PoseStack.Pose pose = poseStack.last();
            Vec3 origin = enemy.telegraphOrigin(partial);
            float x = (float) origin.x, z = (float) origin.z;
            float y = enemy.telegraphFloorY();
            float progress = enemy.telegraphProgress(partial);
            boolean flash = isFlashing(enemy, partial);

            if (shape == KcEnemyEntity.TelegraphShape.LINE) {
                drawLine(buffer, pose, x, y, z, enemy.aimYaw(), enemy.telegraphLength(), enemy.telegraphHalfWidth(), progress, flash);
            } else if (shape == KcEnemyEntity.TelegraphShape.FAN) {
                drawFan(buffer, pose, x, y, z, enemy.aimYaw(), enemy.telegraphLength(), enemy.telegraphHalfWidth(), progress, flash);
            } else {
                drawRing(buffer, pose, x, y, z, progress, flash);
            }
        }

        if (buffer != null) {
            buffers.endBatch(KcRenderTypes.FLOOR);
            poseStack.popPose();
        }
    }

    private static VertexConsumer begin(PoseStack poseStack, Vec3 camera, MultiBufferSource buffers) {
        poseStack.pushPose();
        poseStack.translate(-camera.x, -camera.y, -camera.z);
        return buffers.getBuffer(KcRenderTypes.FLOOR);
    }

    /** Over the last few ticks the whole shape blinks at full brightness, 2 ticks on / 1 off. */
    private static boolean isFlashing(KcEnemyEntity enemy, float partial) {
        float ticks = enemy.clientTelegraphTicks(partial);
        float remaining = enemy.telegraphDuration() - ticks;
        return remaining <= FLASH_TICKS && ((int) ticks) % 3 != 0;
    }

    private static void drawLine(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z,
                                 float yaw, float length, float half, float progress, boolean flash) {
        float rad = yaw * Mth.DEG_TO_RAD;
        float dx = -Mth.sin(rad);
        float dz = Mth.cos(rad);
        strip(buffer, pose, x, y + 0.020f, z, dx, dz, -LINE_EDGE, length + LINE_EDGE, half + LINE_EDGE, 12, 12, 20, 125);
        strip(buffer, pose, x, y + 0.025f, z, dx, dz, 0f, length, half, 255, 255, 255, 60);
        strip(buffer, pose, x, y + 0.030f, z, dx, dz, 0f, length * progress, half, 255, 255, 255, 175);
        if (flash) strip(buffer, pose, x, y + 0.035f, z, dx, dz, 0f, length, half, 255, 255, 255, 255);
    }

    private static void drawFan(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z,
                                float yaw, float length, float halfAngle, float progress, boolean flash) {
        drawFan(buffer, pose, x, y, z, yaw, 0, length, halfAngle, progress, flash);
    }

    private static void drawFan(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z,
                                float yaw, float inner, float length, float halfAngle, float progress, boolean flash) {
        float middle = (yaw + 90) * Mth.DEG_TO_RAD, half = halfAngle * Mth.DEG_TO_RAD;
        arc(buffer, pose, x, y + 0.020f, z, middle - half, middle + half, Math.max(0, inner - RING_EDGE), length + RING_EDGE, 12, 12, 20, 125);
        arc(buffer, pose, x, y + 0.025f, z, middle - half, middle + half, inner, length, 255, 255, 255, 60);
        arc(buffer, pose, x, y + 0.030f, z, middle - half, middle + half, inner, Mth.lerp(progress, inner, length), 255, 255, 255, 175);
        if (flash) arc(buffer, pose, x, y + 0.035f, z, middle - half, middle + half, inner, length, 255, 255, 255, 255);
    }

    /** Drawn level and then sheared, so that it lies on a floor that tips. */
    private static void drawMark(VertexConsumer buffer, PoseStack poseStack, FloorMarks.Mark mark) {
        poseStack.pushPose();
        poseStack.translate(mark.at().x, mark.at().y, mark.at().z);
        poseStack.last().pose().mul(new Matrix4f().m21(mark.slopeZ()));
        if (mark.fan()) drawFan(buffer, poseStack.last(), 0, 0, 0, mark.yaw(), mark.inner(), mark.length(), mark.half(), mark.progress(), mark.flash());
        else drawLine(buffer, poseStack.last(), 0, 0, 0, mark.yaw(), mark.length(), mark.half(), mark.progress(), mark.flash());
        poseStack.popPose();
    }

    /** White like any telegraph while it warns. What stays has a look of its own: threads for a web, a glow for embers. */
    private static void drawPatch(VertexConsumer buffer, PoseStack.Pose pose, PatchEntity patch, float partial) {
        float x = (float) patch.getX(), y = (float) patch.getY(), z = (float) patch.getZ(), r = patch.radius();
        if (patch.isWarning()) {
            float progress = patch.progress(partial), left = (1 - progress) * patch.kind().warning;
            // An ember is only an outline until it burns: there are many of them.
            if (patch.kind() == PatchEntity.Kind.EMBER) annulus(buffer, pose, x, y + 0.025f, z, r - 0.07f, r, 255, 255, 255, 200);
            else drawFan(buffer, pose, x, y, z, 0, r, 180, progress, left <= FLASH_TICKS && (int) left % 3 != 0);
            return;
        }
        // It fades over the last fifth of its time.
        float strength = Math.min(1, patch.left(partial) * 5);
        if (patch.kind() == PatchEntity.Kind.WEB) {
            annulus(buffer, pose, x, y + 0.020f, z, 0, r, 40, 40, 52, (int) (120 * strength));
            for (int i = 0; i < 8; i++) {
                float angle = i * Mth.PI / 4;
                strip(buffer, pose, x, y + 0.028f, z, Mth.cos(angle), Mth.sin(angle), 0, r, 0.035f, 250, 249, 245, (int) (230 * strength));
            }
            for (float ring : new float[] {0.35f, 0.65f, 1f}) annulus(buffer, pose, x, y + 0.030f, z, r * ring - 0.06f, r * ring, 250, 249, 245, (int) (230 * strength));
        } else if (patch.kind() == PatchEntity.Kind.EMBER) {
            float beat = 0.85f + 0.15f * Mth.sin((patch.tickCount + partial) * 0.5f + patch.getId());
            annulus(buffer, pose, x, y + 0.020f, z, 0, r, 120, 40, 8, (int) (190 * strength));
            annulus(buffer, pose, x, y + 0.025f, z, 0, r * 0.75f * beat, 255, 138, 30, (int) (220 * strength));
            annulus(buffer, pose, x, y + 0.030f, z, 0, r * 0.35f * beat, 255, 220, 140, (int) (235 * strength));
        } else if (patch.kind() == PatchEntity.Kind.INK) {
            // A blot with a wet shine, and a pale rim so that it shows on black type too.
            annulus(buffer, pose, x, y + 0.020f, z, 0, r, 14, 12, 26, (int) (235 * strength));
            annulus(buffer, pose, x, y + 0.025f, z, r - 0.1f, r, 150, 150, 190, (int) (150 * strength));
            annulus(buffer, pose, x - r * 0.3f, y + 0.030f, z - r * 0.3f, 0, r * 0.18f, 90, 90, 140, (int) (160 * strength));
        }
    }

    /** A flat strip along (dx, dz) from distance s0 to s1, {@code half} wide on each side. */
    private static void strip(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float dx, float dz,
                              float s0, float s1, float half, int r, int g, int b, int a) {
        if (s1 <= s0) return;
        float px = -dz * half;
        float pz = dx * half;
        float ax = x + dx * s0;
        float az = z + dz * s0;
        float bx = x + dx * s1;
        float bz = z + dz * s1;
        KcRenderTypes.quad(buffer, pose,
                ax - px, y, az - pz,
                ax + px, y, az + pz,
                bx + px, y, bz + pz,
                bx - px, y, bz - pz,
                r, g, b, a);
    }

    private static void drawRing(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float progress, boolean flash) {
        annulus(buffer, pose, x, y + 0.020f, z, RING_INNER - RING_EDGE, RING_OUTER + RING_EDGE, 12, 12, 20, 125);
        annulus(buffer, pose, x, y + 0.025f, z, RING_INNER, RING_OUTER, 255, 255, 255, 60);
        annulus(buffer, pose, x, y + 0.030f, z, RING_INNER, RING_INNER + (RING_OUTER - RING_INNER) * progress, 255, 255, 255, 175);
        if (flash) annulus(buffer, pose, x, y + 0.035f, z, RING_INNER, RING_OUTER, 255, 255, 255, 255);
    }

    private static void annulus(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float r0, float r1,
                                int r, int g, int b, int a) {
        arc(buffer, pose, x, y, z, 0, Mth.TWO_PI, r0, r1, r, g, b, a);
    }

    private static void arc(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float z, float from, float to, float r0, float r1,
                            int r, int g, int b, int a) {
        if (r1 <= r0) return;
        float step = (to - from) / RING_SEGMENTS;
        float c0 = Mth.cos(from);
        float s0 = Mth.sin(from);
        for (int i = 1; i <= RING_SEGMENTS; i++) {
            float c1 = Mth.cos(from + step * i);
            float s1 = Mth.sin(from + step * i);
            KcRenderTypes.quad(buffer, pose,
                    x + c0 * r0, y, z + s0 * r0,
                    x + c0 * r1, y, z + s0 * r1,
                    x + c1 * r1, y, z + s1 * r1,
                    x + c1 * r0, y, z + s1 * r0,
                    r, g, b, a);
            c0 = c1;
            s0 = s1;
        }
    }
}
