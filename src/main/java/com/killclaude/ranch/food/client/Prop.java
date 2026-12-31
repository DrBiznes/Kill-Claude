package com.killclaude.ranch.food.client;

import com.killclaude.KcIds;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoObjectRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;
import software.bernie.geckolib.util.GeckoLibUtil;
import software.bernie.geckolib.util.RenderUtil;

/** One of the kitchen's models standing in the world without an entity, facing south, with only the bones it shows. */
final class Prop implements GeoAnimatable {
    static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final GeoObjectRenderer<Prop> renderer;
    private Predicate<String> shows = bone -> true;
    private RawAnimation plays = IDLE;
    private boolean again;

    Prop(String model, boolean glows) {
        renderer = new GeoObjectRenderer<>(new DefaultedEntityGeoModel<Prop>(KcIds.id(model))) {
            @Override
            public void renderRecursively(PoseStack pose, Prop prop, GeoBone bone, RenderType type, MultiBufferSource buffers, @Nullable VertexConsumer buffer, boolean reRender,
                    float partialTick, int light, int overlay, int colour) {
                if (prop.shows.test(bone.getName())) super.renderRecursively(pose, prop, bone, type, buffers, buffer, reRender, partialTick, light, overlay, colour);
            }
        };
        if (glows) renderer.addRenderLayer(new AutoGlowingGeoLayer<>(renderer));
    }

    Prop shows(Predicate<String> bones) {
        shows = bones;
        return this;
    }

    Prop plays(RawAnimation what) {
        plays = what;
        return this;
    }

    /** What it plays next begins at its start, also if it is playing already. */
    void restart() {
        again = true;
    }

    /**
     * @param at   the floor under its middle, in the world
     * @param from the block whose light it has
     */
    void draw(RenderLevelStageEvent event, Vec3 at, Vec3 from) {
        Minecraft game = Minecraft.getInstance();
        Vec3 to = at.subtract(event.getCamera().getPosition());
        PoseStack pose = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = game.renderBuffers().bufferSource();
        pose.pushPose();
        pose.translate(to.x, to.y, to.z);
        // The models look north.
        pose.mulPose(Axis.YP.rotationDegrees(180));
        // The library puts an object in the middle of a block, a little above its floor.
        pose.translate(-0.5, -0.51, -0.5);
        renderer.render(pose, this, buffers, null, null, LevelRenderer.getLightColor(game.level, BlockPos.containing(from)), event.getPartialTick().getGameTimeDeltaPartialTick(false));
        pose.popPose();
        buffers.endBatch();
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, 2, state -> {
            if (again) {
                again = false;
                state.getController().forceAnimationReset();
            }
            return state.setAndContinue(plays);
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }

    @Override
    public double getTick(Object ignored) {
        return RenderUtil.getCurrentTick();
    }
}
