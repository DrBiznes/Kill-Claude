package com.killclaude.combat.arsenal.client;

import com.killclaude.combat.spell.SpellModule;
import com.killclaude.combat.thrown.ThrownModule;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client side of the arsenal: action-item input and the renderers for chakrams, grenades and spell bolts. */
public final class ArsenalClient {
    private ArsenalClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(ArsenalClient::registerRenderers);
        modBus.addListener(BladeHandClient::register);
        NeoForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered e) -> ActionInputClient.onInteractionKey(e));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> ActionInputClient.postTick());
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> ActionInputClient.reset());
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ThrownModule.CHAKRAM_ENTITY.get(), ChakramRenderer::new);
        event.registerEntityRenderer(ThrownModule.GRENADE_ENTITY.get(), ThrownItemRenderer::new);
        // Spell bolts are particle trails only.
        event.registerEntityRenderer(SpellModule.BOLT_ENTITY.get(), NoopRenderer::new);
    }
}
