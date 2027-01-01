package com.killclaude.world.hub.people.client;

import com.killclaude.client.SpeechBubble;
import com.killclaude.world.hub.client.HubClient;
import com.killclaude.world.hub.people.People;
import com.killclaude.world.hub.people.ResidentEntity;
import com.killclaude.world.hub.people.Quiet;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/** Draws the hub's people like its other Claudes, with a bubble while they talk. Skins: art/scripts/hub_people_art.py. */
public final class PeopleClient {
    private PeopleClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(People.RESIDENT.get(), Renderer::new));
        Letters.init();
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tellScreen());
    }

    private static boolean reading;

    /** The people keep quiet for somebody who has a screen open ({@link Quiet}), so the server hears when one opens and shuts. */
    private static void tellScreen() {
        Minecraft mc = Minecraft.getInstance();
        boolean now = mc.screen != null && mc.player != null;
        if (mc.player == null || mc.getConnection() == null) {
            reading = false;
            return;
        }
        if (now == reading) return;
        reading = now;
        PacketDistributor.sendToServer(new Quiet.Reading(now));
    }

    /** Names show to whoever stands with them or looks at them, not across a square. */
    private static final double NAMED = 6;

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
        protected SpeechBubble.Look look(ResidentEntity entity) {
            return entity.isInvisible() ? SpeechBubble.Look.UNSEEN : super.look(entity);
        }

        @Override
        protected double hat(ResidentEntity entity) {
            return Hats.height(entity);
        }

        @Override
        protected boolean shouldShowName(ResidentEntity entity) {
            return super.shouldShowName(entity) && (entityRenderDispatcher.distanceToSqr(entity) < NAMED * NAMED || entity == entityRenderDispatcher.crosshairPickEntity);
        }

        @Override
        protected boolean alwaysNamed(ResidentEntity entity) {
            return entity.isInvisible();
        }
    }
}
