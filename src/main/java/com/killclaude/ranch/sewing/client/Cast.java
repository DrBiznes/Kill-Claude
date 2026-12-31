package com.killclaude.ranch.sewing.client;

import com.killclaude.KcIds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.instance.InstancedAnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.util.RenderUtil;

/** A Blockbench model that stands for no entity: what is in the sewing room, and what a pet wears. One of these has one clock, however often it is drawn. */
public final class Cast implements GeoAnimatable {
    private static final Map<String, Renderer> RENDERERS = new HashMap<>();
    private static int made;

    private final int id = made++;
    private final String model;
    private final RawAnimation rest;
    private final AnimationController<Cast> controller;
    private final AnimatableInstanceCache cache = new InstancedAnimatableInstanceCache(this);
    private Predicate<String> hidden = bone -> false;
    private ToIntFunction<String> tint = bone -> 0;

    /** @param rest what it does all the time */
    public Cast(String model, String rest) {
        this.model = model;
        this.rest = RawAnimation.begin().thenLoop(rest);
        this.controller = new AnimationController<>(this, 2, state -> state.setAndContinue(this.rest));
    }

    /** What it can do once when asked to ({@link #play}). */
    public Cast can(String animation, int times) {
        controller.triggerableAnim(animation, RawAnimation.begin().thenPlayXTimes(animation, times));
        return this;
    }

    public void play(String animation) {
        controller.tryTriggerAnimation(animation);
    }

    /**
     * Standing on the origin with its front to -Z.
     *
     * @param hidden the bones that don't show, with all that hangs on them
     * @param tint   the colour for a bone, or 0 for its own
     */
    public void draw(PoseStack pose, MultiBufferSource buffers, Predicate<String> hidden, ToIntFunction<String> tint, int light, float partialTick) {
        this.hidden = hidden;
        this.tint = tint;
        pose.pushPose();
        // The library puts an object in the middle of a block, a little above its floor.
        pose.translate(-0.5, -0.51, -0.5);
        RENDERERS.computeIfAbsent(model, Renderer::new).render(pose, this, buffers, null, null, light, partialTick);
        pose.popPose();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(controller);
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public double getTick(Object ignored) {
        return RenderUtil.getCurrentTick();
    }

    private static final class Renderer extends GeoObjectRenderer<Cast> {
        Renderer(String model) {
            super(new DefaultedEntityGeoModel<>(KcIds.id(model)));
            ResourceLocation glow = KcIds.id("textures/entity/" + model + "_glowmask.png");
            if (Minecraft.getInstance().getResourceManager().getResource(glow).isPresent()) addRenderLayer(new AutoGlowingGeoLayer<>(this));
        }

        /** Two of one model share its bones, so each has to be posed again for its own turn. */
        @Override
        public long getInstanceId(Cast cast) {
            return cast.id;
        }

        /** The library moves an object to the middle of its block again for the glow, which would then hang beside what glows. */
        @Override
        public void preRender(PoseStack pose, Cast cast, BakedGeoModel model, @Nullable MultiBufferSource buffers, @Nullable VertexConsumer buffer, boolean again,
                float partialTick, int light, int overlay, int colour) {
            super.preRender(pose, cast, model, buffers, buffer, again, partialTick, light, overlay, colour);
            if (again) pose.translate(-0.5, -0.51, -0.5);
        }

        @Override
        public void renderRecursively(PoseStack pose, Cast cast, GeoBone bone, RenderType type, MultiBufferSource buffers, @Nullable VertexConsumer buffer, boolean again,
                float partialTick, int light, int overlay, int colour) {
            if (cast.hidden.test(bone.getName())) return;
            int own = cast.tint.applyAsInt(bone.getName());
            super.renderRecursively(pose, cast, bone, type, buffers, buffer, again, partialTick, light, overlay, own == 0 ? colour : own | 0xFF000000);
        }
    }
}
