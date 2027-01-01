package com.killclaude.rooms.content.parked.ending.boss.client;

import com.killclaude.KcIds;
import com.killclaude.rooms.content.parked.ending.boss.ActorEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.util.Color;

/** Draws whichever model an actor of the last fight wears. Teal beats on what is there to be hit. */
public final class ActorRenderer<T extends ActorEntity> extends GeoEntityRenderer<T> {
    public ActorRenderer(EntityRendererProvider.Context context) {
        super(context, new Model<>());
        addRenderLayer(new AutoGlowingGeoLayer<>(this));
    }

    private static final class Model<T extends ActorEntity> extends GeoModel<T> {
        private static ResourceLocation at(ActorEntity actor, String folder, String end) {
            return KcIds.id(folder + "/entity/" + actor.model() + end);
        }

        @Override
        public ResourceLocation getModelResource(T actor) {
            return at(actor, "geo", ".geo.json");
        }

        @Override
        public ResourceLocation getTextureResource(T actor) {
            return at(actor, "textures", ".png");
        }

        @Override
        public ResourceLocation getAnimationResource(T actor) {
            return at(actor, "animations", ".animation.json");
        }
    }

    @Override
    public void scaleModelForRender(float wide, float high, PoseStack pose, T actor, BakedGeoModel model, boolean isReRender, float partialTick, int light, int overlay) {
        super.scaleModelForRender(wide * actor.size(), high * actor.size(), pose, actor, model, isReRender, partialTick, light, overlay);
    }

    @Override
    public void preRender(PoseStack pose, T actor, BakedGeoModel model, @Nullable MultiBufferSource buffers, @Nullable VertexConsumer buffer,
            boolean isReRender, float partialTick, int light, int overlay, int colour) {
        for (GeoBone bone : model.topLevelBones()) hide(actor, bone);
        super.preRender(pose, actor, model, buffers, buffer, isReRender, partialTick, light, overlay, colour);
    }

    /** The model is shared, so whatever isn't hidden has to be shown again. */
    private static void hide(ActorEntity actor, GeoBone bone) {
        bone.setHidden(actor.hides(bone.getName()));
        for (GeoBone child : bone.getChildBones()) hide(actor, child);
    }

    @Override
    public Color getRenderColor(T actor, float partialTick, int light) {
        if (!actor.isOpen()) return super.getRenderColor(actor, partialTick, light);
        float beat = 0.35f + 0.25f * Mth.sin((actor.tickCount + partialTick) * 0.35f);
        return Color.ofRGBA(1 - beat * 0.75f, 1f, 1 - beat * 0.15f, 1f);
    }

    @Override
    protected float getDeathMaxRotation(T actor) {
        return 0;
    }
}
