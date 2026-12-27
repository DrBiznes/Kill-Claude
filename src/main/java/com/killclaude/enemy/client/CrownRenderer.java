package com.killclaude.enemy.client;

import com.killclaude.enemy.KcEnemyEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

/**
 * The shape that floats over an enemy with a modifier (docs/ENEMIES.md §5). Told apart by shape and never by colour, since the
 * colours belong to attacks. A few boxes each, so they are drawn here and need no model.
 */
final class CrownRenderer {
    private CrownRenderer() {}

    private static final double MAX_DISTANCE = 64;
    /** Over the head, and over the name. */
    private static final double ABOVE = 1.0;
    private static final float SCALE = 1 / 12f, RIM = 0.45f;
    private static final int LIGHT = 0xFAF9F5, DARK = 0x1F1E1D;

    /** Each box as x, y, z, width, height, depth, in twelfths of a block round the middle. */
    private static final Map<String, float[][]> SHAPES = Map.of(
            "ignited", new float[][] {{-2, -3, -2, 4, 3, 4}, {-1.5f, 0, -1.5f, 3, 2, 3}, {-0.5f, 2, -1, 2, 2, 2}, {0, 4, -0.5f, 1, 1.5f, 1}},
            "shocking", new float[][] {{0, 1, -0.75f, 2, 3, 1.5f}, {-1, 0, -0.75f, 2, 2, 1.5f}, {-1, -1, -0.75f, 3, 1, 1.5f}, {0, -3, -0.75f, 1.5f, 2, 1.5f}, {-0.5f, -4, -0.75f, 1, 1, 1.5f}},
            "frozen", new float[][] {{-4, 2, -1, 8, 1.5f, 2}, {-3.5f, -1, -0.75f, 1.5f, 3, 1.5f}, {-0.75f, -4, -0.75f, 1.5f, 6, 1.5f}, {2, -0.5f, -0.75f, 1.5f, 2.5f, 1.5f}},
            "echoing", new float[][] {{-4, -4, -0.5f, 8, 1, 1}, {-4, 3, -0.5f, 8, 1, 1}, {-4, -3, -0.5f, 1, 6, 1}, {3, -3, -0.5f, 1, 6, 1},
                    {-1.5f, -1.5f, -0.5f, 3, 1, 1}, {-1.5f, 0.5f, -0.5f, 3, 1, 1}, {-1.5f, -0.5f, -0.5f, 1, 1, 1}, {0.5f, -0.5f, -0.5f, 1, 1, 1}},
            "verbose", new float[][] {{-4, -1, -0.75f, 8, 5, 1.5f}, {-3, -3, -0.75f, 2, 2, 1.5f}});
    /** Three dots in the bubble, on both sides. */
    private static final float[][] DOTS = {{-2.75f, 1, -0.85f, 1, 1, 1.7f}, {-0.5f, 1, -0.85f, 1, 1, 1.7f}, {1.75f, 1, -0.85f, 1, 1, 1.7f}};

    static void onRenderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        PoseStack poseStack = event.getPoseStack();
        if (mc.level == null || poseStack == null) return;
        Vec3 camera = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        // First every rim and then every shape, or the two would take the buffer from each other.
        for (boolean rim : new boolean[] {true, false}) {
            VertexConsumer buffer = null;
            for (Entity entity : mc.level.entitiesForRendering()) {
                if (!(entity instanceof KcEnemyEntity enemy) || !enemy.isAlive() || enemy.distanceToSqr(camera) > MAX_DISTANCE * MAX_DISTANCE) continue;
                float[][] shape = SHAPES.get(enemy.modifierId());
                if (shape == null) continue;
                if (buffer == null) buffer = buffers.getBuffer(rim ? KcRenderTypes.GLOW : KcRenderTypes.SOLID);
                draw(poseStack, buffer, enemy, shape, enemy.getPosition(partial).subtract(camera), enemy.tickCount + partial, rim);
            }
            if (buffer != null) buffers.endBatch(rim ? KcRenderTypes.GLOW : KcRenderTypes.SOLID);
        }
    }

    private static void draw(PoseStack poseStack, VertexConsumer buffer, KcEnemyEntity enemy, float[][] shape, Vec3 at, float age, boolean rim) {
        poseStack.pushPose();
        poseStack.translate(at.x, at.y + enemy.getBbHeight() + ABOVE + Math.sin(age * 0.1) * 0.05, at.z);
        poseStack.mulPose(Axis.YP.rotationDegrees(age * 2.5f));
        poseStack.scale(SCALE, SCALE, SCALE);
        boxes(poseStack.last(), buffer, shape, rim ? RIM : 0, rim ? DARK : LIGHT, rim ? 170 : 255);
        if (!rim && enemy.modifierId().equals("verbose")) boxes(poseStack.last(), buffer, DOTS, 0, DARK, 255);
        poseStack.popPose();
    }

    private static void boxes(PoseStack.Pose pose, VertexConsumer buffer, float[][] shape, float more, int rgb, int alpha) {
        for (float[] b : shape) KcRenderTypes.box(buffer, pose, b[0] - more, b[1] - more, b[2] - more, b[0] + b[3] + more, b[1] + b[4] + more, b[2] + b[5] + more, rgb, alpha);
    }
}
