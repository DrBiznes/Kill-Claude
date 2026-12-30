package com.killclaude.rooms.chest.client;

import com.killclaude.KcIds;
import com.killclaude.rooms.chest.ChestBlockEntity;
import com.killclaude.rooms.chest.ChestModule;
import com.killclaude.rooms.chest.ChestPayload;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/** Chests, client side: wiring only. */
public final class ChestClient {
    private ChestClient() {}

    public static void init(IEventBus modBus) {
        ChestBlockEntity.pose = ChestViews::pose;
        ChestPayload.onReceive = ChestViews::hear;
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerBlockEntityRenderer(ChestModule.ENTITY.get(), ChestRenderer::new));
        modBus.addListener((RegisterGuiLayersEvent event) -> {
            // After the hearts and the short messages: the line stands above both, and a long card covers them.
            event.registerAbove(VanillaGuiLayers.OVERLAY_MESSAGE, KcIds.id("chest_line"), ChestHand::line);
            event.registerAbove(VanillaGuiLayers.OVERLAY_MESSAGE, KcIds.id("chest_card"), ChestHand::card);
        });
        NeoForge.EVENT_BUS.addListener(ChestLight::shafts);
        com.killclaude.camera.client.CameraClient.pull(ChestHand::lookFor);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (InputEvent.InteractionKeyMappingTriggered event) -> ChestHand.onClick(event));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            ChestViews.tick();
            ChestHand.tick();
        });
    }
}
