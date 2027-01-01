package com.killclaude.ranch.food;

import com.killclaude.net.KcNetwork;
import com.killclaude.ranch.Building;
import com.killclaude.ranch.RanchLook;
import com.killclaude.rooms.content.hub.RanchKitchen;
import com.killclaude.subagent.RanchBook;
import com.killclaude.subagent.RanchStation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** Wires the garden and the kitchen: what grows ({@link Garden}), what is cooked ({@link Kitchen}) and what it does in a run ({@link Meals}). */
public final class FoodModule {
    private FoodModule() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            event.registrar(KcNetwork.VERSION).playToServer(Garden.Pick.TYPE, Garden.Pick.CODEC, (payload, ctx) -> {
                if (ctx.player() instanceof ServerPlayer player) Garden.picked(player, payload.what());
            });
            Kitchen.register(event.registrar(KcNetwork.VERSION));
        });
        Garden.init();
        Kitchen.init(NeoForge.EVENT_BUS);
        Meals.init(NeoForge.EVENT_BUS);
        Building.KITCHEN.openUp();
        RanchLook.paint(Building.KITCHEN, RanchKitchen::paint);
        RanchBook.teach(RanchBook.Step.HARVEST);
        RanchBook.teach(RanchBook.Step.COOK);
        RanchStation.more(FoodStation::buttons);
    }
}
