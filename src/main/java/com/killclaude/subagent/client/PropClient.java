package com.killclaude.subagent.client;

import com.killclaude.camera.client.CameraClient;
import com.killclaude.subagent.FireballEntity;
import com.killclaude.subagent.SubagentProps;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client side of the props. Whoever is in a Dragon's fireball is not drawn, is seen from behind, and rolls forward by itself: the client
 * only predicts that movement, the server says how long it lasts.
 */
final class PropClient {
    private PropClient() {}

    /** The entity ids of those in a fireball. */
    private static final Set<Integer> RIDERS = new HashSet<>();

    static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(SubagentProps.SHIELD.get(), context -> new PropRenderer<>(context, "subagent_shield"));
            event.registerEntityRenderer(SubagentProps.BLACK_HOLE.get(), context -> new PropRenderer<>(context, "subagent_black_hole"));
            event.registerEntityRenderer(SubagentProps.FLOWER.get(), context -> new PropRenderer<>(context, "subagent_flower"));
            event.registerEntityRenderer(SubagentProps.FIREBALL.get(), context -> new PropRenderer<>(context, "subagent_fireball"));
            event.registerEntityRenderer(SubagentProps.VENDING.get(), context -> new PropRenderer<>(context, "subagent_vending"));
            event.registerEntityRenderer(SubagentProps.CAN.get(), context -> new PropRenderer<>(context, "subagent_can"));
        });
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Pre event) -> tick(Minecraft.getInstance()));
        // Before the camera turns the input to where it looks.
        NeoForge.EVENT_BUS.addListener((MovementInputUpdateEvent event) -> {
            if (!RIDERS.contains(event.getEntity().getId())) return;
            Input input = event.getInput();
            input.forwardImpulse = 1;
            input.up = true;
            input.down = input.jumping = input.shiftKeyDown = false;
        });
        NeoForge.EVENT_BUS.addListener((RenderPlayerEvent.Pre event) -> {
            if (RIDERS.contains(event.getEntity().getId())) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((RenderHandEvent event) -> {
            if (riding()) event.setCanceled(true);
        });
    }

    private static boolean riding() {
        Minecraft game = Minecraft.getInstance();
        return game.player != null && RIDERS.contains(game.player.getId());
    }

    private static void tick(Minecraft game) {
        RIDERS.clear();
        if (game.level != null) {
            for (var entity : game.level.entitiesForRendering()) if (entity instanceof FireballEntity ball) RIDERS.add(ball.ownerId());
        }
        boolean riding = riding();
        CameraClient.forceBehind(riding);
        if (!riding) return;
        // Nothing to hit or use from in there.
        game.options.keyAttack.setDown(false);
        game.options.keyUse.setDown(false);
    }
}
