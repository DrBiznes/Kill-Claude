package com.killclaude.utility.thermalpaste.client;

import com.killclaude.KcIds;
import com.killclaude.utility.thermalpaste.ThermalPasteEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/** The tube in the air as its icon; on the floor a flat puddle as wide as it reaches, two layers turning against each other. */
public class ThermalPasteRenderer extends ThrownItemRenderer<ThermalPasteEntity> {
    private static final ResourceLocation PUDDLE = KcIds.id("textures/entity/thermal_paste_puddle.png");

    public ThermalPasteRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(ThermalPasteEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float radius = entity.radius();
        if (radius <= 0) {
            super.render(entity, yaw, partial, pose, buffers, light);
            return;
        }
        float time = entity.tickCount + partial;
        // It thins out in its last second.
        float left = Math.clamp((ThermalPasteEntity.LIFE - time) / 20f, 0.2f, 1f);
        layer(pose, buffers, radius * 1.08f, time * 0.4f, 0.02f, (int) (210 * left));
        layer(pose, buffers, radius * (0.72f + 0.05f * (float) Math.sin(time * 0.15f)), -time * 0.9f, 0.035f, (int) (150 * left));
    }

    private void layer(PoseStack pose, MultiBufferSource buffers, float half, float turn, float up, int alpha) {
        pose.pushPose();
        pose.translate(0, up, 0);
        pose.mulPose(Axis.YP.rotationDegrees(turn));
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentEmissive(PUDDLE));
        PoseStack.Pose at = pose.last();
        corner(out, at, -half, -half, 0, 0, alpha);
        corner(out, at, -half, half, 0, 1, alpha);
        corner(out, at, half, half, 1, 1, alpha);
        corner(out, at, half, -half, 1, 0, alpha);
        pose.popPose();
    }

    private static void corner(VertexConsumer out, PoseStack.Pose at, float x, float z, float u, float v, int alpha) {
        out.addVertex(at, x, 0, z).setColor(255, 255, 255, alpha).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT).setNormal(at, 0, 1, 0);
    }
}
