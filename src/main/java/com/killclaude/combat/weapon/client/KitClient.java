package com.killclaude.combat.weapon.client;

import com.killclaude.combat.weapon.KitRegistry;
import com.killclaude.net.CooldownPayload;
import com.killclaude.net.KcNetwork;
import java.util.function.Consumer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client side of the player kit: input capture (LMB/RMB of the held weapon), double-jump prediction,
 * bolt renderer. No keybinds of its own: tools and movement are items or input combos. OWNER: player-kit agent.
 */
public final class KitClient {
    private KitClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(KitRegistry.BOLT.get(), BoltRenderer::new));

        // Chain onto the contract's cooldown hook (it feeds ClientCombatState) rather than replace it.
        Consumer<CooldownPayload> previous = KcNetwork.onCooldown;
        KcNetwork.onCooldown = payload -> {
            previous.accept(payload);
            KitInputClient.onCooldown(payload);
        };

        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> AirJumpClient.preTick());
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            KitInputClient.postTick();
            AirJumpClient.postTick();
        });
        NeoForge.EVENT_BUS.addListener(KitInputClient::onInteractionKey);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            KitInputClient.reset();
            AirJumpClient.reset();
        });
    }
}
