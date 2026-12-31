package com.killclaude.subagent.client;

import com.killclaude.meta.client.MyProfile;
import com.killclaude.net.ClickPayload;
import com.killclaude.net.RanchPayload;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Lost;
import com.killclaude.subagent.LostEntity;
import com.killclaude.KcIds;
import com.killclaude.subagent.Ranch;
import com.killclaude.subagent.RanchBook;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import com.killclaude.subagent.SubagentEntity;
import com.killclaude.subagent.SubagentModule;
import com.killclaude.world.hub.people.ResidentEntity;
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
        PropClient.init(modBus);
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(SubagentModule.FORK.get(), SubagentRenderer::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(SubagentModule.CLOUD.get(), StormCloudRenderer::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> event.registerEntityRenderer(SubagentModule.SAW.get(), SawbladeRenderer::new));
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerBelow(VanillaGuiLayers.HOTBAR, KcIds.id("subagent_storm_dim"),
                (g, delta) -> StormCloudRenderer.dim(g, delta.getGameTimeDeltaPartialTick(false))));
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, SubagentClient::onClick);
        RanchLife.init(NeoForge.EVENT_BUS);
        RanchBook.onOpen = tailor -> Minecraft.getInstance().setScreen(new RanchBookScreen(tailor));
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.OVERLAY_MESSAGE, KcIds.id("ranch_lesson"), (g, delta) -> RanchLessonHud.render(g)));
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAbove(VanillaGuiLayers.HOTBAR, KcIds.id("subagent_ability"), (g, delta) -> AbilityHud.render(g)));
    }

    /** Our weapons take the right click for themselves, and one of them in the hand is just when a Carry is of use. */
    private static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft game = Minecraft.getInstance();
        if (!event.isUseItem() || event.isCanceled() || game.player == null) return;
        SubagentEntity pet = game.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof SubagentEntity aimed && (aimed instanceof RanchPet || aimed instanceof LostEntity || aimed.owner() == game.player) ? aimed : null;
        BlockHitResult pot = game.hitResult instanceof BlockHitResult hit && Ranch.potAt(game.level, hit.getBlockPos()) >= 0 ? hit : null;
        BlockPos thing = game.hitResult instanceof BlockHitResult hit && Lost.isThing(game.level, hit.getBlockPos()) ? hit.getBlockPos() : null;
        BlockHitResult rack = game.hitResult instanceof BlockHitResult hit && (Ranch.clothesAt(game.level, hit.getBlockPos()) != null || Ranch.tagAt(game.level, hit.getBlockPos()) || Ranch.bookAt(game.level, hit.getBlockPos()) || Ranch.benchAt(game.level, hit.getBlockPos()) || Ranch.errandAt(game.level, hit.getBlockPos()) != null) ? hit : null;
        // The rancher too: whoever holds a weapon would otherwise never get his book.
        ResidentEntity rancher = game.hitResult instanceof EntityHitResult hit && hit.getEntity() instanceof ResidentEntity one && one.skin().startsWith(RanchBook.RANCHER) ? one : null;
        if (pet == null && pot == null && thing == null && rack == null && rancher == null) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        // The weapons read the button itself, so for them this press is over.
        event.getKeyMapping().setDown(false);
        game.player.swing(InteractionHand.MAIN_HAND);
        if (thing != null) PacketDistributor.sendToServer(new ClickPayload(thing));
        else if (pot != null) game.gameMode.useItemOn(game.player, InteractionHand.MAIN_HAND, pot);
        else if (rack != null) rack(game, rack);
        else if (rancher != null) game.gameMode.interact(game.player, rancher, InteractionHand.MAIN_HAND);
        // Sneaking, a click is a pat on the head and nothing else.
        else if (pet instanceof RanchPet home && game.player.isShiftKeyDown()) home.petted(game.player);
        else if (pet != null && !(pet instanceof LostEntity) && Ranch.at(pet) && game.player.isShiftKeyDown()) PacketDistributor.sendToServer(new RanchBook.Do(RanchBook.Action.PET, MyProfile.get(Herd.PART).with(), ""));
        else if (pet instanceof RanchPet home) PacketDistributor.sendToServer(new RanchPayload(home.key(), home.position()));
        else if (Ranch.at(pet)) PacketDistributor.sendToServer(new RanchPayload("", pet.position()));
        else game.gameMode.interact(game.player, pet, InteractionHand.MAIN_HAND);
    }

    /** A piece of the wardrobe, or its desk, where one can write if there is somebody to write for. */
    private static void rack(Minecraft game, BlockHitResult hit) {
        Herd herd = MyProfile.get(Herd.PART);
        Herd.One one = herd.get(herd.with());
        if (one != null && one.isA() != null && Ranch.tagAt(game.level, hit.getBlockPos())) game.setScreen(new NameScreen(one, null));
        else game.gameMode.useItemOn(game.player, InteractionHand.MAIN_HAND, hit);
    }
}
