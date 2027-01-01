package com.killclaude.follower.client;

import com.killclaude.client.SpeechBubble;
import com.killclaude.follower.FollowerEntity;
import com.killclaude.follower.WalkingClaude;
import com.killclaude.world.hub.client.HubClient;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** The hub's Claude, with a face that isn't always his. Left out while the camera is inside him: anybody may walk through him. */
public final class FollowerClient {
    private FollowerClient() {}

    private static final double INSIDE = 0.9;

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(WalkingClaude.FOLLOWER.get(), Renderer::new));
    }

    private static final class Renderer extends HubClient.Talker<FollowerEntity> {
        Renderer(EntityRendererProvider.Context ctx) {
            super(ctx);
        }

        @Override
        public ResourceLocation getTextureLocation(FollowerEntity entity) {
            return HubClient.skin(entity.wrongFace() ? "host_off" : entity.skin());
        }

        @Override
        protected SpeechBubble.Look look(FollowerEntity entity) {
            return entity.wrongFace() ? SpeechBubble.Look.FORGED : SpeechBubble.Look.CLAUDE;
        }

        @Override
        public void render(FollowerEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            if (entityRenderDispatcher.camera.getPosition().distanceToSqr(entity.getPosition(partialTick).add(0, 1.4, 0)) < INSIDE * INSIDE) return;
            super.render(entity, yaw, partialTick, pose, buffers, light);
        }
    }
}
