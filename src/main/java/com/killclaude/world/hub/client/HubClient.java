package com.killclaude.world.hub.client;

import com.killclaude.KcIds;
import com.killclaude.client.SpeechBubble;
import com.killclaude.world.hub.ClaudeEntity;
import com.killclaude.world.hub.Hub;
import com.killclaude.world.hub.HubShows;
import com.killclaude.world.hub.kits.KitStall;
import com.killclaude.world.hub.kits.client.KitScreen;
import com.killclaude.world.hub.PracticeDummy;
import com.killclaude.world.hub.TalkingClaude;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.DisplayRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Draws the hub's people: vanilla's player model with skins of our own (art/scripts/claude_skins.py). */
public final class HubClient {
    private HubClient() {}

    public static void init(IEventBus modBus) {
        RangeScreen.wire();
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, HubClient::onClick);
        KitStall.onOpen = (mine, teacher) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.screen instanceof KitScreen open) open.mine(mine);
            else mc.setScreen(new KitScreen(mine, teacher));
        };
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(Hub.CLAUDE.get(), ctx -> new Person<ClaudeEntity>(ctx) {
                @Override
                public ResourceLocation getTextureLocation(ClaudeEntity entity) {
                    return skin(entity.skin());
                }
            });
            event.registerEntityRenderer(HubShows.RACKED.get(), ctx -> new DisplayRenderer.ItemDisplayRenderer(ctx) {});
            event.registerEntityRenderer(Hub.DUMMY.get(), ctx -> new Person<PracticeDummy>(ctx) {
                @Override
                public ResourceLocation getTextureLocation(PracticeDummy entity) {
                    return skin("dummy");
                }
            });
        });
    }

    /** Our weapons take the right click for themselves, and in the hub one is often in the hand. A Claude is talked to all the same. */
    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft game = Minecraft.getInstance();
        if (!event.isUseItem() || event.isCanceled() || game.player == null || !(game.hitResult instanceof EntityHitResult hit) || !(hit.getEntity() instanceof ClaudeEntity claude)) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        // The weapons read the button itself, so for them this press is over.
        event.getKeyMapping().setDown(false);
        game.player.swing(InteractionHand.MAIN_HAND);
        game.gameMode.interact(game.player, claude, InteractionHand.MAIN_HAND);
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
            // Here and not in scale(): from there whoever sat went down about twice as far, into the ground (james, 2026-12-29). From here a robot's picture shows them on it.
            boolean sits = entity instanceof ClaudeEntity claude && claude.sits();
            pose.pushPose();
            if (sits) pose.translate(0, -SEAT, 0);
            super.render(entity, yaw, partialTick, pose, buffers, light);
            pose.popPose();
        }

        @Override
        protected void scale(T entity, PoseStack pose, float partialTick) {
            // A player's size.
            pose.scale(0.9375f, 0.9375f, 0.9375f);
        }
    }

    /** Whoever talks in a bubble. It takes the name tag's place while they do. */
    public abstract static class Talker<T extends TalkingClaude> extends Person<T> {
        protected Talker(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        /** Whether the name shows without being one that everybody has. */
        protected boolean alwaysNamed(T entity) {
            return false;
        }

        /** How far what they wear reaches over the head, in blocks: name and bubble stay clear of it. */
        protected double hat(T entity) {
            return 0;
        }

        /** Whether this is Claude himself: only what he says is in his own letters. */
        protected boolean himself(T entity) {
            return false;
        }

        @Override
        protected void renderNameTag(T entity, Component name, PoseStack pose, MultiBufferSource buffers, int light, float partialTick) {
            pose.pushPose();
            pose.translate(0, hat(entity), 0);
            super.renderNameTag(entity, name, pose, buffers, light, partialTick);
            pose.popPose();
        }

        @Override
        protected boolean shouldShowName(T entity) {
            return entity.says().getString().isEmpty() && (alwaysNamed(entity) || super.shouldShowName(entity)) && entityRenderDispatcher.distanceToSqr(entity) < 16 * 16;
        }

        @Override
        public void render(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            super.render(entity, yaw, partialTick, pose, buffers, light);
            double top = entity.getBbHeight() + hat(entity) - (entity.sits() ? SEAT : 0);
            // A haiku comes in three rows.
            String line = entity.says().getString().replace(" / ", "\n");
            if (himself(entity)) SpeechBubble.claude(entity, top, line, entity.saysFor() + partialTick, partialTick, pose, buffers, entityRenderDispatcher, getFont());
            else SpeechBubble.draw(entity, top, line, entity.saysFor() + partialTick, partialTick, pose, buffers, entityRenderDispatcher, getFont());
        }
    }

    private static final class Body<T extends Mob> extends PlayerModel<T> {
        Body(EntityRendererProvider.Context ctx) {
            super(ctx.bakeLayer(ModelLayers.PLAYER), false);
        }

        @Override
        public void setupAnim(T entity, float swing, float swingAmount, float age, float headYaw, float headPitch) {
            if (entity instanceof ClaudeEntity claude && claude.sits()) riding = true;
            crouching = entity.isCrouching();
            super.setupAnim(entity, swing, swingAmount, age, headYaw, headPitch);
            if (entity instanceof ClaudeEntity claude && claude.stance() != ClaudeEntity.Stance.NONE) {
                hold(claude.stance());
                return;
            }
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

        private void hold(ClaudeEntity.Stance stance) {
            if (stance == ClaudeEntity.Stance.READ) {
                // A book in front of the chest, and the eyes in it.
                rightArm.xRot = leftArm.xRot = -0.95f;
                rightArm.yRot = -0.45f;
                leftArm.yRot = 0.45f;
                head.xRot = Math.max(head.xRot, 0.45f);
                hat.copyFrom(head);
            } else {
                rightArm.xRot = -0.9f + rightArm.xRot * 0.3f;
                rightArm.yRot = -0.1f;
            }
            rightSleeve.copyFrom(rightArm);
            leftSleeve.copyFrom(leftArm);
        }
    }
}
