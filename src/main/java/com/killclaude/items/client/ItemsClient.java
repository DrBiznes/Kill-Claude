package com.killclaude.items.client;

import com.killclaude.KcIds;
import com.killclaude.items.ItemModule;
import com.killclaude.items.TokensPayload;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/** Client side of the items module: the Hookshot's reel and rope, its aim mark, and the Token count. */
public final class ItemsClient {
    private ItemsClient() {}

    public static void init(IEventBus modBus) {
        TokensPayload.onReceive = amount -> ItemHud.tokens = amount;
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(ItemModule.HOOK_ENTITY.get(), HookRenderer::new));
        modBus.addListener((RegisterGuiLayersEvent event) -> {
            event.registerAbove(VanillaGuiLayers.CROSSHAIR, KcIds.id("hook_aim"), ItemHud::renderAim);
            event.registerAbove(VanillaGuiLayers.HOTBAR, KcIds.id("tokens"), ItemHud::renderTokens);
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> HookClient.preTick());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> HookClient.updateAim());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            HookClient.reset();
            ItemHud.tokens = 0;
        });
    }
}
