package com.killclaude.ranch.client;

import com.killclaude.KcIds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animatable.instance.InstancedAnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.Animation;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.util.RenderUtil;

/**
 * One thing on the ranch, or on a pet, drawn with a model of our own and no entity behind it (docs/ENEMIES.md §8, "The ranch's models"). Make one object
 * for each thing that moves by itself and keep it: the object is its place in its animations. Client thread only.
 */
public final class RanchModel implements GeoAnimatable {
    private static final Map<String, Renderer> RENDERERS = new HashMap<>();
    private static int made;

    /** What code does to the bones, each time it is drawn and after its animation. All that share a model share its bones: set what you change every time. */
    public interface Bones {
        /** Null if the model has none of that name. */
        @Nullable GeoBone get(String name);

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

    private final int id = made++;
    private final AnimatableInstanceCache cache = new InstancedAnimatableInstanceCache(this);
    private final String model;
    private final ResourceLocation texture;
    private final double offset;
    private RawAnimation plays = RawAnimation.begin().thenLoop("idle");
    private String loop = "idle";
    private boolean again;
    private int blend;
    private Consumer<Bones> hook = bones -> {};
    private Predicate<String> hidden = bone -> false;
    private ToIntFunction<String> tint = bone -> 0;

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

    /** How many ticks it takes from one animation into the next. Set it before it is drawn. */
    public RanchModel blend(int ticks) {
        blend = ticks;
        return this;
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
        play(animation, 1);
    }

    public void play(String animation, int times) {
        plays = RawAnimation.begin().thenPlayXTimes(animation, times).thenLoop(loop);
        again = true;
    }

    /** Does this once, also if the animation by itself would hold its last frame, and then goes on with its loop. */
    public void once(String animation) {
        plays = RawAnimation.begin().then(animation, Animation.LoopType.PLAY_ONCE).thenLoop(loop);
        again = true;
    }

    /** Its loop from the start again, also in the middle of it. */
    public void restart() {
        plays = RawAnimation.begin().thenLoop(loop);
        again = true;
    }

    /** Instead of the last one. */
    public RanchModel bones(Consumer<Bones> hook) {
        this.hook = hook;
        return this;
    }

    /** The bones that don't show, with all that hangs on them. Instead of the last ones. */
    public RanchModel hide(Predicate<String> bones) {
        hidden = bones;
        return this;
    }

    /** The colour for a bone, or 0 for its own. Instead of the last ones. */
    public RanchModel tint(ToIntFunction<String> colour) {
        tint = colour;
        return this;
    }

    /**
     * In the world, for one that is no block and no entity.
     *
     * @param at   the floor under its middle
     * @param yaw  0 for its front to the north, 90 for the west
     * @param from the place whose light it has
     */
    public void draw(RenderLevelStageEvent event, Vec3 at, float yaw, Vec3 from) {
        Minecraft game = Minecraft.getInstance();
        Vec3 to = at.subtract(event.getCamera().getPosition());
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = game.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(to.x, to.y, to.z);
        pose.mulPose(Axis.YP.rotationDegrees(yaw));
        draw(pose, buffers, LevelRenderer.getLightColor(game.level, BlockPos.containing(from)), event.getPartialTick().getGameTimeDeltaPartialTick(false));
        pose.popPose();
        buffers.endBatch();
    }

    /** Where the pose is, one is a block: standing on the origin, front to -Z. */
    public void draw(PoseStack pose, MultiBufferSource buffers, int light, float partialTick) {
        pose.pushPose();
        // The renderer is made for blocks and starts in the middle of one.
        pose.translate(-0.5, -0.51, -0.5);
        RENDERERS.computeIfAbsent(model, Renderer::new).render(pose, this, buffers, RenderType.entityCutoutNoCull(texture), null, light, partialTick);
        pose.popPose();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, blend, state -> {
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

    private static final class Model extends DefaultedEntityGeoModel<RanchModel> {
        Model(String name) {
            super(KcIds.id(name));
        }

        @Override
        public ResourceLocation getTextureResource(RanchModel one) {
            return one.texture;
        }

        @Override
        public void setCustomAnimations(RanchModel one, long id, AnimationState<RanchModel> state) {
            one.hook.accept(name -> getBone(name).orElse(null));
        }
    }

    private static final class Renderer extends GeoObjectRenderer<RanchModel> {
        Renderer(String name) {
            super(new Model(name));
            if (Minecraft.getInstance().getResourceManager().getResource(KcIds.id("textures/entity/" + name + "_glowmask.png")).isPresent()) addRenderLayer(new AutoGlowingGeoLayer<>(this));
        }

        /** Two of one model share its bones, so each has to be posed again for its own turn. */
        @Override
        public long getInstanceId(RanchModel one) {
            return one.id;
        }

        /** The library moves an object to the middle of its block again for the glow, which would then hang beside what glows. */
        @Override
        public void preRender(PoseStack pose, RanchModel one, BakedGeoModel model, @Nullable MultiBufferSource buffers, @Nullable VertexConsumer buffer, boolean again,
                float partialTick, int light, int overlay, int colour) {
            super.preRender(pose, one, model, buffers, buffer, again, partialTick, light, overlay, colour);
            if (again) pose.translate(-0.5, -0.51, -0.5);
        }

        @Override
        public void renderRecursively(PoseStack pose, RanchModel one, GeoBone bone, RenderType type, MultiBufferSource buffers, @Nullable VertexConsumer buffer, boolean again,
                float partialTick, int light, int overlay, int colour) {
            if (one.hidden.test(bone.getName())) return;
            int own = one.tint.applyAsInt(bone.getName());
            super.renderRecursively(pose, one, bone, type, buffers, buffer, again, partialTick, light, overlay, own == 0 ? colour : own | 0xFF000000);
        }
    }
}
