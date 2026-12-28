package com.killclaude.world.hub.people.client;

import com.killclaude.world.hub.client.HubClient;
import com.killclaude.world.hub.people.People;
import com.killclaude.world.hub.people.ResidentEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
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

    /** For all of them, also for whoever isn't put in their place by {@link People}. */
    public static class Renderer extends HubClient.Talker<ResidentEntity> {
        public Renderer(EntityRendererProvider.Context ctx) {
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
        protected double hat(ResidentEntity entity) {
            return Hats.height(entity);
        }

        @Override
        protected boolean alwaysNamed(ResidentEntity entity) {
            return entity.isInvisible();
        }
    }
}
