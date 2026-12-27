package com.killclaude.enemy.client;

import com.killclaude.enemy.BarrierEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;

/** A Guardrail's wall: a white outline that fills from below, then two striped rails between posts. It blinks before it goes. */
public class BarrierRenderer extends EntityRenderer<BarrierEntity> {
    private static final int WHITE = 0xFFFFFF, DARK = 0x2B2A27, LIGHT = 0xF0EEE6, CLAY = 0xC4694C;
    private static final float POST_EVERY = 1.25f, STRIPE = 0.36f, EDGE = 0.04f;
    /** Ticks it takes to come up out of the floor. */
    private static final float RISES = 3;

    public BarrierRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(BarrierEntity barrier, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource buffers, int light) {
        float half = barrier.length() * 0.5f, thick = BarrierEntity.THICK * 0.5f, tall = BarrierEntity.HEIGHT;
        poseStack.pushPose();
        if (!barrier.isAlongX()) poseStack.mulPose(Axis.YP.rotationDegrees(90));
        PoseStack.Pose pose = poseStack.last();
        if (!barrier.stands()) {
            float done = barrier.warning(partialTick);
            VertexConsumer glow = buffers.getBuffer(KcRenderTypes.GLOW);
            KcRenderTypes.box(glow, pose, -half - 0.08f, 0.01f, -thick - 0.08f, half + 0.08f, 0.03f, thick + 0.08f, DARK, 130);
            KcRenderTypes.box(glow, pose, -half, 0.02f, -thick, half, 0.05f, thick, WHITE, 200);
            KcRenderTypes.box(glow, pose, -half, 0.05f, -thick, half, tall * done, thick, WHITE, 60);
            for (int end = -1; end <= 1; end += 2) KcRenderTypes.box(glow, pose, end * half - EDGE, 0, -thick, end * half + EDGE, tall, thick, WHITE, 200);
            KcRenderTypes.box(glow, pose, -half, tall - EDGE, -thick, half, tall + EDGE, thick, WHITE, 200);
            poseStack.popPose();
            return;
        }
        float left = barrier.left(partialTick);
        float up = Mth.clamp((BarrierEntity.STANDS - left) / RISES, 0.1f, 1);
        // Going, it blinks: thin for a moment, then there again.
        boolean thin = left < BarrierEntity.FADES && (int) left % 6 < 3;
        VertexConsumer buffer = buffers.getBuffer(thin ? KcRenderTypes.GLOW : KcRenderTypes.SOLID);
        int alpha = thin ? 110 : 255;
        poseStack.translate(0, (up - 1) * tall, 0);
        pose = poseStack.last();
        int posts = Math.max(2, Math.round(half * 2 / POST_EVERY) + 1);
        for (int i = 0; i < posts; i++) {
            float x = Mth.lerp(i / (posts - 1f), -half + 0.1f, half - 0.1f);
            KcRenderTypes.box(buffer, pose, x - 0.1f, 0, -thick * 0.6f, x + 0.1f, tall - 0.05f, thick * 0.6f, DARK, alpha);
        }
        rail(buffer, pose, half, 0.28f, 0.68f, thick, alpha);
        rail(buffer, pose, half, 0.95f, tall, thick, alpha);
        poseStack.popPose();
    }

    private static void rail(VertexConsumer buffer, PoseStack.Pose pose, float half, float from, float to, float thick, int alpha) {
        int stripes = Math.max(3, Math.round(half * 2 / STRIPE));
        for (int i = 0; i < stripes; i++) {
            KcRenderTypes.box(buffer, pose, Mth.lerp(i / (float) stripes, -half, half), from, -thick, Mth.lerp((i + 1f) / stripes, -half, half), to, thick, i % 2 == 0 ? CLAY : LIGHT, alpha);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(BarrierEntity barrier) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
