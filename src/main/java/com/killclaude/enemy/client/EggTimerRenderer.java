package com.killclaude.enemy.client;

import com.killclaude.enemy.boss.EggTimerEntity;
import com.killclaude.enemy.boss.EggTimerEntity.Cue;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The Egg Timer, the blue clock hands it sweeps the room with, and the ring it has to stand on, teal while it counts. */
public class EggTimerRenderer extends BossRenderer<EggTimerEntity> {
    private static final int HAND = 0x3FA9F5, TIP = 0xFFF1D6;

    public EggTimerRenderer(EntityRendererProvider.Context context, ResourceLocation id, float shadowRadius) {
        super(context, id, shadowRadius);
    }

    /** Its hands and its ring are looked at with the boss out of the picture. */
    @Override
    public boolean shouldRender(EggTimerEntity boss, Frustum frustum, double x, double y, double z) {
        return !boss.waits() && (boss.distanceToSqr(x, y, z) < 48 * 48 || super.shouldRender(boss, frustum, x, y, z));
    }

    @Override
    public void render(EggTimerEntity boss, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(boss, yaw, partialTick, pose, buffers, light);
        float time = boss.tickCount + partialTick;
        Vec3 here = boss.getPosition(partialTick);
        float floor = (float) (boss.telegraphFloorY() - here.y);
        for (int hand = 0; hand < boss.sweepingHands(); hand++) hand(boss, hand * 180f, floor, pose, buffers);
        Cue cue = boss.shownCue();
        if (cue == Cue.NONE) return;
        Vec3 middle = boss.middle().subtract(here);
        float edge = (float) EggTimerEntity.RING + 0.5f, beat = 0.5f + 0.5f * Mth.sin(time * (cue.isNow() ? 0.35f : 0.15f));
        Cues.ring((float) middle.x, (float) middle.y + 0.05f, (float) middle.z, edge - 0.3f, edge, 0, 255, pose, buffers);
        Cues.ring((float) middle.x, (float) middle.y + 0.04f, (float) middle.z, 0, edge - 0.3f, 0, (int) ((cue.isNow() ? 70 : 25) + 50 * beat), pose, buffers);
        Cues.words(cue.text(), cue.isNow(), time, 4.6, pose, buffers, entityRenderDispatcher, getFont());
    }

    /** Low enough to jump: a bar with a head like an arrow, along the sand. */
    private static void hand(EggTimerEntity boss, float turned, float floor, PoseStack pose, MultiBufferSource buffers) {
        float length = boss.telegraphLength() - 0.5f;
        pose.pushPose();
        pose.translate(0, floor, 0);
        pose.mulPose(Axis.YP.rotationDegrees(-boss.handYaw() - turned));
        VertexConsumer out = buffers.getBuffer(KcRenderTypes.SOLID);
        KcRenderTypes.box(out, pose.last(), -0.14f, 0.15f, 1.2f, 0.14f, 0.45f, length - 2, HAND, 255);
        for (int i = 0; i < 4; i++) {
            float half = 0.75f - i * 0.19f, from = length - 2 + i * 0.5f;
            KcRenderTypes.box(out, pose.last(), -half, 0.12f, from, half, 0.48f, from + 0.5f, i == 3 ? TIP : HAND, 255);
        }
        pose.popPose();
    }
}
