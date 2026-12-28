package com.killclaude.rooms.content.frontier.client;

import com.killclaude.KcIds;
import com.killclaude.rooms.content.frontier.TinEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** Draws a {@link TinEntity} as whatever it says it is: geo, animation and texture by its kind's name. */
final class TinRenderer extends GeoEntityRenderer<TinEntity> {
    /** @param glows whether its kinds bring a glowmask. The targets bring none, and a layer without one draws them pink. */
    TinRenderer(EntityRendererProvider.Context context, boolean glows) {
        super(context, new GeoModel<>() {
            @Override
            public ResourceLocation getModelResource(TinEntity tin) {
                return KcIds.id("geo/entity/" + model(tin) + ".geo.json");
            }

            @Override
            public ResourceLocation getTextureResource(TinEntity tin) {
                return KcIds.id("textures/entity/" + tin.kind() + ".png");
            }

            @Override
            public ResourceLocation getAnimationResource(TinEntity tin) {
                return KcIds.id("animations/entity/" + model(tin) + ".animation.json");
            }
        });
        if (glows) addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    /** The gold duck is the duck. */
    private static String model(TinEntity tin) {
        return tin.kind().equals("target_duck_gold") ? "target_duck" : tin.kind();
    }
}
