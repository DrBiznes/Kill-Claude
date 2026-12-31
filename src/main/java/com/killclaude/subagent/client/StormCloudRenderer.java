package com.killclaude.subagent.client;

import com.killclaude.KcIds;
import com.killclaude.ranch.sewing.client.GrandLook;
import com.killclaude.subagent.StormCloudEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.util.Color;

/** The Storm's thundercloud: it puffs up, squeezes before the bolt and springs back. The room darkens for a beat when the bolt falls. */
final class StormCloudRenderer extends GeoEntityRenderer<StormCloudEntity> {
    private static final int DIM_TICKS = 8;
    private static final double DIM_NEAR = 32;
    private static final ShapeSkins SKINS = new ShapeSkins("cloud");
    private static final ClothesLayer.Fit FIT = new ClothesLayer.Fit("cloud", ClothesLayer.Spot.at(19, 0, 1.7f),
            ClothesLayer.Spot.collar(1.5, 11, -6, 7, 1.5f), ClothesLayer.Spot.at(3, 7, 1.5f));

    StormCloudRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(KcIds.id("subagent_cloud")));
        addRenderLayer(new ClothesLayer<>(this, cloud -> FIT));
    }

    @Override
    public Color getRenderColor(StormCloudEntity cloud, float partialTick, int light) {
        return Color.ofOpaque(GrandLook.tint(cloud));
    }

    @Override
    public ResourceLocation getTextureLocation(StormCloudEntity cloud) {
        return SKINS.of(cloud.skin());
    }

    @Override
    public void preRender(PoseStack pose, StormCloudEntity cloud, BakedGeoModel model, @Nullable MultiBufferSource buffers, @Nullable VertexConsumer buffer,
            boolean isReRender, float partialTick, int light, int overlay, int colour) {
        if (!isReRender) {
            float age = cloud.tickCount + partialTick;
            float grown = 0.3f + 0.7f * Mth.clamp(age / 8, 0, 1);
            // Squeezed flat and wide just before the bolt.
            float squeeze = cloud.struck() == 0 ? Mth.clamp((age - 9) / 7, 0, 1) * 0.35f : 0;
            float breathe = Mth.sin(age * 0.5f) * 0.04f;
            pose.scale(grown * (1 + squeeze + breathe), grown * (1 - squeeze - breathe), grown * (1 + squeeze + breathe));
        }
        super.preRender(pose, cloud, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
    }

    @Override
    protected void applyRotations(StormCloudEntity cloud, PoseStack pose, float age, float yaw, float partialTick, float scale) {
        pose.mulPose(Axis.YP.rotationDegrees(180 - cloud.getYRot()));
    }

    /** Over the whole picture, under the hotbar. */
    static void dim(GuiGraphics g, float partialTick) {
        Minecraft game = Minecraft.getInstance();
        if (game.level == null || game.player == null) return;
        float most = 0;
        for (Entity entity : game.level.entitiesForRendering()) {
            if (!(entity instanceof StormCloudEntity cloud) || cloud.distanceTo(game.player) > DIM_NEAR) continue;
            float age = cloud.tickCount + partialTick;
            // It darkens as the cloud squeezes, and clears after the bolt.
            float dark = cloud.struck() > 0 ? 1 - (age - cloud.struck()) / DIM_TICKS : (age - 10) / 6;
            most = Math.max(most, Mth.clamp(dark, 0, 1));
        }
        if (most > 0) g.fill(0, 0, g.guiWidth(), g.guiHeight(), (int) (most * 80) << 24 | 0x05070C);
    }
}
