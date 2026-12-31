package com.killclaude.ranch.play.client;

import com.killclaude.KcIds;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.instance.InstancedAnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.util.RenderUtil;

/**
 * One thing on the play things drawn with a model of our own and no entity behind it (docs/ENEMIES.md §8, "The ranch's models"). Make one object
 * for each thing that moves by itself and keep it: the object is its place in its animations. Client thread only.
 */
public final class RanchModel implements GeoAnimatable {
    private static final Map<String, GeoObjectRenderer<RanchModel>> RENDERERS = new HashMap<>();

    /** What code does to the bones, each time it is drawn and after its animation. All that share a model share its bones: set what you change every time. */
    public interface Bones {
        /** Null if the model has none of that name. */
        @org.jetbrains.annotations.Nullable GeoBone get(String name);

        /** In radians, the other way round than Blockbench for x and y. */
        default void turn(String name, float x, float y, float z) {
            GeoBone bone = get(name);
            if (bone != null) bone.updateRotation(x, y, z);
        }

        /** From where it is modelled, in pixels: right as the model sees it, up, and to its back. */
        default void move(String name, float x, float y, float z) {
            GeoBone bone = get(name);
            if (bone != null) bone.updatePosition(x, y, z);
        }

        default void show(String name, boolean shown) {
            GeoBone bone = get(name);
            if (bone != null) bone.setHidden(!shown);
        }
    }

    private final AnimatableInstanceCache cache = new InstancedAnimatableInstanceCache(this);
    private final String model;
    private final ResourceLocation texture;
    private final double offset;
    private RawAnimation plays = RawAnimation.begin().thenLoop("idle");
    private String loop = "idle";
    private boolean again;
    private Consumer<Bones> hook = bones -> {};

    /** @param model as {@code ranch_mat_2x3}, with the picture of that name */
    public RanchModel(String model) {
        this(model, model, 0);
    }

    /**
     * @param texture as {@code ranch_car_teal}
     * @param offset  how many ticks it is ahead of others in its loops
     */
    public RanchModel(String model, String texture, double offset) {
        this.model = model;
        this.texture = KcIds.id("textures/entity/" + texture + ".png");
        this.offset = offset;
    }

    /** What it does from now on, over and over. The same again changes nothing. */
    public RanchModel loop(String animation) {
        if (animation.equals(loop)) return this;
        loop = animation;
        plays = RawAnimation.begin().thenLoop(animation);
        return this;
    }

    /** Does this once, from its start also in the middle of it, and then goes on with its loop. */
    public void play(String animation) {
        plays = RawAnimation.begin().thenPlay(animation).thenLoop(loop);
        again = true;
    }

    /** Instead of the last one. */
    public RanchModel bones(Consumer<Bones> hook) {
        this.hook = hook;
        return this;
    }

    /** Where the pose is, one is a block: standing on the origin, front to -Z. */
    public void draw(PoseStack pose, MultiBufferSource buffers, int light, float partialTick) {
        pose.pushPose();
        // The renderer is made for blocks and starts in the middle of one.
        pose.translate(-0.5, -0.51, -0.5);
        RENDERERS.computeIfAbsent(model, RanchModel::renderer).render(pose, this, buffers, RenderType.entityCutoutNoCull(texture), null, light, partialTick);
        pose.popPose();
    }

    private static GeoObjectRenderer<RanchModel> renderer(String model) {
        GeoObjectRenderer<RanchModel> renderer = new GeoObjectRenderer<>(new DefaultedEntityGeoModel<RanchModel>(KcIds.id(model)) {
            @Override
            public ResourceLocation getTextureResource(RanchModel one) {
                return one.texture;
            }

            @Override
            public void setCustomAnimations(RanchModel one, long id, AnimationState<RanchModel> state) {
                one.hook.accept(name -> getBone(name).orElse(null));
            }
        });
        if (Minecraft.getInstance().getResourceManager().getResource(KcIds.id("textures/entity/" + model + "_glowmask.png")).isPresent()) renderer.addRenderLayer(new AutoGlowingGeoLayer<>(renderer));
        return renderer;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, 0, state -> {
            if (again) state.getController().forceAnimationReset();
            again = false;
            return state.setAndContinue(plays);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public double getTick(Object ignored) {
        return RenderUtil.getCurrentTick() + offset;
    }
}
