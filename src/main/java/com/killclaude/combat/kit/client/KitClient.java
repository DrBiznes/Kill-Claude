package com.killclaude.combat.kit.client;

import com.killclaude.combat.kit.KitRegistry;
import com.killclaude.net.CooldownPayload;
import com.killclaude.net.KcNetwork;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.glfw.GLFW;

/** Client side of the player kit: keybinds, input capture, double-jump prediction, bolt renderer. OWNER: player-kit agent. */
public final class KitClient {
    private KitClient() {}

    private static final String CATEGORY = "key.categories.killclaude";

    // IN_GAME: only down while no screen is open. F and Left Ctrl are shared with vanilla swap-offhand
    // and sprint by default; NeoForge delivers a key to every mapping bound to it, so sprint still works.
    static final KeyMapping ABILITY = new KeyMapping("key.killclaude.ability", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
    static final KeyMapping TOOL = new KeyMapping("key.killclaude.tool", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_F, CATEGORY);
    static final KeyMapping MOVEMENT = new KeyMapping("key.killclaude.movement", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_LEFT_CONTROL, CATEGORY);

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent event) -> {
            event.register(ABILITY);
            event.register(TOOL);
            event.register(MOVEMENT);
        });
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(KitRegistry.BOLT.get(), BoltRenderer::new));

        // Chain onto the contract's cooldown hook (it feeds ClientCombatState) rather than replace it.
        Consumer<CooldownPayload> previous = KcNetwork.onCooldown;
        KcNetwork.onCooldown = payload -> {
            previous.accept(payload);
            KitInputClient.onCooldown(payload);
        };

        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> {
            KitInputClient.preTick();
            AirJumpClient.preTick();
        });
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
