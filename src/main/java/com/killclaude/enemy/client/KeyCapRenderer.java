package com.killclaude.enemy.client;

import com.killclaude.KcIds;
import com.killclaude.enemy.boss.KeyCapEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Locale;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** A keyboard key: a white shadow that fills up, then the key coming down on it. */
final class KeyCapRenderer extends GeoEntityRenderer<KeyCapEntity> {
    private static final float HALF = KeyCapEntity.SIZE / 2, DROP = 15;

    KeyCapRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(KcIds.ATK_TUTORIAL_KEY));
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    @Override
    public void render(KeyCapEntity key, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = key.tickCount + partialTick;
        float left = key.isDown() ? 0 : Mth.clamp((KeyCapEntity.LANDS - age) / KeyCapEntity.FALL, 0, 1);
        if (!key.isDown()) shadow(buffers.getBuffer(KcRenderTypes.FLOOR), pose.last(), Mth.clamp(age / KeyCapEntity.LANDS, 0, 1));
        if (left >= 1) return;
        pose.pushPose();
        pose.translate(0, left * DROP, 0);
        super.render(key, yaw, partialTick, pose, buffers, light);
        pose.popPose();
    }

    private static void shadow(VertexConsumer floor, PoseStack.Pose pose, float progress) {
        square(floor, pose, 0.02f, HALF + 0.08f, 12, 12, 20, 125);
        square(floor, pose, 0.025f, HALF, 255, 255, 255, 60);
        square(floor, pose, 0.03f, HALF * progress, 255, 255, 255, 175);
    }

    private static void square(VertexConsumer floor, PoseStack.Pose pose, float y, float half, int r, int g, int b, int a) {
        KcRenderTypes.quad(floor, pose, -half, y, -half, -half, y, half, half, y, half, half, y, -half, r, g, b, a);
    }

    @Override
    public ResourceLocation getTextureLocation(KeyCapEntity key) {
        return KcIds.id("textures/entity/tutorial_key_" + key.legend().toLowerCase(Locale.ROOT) + ".png");
    }
}
