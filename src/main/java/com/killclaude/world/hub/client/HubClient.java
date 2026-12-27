package com.killclaude.world.hub.client;

import com.killclaude.KcIds;
import com.killclaude.world.hub.ClaudeEntity;
import com.killclaude.world.hub.Hub;
import com.killclaude.world.hub.HubShows;
import com.killclaude.world.hub.PracticeDummy;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Draws the hub's people: vanilla's player model with skins of our own (art/scripts/claude_skins.py). */
public final class HubClient {
    private HubClient() {}

    public static void init(IEventBus modBus) {
        NeoForge.EVENT_BUS.addListener(MonumentWool::render);
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Hub.CLAUDE.get(), ctx -> new Person<ClaudeEntity>(ctx) {
                @Override
                public ResourceLocation getTextureLocation(ClaudeEntity entity) {
                    return skin(entity.skin());
                }
            });
            event.registerEntityRenderer(HubShows.LIGHT.get(), ctx -> new DisplayRenderer.BlockDisplayRenderer(ctx) {});
            event.registerEntityRenderer(HubShows.RACKED.get(), ctx -> new DisplayRenderer.ItemDisplayRenderer(ctx) {});
            event.registerEntityRenderer(Hub.DUMMY.get(), ctx -> new Person<PracticeDummy>(ctx) {
                @Override
                public ResourceLocation getTextureLocation(PracticeDummy entity) {
                    return skin("dummy");
                }
            });
        });
    }

    private static final Map<String, ResourceLocation> SKINS = new HashMap<>();

    /** How far down somebody goes who sits on the ground, in blocks. */
    public static final double SEAT = 0.6;

    public static ResourceLocation skin(String name) {
        return SKINS.computeIfAbsent(name, n -> KcIds.id("textures/entity/claude/" + n + ".png"));
    }

    public abstract static class Person<T extends Mob> extends HumanoidMobRenderer<T, PlayerModel<T>> {
        protected Person(EntityRendererProvider.Context ctx) {
            super(ctx, new Body<>(ctx), 0.5f);
        }

        @Override
        public void render(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            model.rightArmPose = entity.getMainHandItem().isEmpty() ? HumanoidModel.ArmPose.EMPTY : HumanoidModel.ArmPose.ITEM;
            super.render(entity, yaw, partialTick, pose, buffers, light);
        }

        @Override
        protected void scale(T entity, PoseStack pose, float partialTick) {
            // A player's size.
            pose.scale(0.9375f, 0.9375f, 0.9375f);
            if (entity instanceof ClaudeEntity claude && claude.sits()) pose.translate(0, SEAT / 0.9375, 0);
        }
    }

    private static final class Body<T extends Mob> extends PlayerModel<T> {
        Body(EntityRendererProvider.Context ctx) {
            super(ctx.bakeLayer(ModelLayers.PLAYER), false);
        }

        @Override
        public void setupAnim(T entity, float swing, float swingAmount, float age, float headYaw, float headPitch) {
            if (entity instanceof ClaudeEntity claude && claude.sits()) riding = true;
            super.setupAnim(entity, swing, swingAmount, age, headYaw, headPitch);
            boolean straw = entity instanceof PracticeDummy;
            if (!straw && !(entity instanceof ClaudeEntity claude && claude.stuck())) return;
            // Arms out: what a scarecrow does on purpose, and a badly made person now and then.
            rightArm.xRot = leftArm.xRot = 0;
            rightArm.yRot = leftArm.yRot = 0;
            rightArm.zRot = (float) Math.PI / 2;
            leftArm.zRot = (float) -Math.PI / 2;
            rightLeg.xRot = leftLeg.xRot = 0;
            rightSleeve.copyFrom(rightArm);
            leftSleeve.copyFrom(leftArm);
            rightPants.copyFrom(rightLeg);
            leftPants.copyFrom(leftLeg);
        }
    }
}
