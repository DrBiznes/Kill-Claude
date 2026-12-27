package com.killclaude.items.client;

import com.killclaude.KcIds;
import com.killclaude.items.ItemModule;
import com.killclaude.items.tool.HookLoose;
import com.killclaude.net.KcNetwork;
import java.util.Set;
import com.killclaude.items.TokensPayload;
import com.killclaude.items.worn.client.WornClient;
import net.minecraft.client.renderer.item.ItemProperties;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/** Client side of the items module: the Hookshot's reel and rope, its aim mark, and the Token count. */
public final class ItemsClient {
    private ItemsClient() {}

    /** As many as art/gui/ui_sprites.py draws. */
    private static final int TOKEN_LETTERS = 5;

    public static void init(IEventBus modBus) {
        WornClient.init(modBus);
        PackSlots.init();
        TokensPayload.onReceive = ItemHud::set;
        KcNetwork.onHookLoose = payload -> HookLoose.told(payload.bodies());
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(ItemModule.HOOK_ENTITY.get(), HookRenderer::new));
        modBus.addListener(EnsembleLayer::add);
        modBus.addListener((RegisterGuiLayersEvent event) -> {
            event.registerAbove(VanillaGuiLayers.CROSSHAIR, KcIds.id("hook_aim"), HookReticle::render);
            event.registerAbove(VanillaGuiLayers.HOTBAR, KcIds.id("tokens"), ItemHud::renderTokens);
        });
        modBus.addListener((ModelEvent.RegisterAdditional event) -> event.register(HookRenderer.HOOK));
        modBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> {
            ItemProperties.register(ItemModule.HOOKSHOT.get(), KcIds.id("fired"), (stack, level, holder, seed) -> HookClient.fired(stack, holder));
            // Which letter a Token is. On the ground the seed is the entity's id, so each drop spells something else.
            ItemProperties.register(ItemModule.TOKEN_COIN.get(), KcIds.id("letter"),
                    (stack, level, holder, seed) -> Math.floorMod(seed, TOKEN_LETTERS) / (float) TOKEN_LETTERS);
        }));
        NeoForge.EVENT_BUS.addListener(HookClient::fov);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> HookClient.preTick());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> HookClient.updateAim());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            HookClient.reset();
            HookLoose.told(Set.of());
            ItemHud.set(0);
        });
    }
}
