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
            // The pane stays bare, and the flower has its pet sitting in it, dressed: clothes on either would only be in the way.
            event.registerEntityRenderer(SubagentProps.SHIELD.get(), context -> new PropRenderer<>(context, "shield", null));
            event.registerEntityRenderer(SubagentProps.FLOWER.get(), context -> new PropRenderer<>(context, "flower", null));
            // No back piece: the disc round the ball would cut through it.
            event.registerEntityRenderer(SubagentProps.BLACK_HOLE.get(), context -> new PropRenderer<>(context, "black_hole",
                    new ClothesLayer.Fit("ball", ClothesLayer.Spot.at(19, 0, 1.5f), ClothesLayer.Spot.collar(3.5, 8, -9, 9, 1.4f), null)));
            event.registerEntityRenderer(SubagentProps.FIREBALL.get(), context -> new PropRenderer<>(context, "fireball",
                    new ClothesLayer.Fit("ball", ClothesLayer.Spot.at(20, 0, 1.3f), ClothesLayer.Spot.collar(2.5, 10, -10, 10, 1f), ClothesLayer.Spot.at(3, 10, 0.9f))));
            event.registerEntityRenderer(SubagentProps.VENDING.get(), context -> new PropRenderer<>(context, "vending",
                    new ClothesLayer.Fit("machine", ClothesLayer.Spot.at(33, 0, 1.6f), ClothesLayer.Spot.collar(21, 8, -7, 7, 1.5f), ClothesLayer.Spot.at(10, 7, 1.6f))));
            event.registerEntityRenderer(SubagentProps.CAN.get(), context -> new PropRenderer<>(context, "can",
                    new ClothesLayer.Fit("can", ClothesLayer.Spot.at(8, 0, 0.55f), null, null)));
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
