package com.killclaude.combat.weapon.client;

import com.killclaude.net.CooldownPayload;
import com.killclaude.net.KcNetwork;
import java.util.function.Consumer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client side of the player kit: input capture (LMB/RMB of the held weapon), double-jump and movement-upgrade prediction.
 * No keybinds of its own: tools and movement are items or input combos. OWNER: player-kit agent.
 */
public final class KitClient {
    private KitClient() {}

    public static void init(IEventBus modBus) {
        // Chain onto the contract's cooldown hook (it feeds ClientCombatState) rather than replace it.
        Consumer<CooldownPayload> previous = KcNetwork.onCooldown;
        KcNetwork.onCooldown = payload -> {
            previous.accept(payload);
            KitInputClient.onCooldown(payload);
        };

        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> {
            AirJumpClient.preTick();
            MoveClient.preTick();
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            KitInputClient.postTick();
            // Moves first: a Wall Kick takes the jump press, so it doesn't also spend the air jump.
            AirJumpClient.postTick(MoveClient.postTick());
        });
        KcNetwork.onAirJumpRefill = AirJumpClient::refill;
        NeoForge.EVENT_BUS.addListener(AirJumpClient::onInput);
        NeoForge.EVENT_BUS.addListener(AirJumpClient::onGroundJump);
        NeoForge.EVENT_BUS.addListener(AirJumpClient::fov);
        NeoForge.EVENT_BUS.addListener(KitInputClient::onInteractionKey);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            KitInputClient.reset();
            AirJumpClient.reset();
            MoveClient.reset();
        });
    }
}
