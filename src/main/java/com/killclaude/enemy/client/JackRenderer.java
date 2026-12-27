package com.killclaude.enemy.client;

import com.killclaude.enemy.EnemyState;
import com.killclaude.enemy.boss.JackEntity;
import com.killclaude.enemy.boss.JackEntity.Cue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Jack: a borrowed model on a spring in a box drawn here, his boxing glove, and a teal ring round the crate to throw back. */
public class JackRenderer extends BossRenderer<JackEntity> {
    private static final int SIDE = 0x5E9C58, EDGE = 0xE9D9B0, INSIDE = 0x35322E, SPRING = 0xB9BCC2, GLOVE = 0xC8553D, CUFF = 0xF1E7D0;
    private static final float HALF = 1.4f, HIGH = 1.9f;

    public JackRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    /** His crates are looked at with him out of the picture. */
    @Override
    public boolean shouldRender(JackEntity boss, Frustum frustum, double x, double y, double z) {
        return boss.distanceToSqr(x, y, z) < 48 * 48 || super.shouldRender(boss, frustum, x, y, z);
    }

    @Override
    public void render(JackEntity boss, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float time = boss.tickCount + partialTick, out = boss.out(partialTick), turn = -Mth.lerp(partialTick, boss.yRotO, boss.getYRot());
        boolean down = boss.getEnemyState() == EnemyState.STUNNED;
        if (out > 0.05f) {
            pose.pushPose();
            if (down) {
                // Over the front edge.
                pose.mulPose(Axis.YP.rotationDegrees(turn));
                pose.translate(0, HIGH, HALF);
                pose.mulPose(Axis.XP.rotationDegrees(70));
                pose.mulPose(Axis.YP.rotationDegrees(-turn));
            } else {
                pose.translate(0, HIGH * out - 2.2 * (1 - out) + 0.08 * Mth.sin(time * 0.2f), 0);
            }
            pose.scale(0.75f, 0.75f, 0.75f);
            super.render(boss, yaw, partialTick, pose, buffers, light);
            pose.popPose();
        }
        box(turn, out, boss.isOut() ? 0 : 0.04f * Mth.sin(time * 1.6f), pose, buffers);
        float glove = boss.gloveOut(partialTick);
        if (glove > 0.1f) glove(glove, -boss.gloveYaw(), pose, buffers);
        Cue cue = boss.shownCue();
        Vec3 crate = boss.crateToThrow();
        if (cue != Cue.THROW || crate == null) return;
        Vec3 at = crate.subtract(boss.getPosition(partialTick));
        float beat = 0.5f + 0.5f * Mth.sin(time * 0.35f);
        Cues.ring((float) at.x, (float) at.y - 0.44f, (float) at.z, 1f, 1.25f + 0.2f * beat, 0, 255, pose, buffers);
        // Right in front of you it would cover everything.
        if (entityRenderDispatcher.camera.getPosition().distanceToSqr(crate) < 5 * 5) return;
        pose.pushPose();
        pose.translate(at.x, at.y, at.z);
        Cues.words(cue.text(), true, time, 1.5, pose, buffers, entityRenderDispatcher, getFont());
        pose.popPose();
    }

    private static void box(float turn, float open, float shake, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer out = buffers.getBuffer(KcRenderTypes.SOLID);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        pose.translate(shake, 0, 0);
        float in = HALF - 0.15f, low = HIGH - 0.2f;
        for (int side = 0; side < 4; side++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(side * 90));
            KcRenderTypes.box(out, pose.last(), -HALF + 0.01f, 0.05f, in, HALF - 0.01f, low, HALF - 0.02f, SIDE, 255);
            KcRenderTypes.box(out, pose.last(), -HALF, low, in - 0.03f, HALF, HIGH, HALF, EDGE, 255);
            KcRenderTypes.box(out, pose.last(), HALF - 0.2f, 0, HALF - 0.2f, HALF + 0.02f, HIGH, HALF + 0.02f, EDGE, 255);
            pose.popPose();
        }
        KcRenderTypes.box(out, pose.last(), -in, 0.04f, -in, in, 0.1f, in, INSIDE, 255);
        // The crank, and the lid on its hinge at the back.
        KcRenderTypes.box(out, pose.last(), HALF, 0.85f, -0.1f, HALF + 0.45f, 1.05f, 0.1f, SPRING, 255);
        KcRenderTypes.box(out, pose.last(), HALF + 0.35f, 0.85f, -0.1f, HALF + 0.5f, 1.45f, 0.1f, GLOVE, 255);
        pose.translate(0, HIGH, -HALF);
        pose.mulPose(Axis.XP.rotationDegrees(-110 * open));
        KcRenderTypes.box(out, pose.last(), -HALF - 0.05f, 0, 0, HALF + 0.05f, 0.18f, HALF * 2 + 0.05f, EDGE, 255);
        KcRenderTypes.box(out, pose.last(), -HALF + 0.3f, 0.18f, 0.3f, HALF - 0.3f, 0.22f, HALF * 2 - 0.3f, SIDE, 255);
        pose.popPose();
    }

    private static void glove(float far, float turn, PoseStack pose, MultiBufferSource buffers) {
        VertexConsumer out = buffers.getBuffer(KcRenderTypes.SOLID);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        pose.translate(0, 1.2, 0);
        // As many turns however long it is.
        for (int i = 0; i < 12; i++) {
            float at = 1.2f + (far - 1.2f) * i / 12, wide = i % 2 == 0 ? 0.32f : 0.2f;
            if (far > 1.6f) KcRenderTypes.box(out, pose.last(), -wide, -wide, at, wide, wide, at + 0.12f, SPRING, 255);
        }
        KcRenderTypes.box(out, pose.last(), -0.45f, -0.45f, far - 0.3f, 0.45f, 0.45f, far, CUFF, 255);
        KcRenderTypes.box(out, pose.last(), -0.75f, -0.65f, far, 0.75f, 0.65f, far + 1.2f, GLOVE, 255);
        KcRenderTypes.box(out, pose.last(), 0.6f, -0.2f, far + 0.1f, 1f, 0.4f, far + 0.8f, GLOVE, 255);
        pose.popPose();
    }
}
