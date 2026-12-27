package com.killclaude.subagent.client;

import com.killclaude.net.ClickPayload;
import com.killclaude.net.RanchPayload;
import com.killclaude.subagent.Lost;
import com.killclaude.subagent.LostEntity;
import com.killclaude.subagent.Ranch;
import com.killclaude.subagent.SubagentEntity;
import com.killclaude.subagent.SubagentModule;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/** Client side of the Subagents. */
public final class SubagentClient {
    private SubagentClient() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(SubagentModule.SUBAGENT.get(), SubagentRenderer::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(SubagentModule.LOST.get(), SubagentRenderer::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(SubagentModule.ROCKET.get(), RocketRenderer::new));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, SubagentClient::onClick);
        RanchLife.init(NeoForge.EVENT_BUS);
    }

    /** Our weapons take the right click for themselves, and one of them in the hand is just when a Carry is of use. */
    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft game = Minecraft.getInstance();
        if (!event.isUseItem() || event.isCanceled() || game.player == null) return;
        SubagentEntity pet = game.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof SubagentEntity aimed && (aimed instanceof RanchPet || aimed instanceof LostEntity || aimed.owner() == game.player) ? aimed : null;
        BlockHitResult pot = game.hitResult instanceof BlockHitResult hit && Ranch.potAt(game.level, hit.getBlockPos()) >= 0 ? hit : null;
        BlockPos thing = game.hitResult instanceof BlockHitResult hit && Lost.isThing(game.level, hit.getBlockPos()) ? hit.getBlockPos() : null;
        if (pet == null && pot == null && thing == null) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        // The weapons read the button itself, so for them this press is over.
        event.getKeyMapping().setDown(false);
        game.player.swing(InteractionHand.MAIN_HAND);
        if (thing != null) PacketDistributor.sendToServer(new ClickPayload(thing));
        else if (pot != null) game.gameMode.useItemOn(game.player, InteractionHand.MAIN_HAND, pot);
        else if (pet instanceof RanchPet home) PacketDistributor.sendToServer(new RanchPayload(home.key(), home.position()));
        else if (Ranch.at(pet)) PacketDistributor.sendToServer(new RanchPayload("", pet.position()));
        else game.gameMode.interact(game.player, pet, InteractionHand.MAIN_HAND);
    }
}
