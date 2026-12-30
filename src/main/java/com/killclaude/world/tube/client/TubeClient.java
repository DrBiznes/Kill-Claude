package com.killclaude.world.tube.client;

import com.killclaude.world.hub.people.client.PeopleClient;
import com.killclaude.world.tube.TubeModule;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client side of the mail tubes. */
public final class TubeClient {
    private TubeClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            // Carriers are drawn with the pipes: an entity is hidden while the bit of air it stands in was never looked at.
            event.registerEntityRenderer(TubeModule.RIDE.get(), NoopRenderer::new);
            event.registerEntityRenderer(TubeModule.MAILMAN.get(), MailmanRenderer::new);
        });
        NeoForge.EVENT_BUS.addListener(TubeRenderer::render);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, TubeBoard::onClick);
        com.killclaude.camera.client.CameraClient.pull(TubeBoard::lookFor);
        NeoForge.EVENT_BUS.addListener(TubeBoard::onOutline);
    }

    private static final class MailmanRenderer extends PeopleClient.Renderer {
        MailmanRenderer(EntityRendererProvider.Context ctx) {
            super(ctx);
            addLayer(new Mailbag(this));
        }
    }
}
