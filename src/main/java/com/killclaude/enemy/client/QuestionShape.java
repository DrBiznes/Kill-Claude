package com.killclaude.enemy.client;

import com.killclaude.KcIds;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.util.GeckoLibUtil;

/** The question mark's model without a creature behind it: there can be forty in the air, and all of them hold still in themselves. */
final class QuestionShape implements GeoAnimatable {
    private static final ResourceLocation ORANGE = KcIds.id("textures/entity/tutorial_question.png"), BLUE = KcIds.id("textures/entity/tutorial_question_blue.png");
    private static final QuestionShape ORANGE_ONE = new QuestionShape(ORANGE), BLUE_ONE = new QuestionShape(BLUE);
    private static final GeoObjectRenderer<QuestionShape> RENDERER = new GeoObjectRenderer<>(new DefaultedEntityGeoModel<QuestionShape>(KcIds.id("tutorial_question")) {
        @Override
        public ResourceLocation getTextureResource(QuestionShape shape) {
            return shape.texture;
        }
    });

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final ResourceLocation texture;

    private QuestionShape(ResourceLocation texture) {
        this.texture = texture;
    }

    /** Standing on the origin, front to -Z. At full brightness from every side, because its colour is a rule. */
    static void draw(boolean blue, PoseStack pose, MultiBufferSource buffers, float partialTick) {
        pose.pushPose();
        // The renderer is made for blocks and starts in the middle of one.
        pose.translate(-0.5, -0.51, -0.5);
        RENDERER.render(pose, blue ? BLUE_ONE : ORANGE_ONE, buffers, RenderType.beaconBeam(blue ? BLUE : ORANGE, false), null, LightTexture.FULL_BRIGHT, partialTick);
        pose.popPose();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {}

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.geoCache;
    }

    @Override
    public double getTick(Object shape) {
        return 0;
    }
}
