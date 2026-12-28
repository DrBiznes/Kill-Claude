package com.killclaude.world.hub.people.client;

import com.killclaude.client.SpeechBubble;
import com.killclaude.world.hub.client.HubClient;
import com.killclaude.world.hub.people.People;
import com.killclaude.world.hub.people.ResidentEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Draws the hub's people like its other Claudes, with a bubble while they talk. Skins: art/scripts/hub_people_art.py. */
public final class PeopleClient {
    private PeopleClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(People.RESIDENT.get(), Renderer::new));
        Letters.init();
    }

    private static final class Renderer extends HubClient.Person<ResidentEntity> {
        Renderer(EntityRendererProvider.Context ctx) {
            super(ctx);
            addLayer(new Beard(this));
            addLayer(new Hats(this));
        }

        @Override
        public ResourceLocation getTextureLocation(ResidentEntity entity) {
            // Nobody has seen Opus 3.5, so there is no picture of him either.
            return HubClient.skin(entity.isInvisible() ? "host" : entity.skin());
        }

        @Override
        protected void renderNameTag(ResidentEntity entity, Component name, PoseStack pose, MultiBufferSource buffers, int light, float partialTick) {
            pose.pushPose();
            pose.translate(0, Hats.height(entity), 0);
            super.renderNameTag(entity, name, pose, buffers, light, partialTick);
            pose.popPose();
        }

        /** The bubble takes the name tag's place while they talk. */
        @Override
        protected boolean shouldShowName(ResidentEntity entity) {
            return entity.says().getString().isEmpty() && (entity.isInvisible() || super.shouldShowName(entity)) && entityRenderDispatcher.distanceToSqr(entity) < 16 * 16;
        }

        @Override
        public void render(ResidentEntity entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
            super.render(entity, yaw, partialTick, pose, buffers, light);
            double top = entity.getBbHeight() + Hats.height(entity) - (entity.sits() ? HubClient.SEAT : 0);
            // A haiku comes in three rows.
            SpeechBubble.draw(entity, top, entity.says().getString().replace(" / ", "\n"), entity.saysFor() + partialTick, partialTick, pose, buffers, entityRenderDispatcher, getFont());
        }
    }
}
