package com.killclaude.rooms;

import com.killclaude.rooms.bake.RoomBake;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Rooms wiring: the bake as a datagen provider, {@code /killclaude room}, and the review pad's reset button. */
public final class RoomsModule {
    private RoomsModule() {}

    /** The reset button of the room on the review pad. Rooms in a run get theirs from their controller (ROOM_KIT §4d). */
    private static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel() instanceof ServerLevel level) || event.getHand() != InteractionHand.MAIN_HAND) return;
        RoomReview.Loaded loaded = RoomReview.current();
        if (loaded == null || !RoomReview.isResetButton(level, event.getPos())) return;
        int bodies = RoomReview.reset(level, loaded);
        event.getEntity().displayClientMessage(Component.translatable("killclaude.room.reset", loaded.room().id(), bodies), true);
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(RoomBake::gather);
        NeoForge.EVENT_BUS.addListener(RoomCommands::register);
        NeoForge.EVENT_BUS.addListener(RoomsModule::onUseBlock);
    }
}
