package com.killclaude.rooms.content.parked.ending.drive.client;

import com.killclaude.rooms.content.parked.ending.drive.GuardianRideEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** A final boss's own model, without the gray boxes on it and without the Keeper inside. */
final class GuardianRideRenderer extends GeoEntityRenderer<GuardianRideEntity> {
    GuardianRideRenderer(EntityRendererProvider.Context context) {
        super(context, new Model());
        this.shadowRadius = 1.7f;
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    private static final class Model extends GeoModel<GuardianRideEntity> {
        private static ResourceLocation at(GuardianRideEntity ride, String folder, String end) {
            return ride.machine().boss.withPath(name -> folder + "/entity/" + name + end);
        }

        @Override
        public ResourceLocation getModelResource(GuardianRideEntity ride) {
            return at(ride, "geo", ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(GuardianRideEntity ride) {
            return at(ride, "textures", ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(GuardianRideEntity ride) {
            return at(ride, "animations", ".animation.json");
        }
    }

    @Override
    public void preRender(PoseStack pose, GuardianRideEntity ride, BakedGeoModel model, @Nullable MultiBufferSource buffers, @Nullable VertexConsumer buffer,
            boolean isReRender, float partialTick, int light, int overlay, int colour) {
        for (GeoBone bone : model.topLevelBones()) hide(bone);
        super.preRender(pose, ride, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
    }

    private static void hide(GeoBone bone) {
        if (bone.getName().startsWith("box_") || bone.getName().equals("keeper")) bone.setHidden(true);
        else bone.getChildBones().forEach(GuardianRideRenderer::hide);
    }
}
