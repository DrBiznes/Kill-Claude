package com.killclaude.subagent.client;

import com.killclaude.subagent.SubagentEntity;
import com.killclaude.subagent.SubagentModule;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client side of the Subagents. */
public final class SubagentClient {
    private SubagentClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(SubagentModule.SUBAGENT.get(), SubagentRenderer::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(SubagentModule.ROCKET.get(), RocketRenderer::new));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, SubagentClient::onClick);
    }

    /** Our weapons take the right click for themselves, and one of them in the hand is just when a Carry is of use. */
    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft game = Minecraft.getInstance();
        if (!event.isUseItem() || event.isCanceled() || game.player == null || !(game.hitResult instanceof EntityHitResult hit)
                || !(hit.getEntity() instanceof SubagentEntity pet) || pet.owner() != game.player) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        // The weapons read the button itself, so for them this press is over.
        event.getKeyMapping().setDown(false);
        game.player.swing(InteractionHand.MAIN_HAND);
        game.gameMode.interact(game.player, pet, InteractionHand.MAIN_HAND);
    }
}
