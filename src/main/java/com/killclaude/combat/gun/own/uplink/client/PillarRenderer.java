package com.killclaude.combat.gun.own.uplink.client;

import com.killclaude.combat.gun.own.uplink.UplinkTuning;
import com.killclaude.combat.gun.shot.client.ShotRenderer;
import com.killclaude.combat.gun.own.uplink.PillarShot;
import com.killclaude.enemy.client.KcRenderTypes;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;

/** Uplink's pillar. First a thread from the sky and a ring that closes on the spot; then a bright core in two shells of our colour that turn, as high as one can see. */
final class PillarRenderer extends EntityRenderer<PillarShot> {
    private static final float HIGH = 140;
    private static final int BRIGHT = 0xD8FFFA;

    PillarRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0;
    }

    @Override
    public boolean shouldRender(PillarShot shot, Frustum frustum, double x, double y, double z) {
        return true;
    }

    @Override
    public void render(PillarShot shot, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = shot.tickCount + partial, radius = (float) UplinkTuning.UPLINK_RADIUS;
        pose.pushPose();
        if (age < UplinkTuning.UPLINK_LOCK) {
            float part = age / UplinkTuning.UPLINK_LOCK;
            column(buffers.getBuffer(KcRenderTypes.SOLID), pose, 0.03f + 0.03f * part, 0, BRIGHT, 255);
            ring(buffers.getBuffer(KcRenderTypes.GLOW), pose, radius * (1.6f - 0.6f * part), age * 12, 200);
        } else {
            float grown = Math.min(1, (age - UplinkTuning.UPLINK_LOCK) / 3), beat = 1 + 0.08f * Mth.sin(age * 2.3f);
            column(buffers.getBuffer(KcRenderTypes.SOLID), pose, 0.4f * grown * beat, age * 9, BRIGHT, 255);
            VertexConsumer glow = buffers.getBuffer(KcRenderTypes.GLOW);
            column(glow, pose, 0.85f * grown * beat, -age * 6, ShotRenderer.TEAL, 120);
            column(glow, pose, radius * 0.72f * grown, age * 3, ShotRenderer.TEAL, 38);
            ring(glow, pose, radius, -age * 10, 220);
        }
        pose.popPose();
    }

    /** Two boxes at half a right angle to each other, which from afar is round enough. */
    private static void column(VertexConsumer to, PoseStack pose, float half, float turned, int rgb, int alpha) {
        for (int i = 0; i < 2; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(turned + i * 45));
            KcRenderTypes.box(to, pose.last(), -half, 0, -half, half, HIGH, half, rgb, alpha);
            pose.popPose();
        }
    }

    private static void ring(VertexConsumer to, PoseStack pose, float radius, float turned, int alpha) {
        for (int i = 0; i < 24; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(turned + i * 15));
            KcRenderTypes.box(to, pose.last(), radius - 0.07f, 0.03f, -0.13f * radius * 0.6f, radius + 0.07f, i % 2 == 0 ? 0.5f : 0.12f, 0.13f * radius * 0.6f, ShotRenderer.TEAL, alpha);
            pose.popPose();
        }
    }

    @Override
    public ResourceLocation getTextureLocation(PillarShot shot) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
