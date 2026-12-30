package com.killclaude.setup;

import com.killclaude.net.KcNetwork;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/** The server's part of the first-time setup: none, but for showing it from the playground. */
public final class FirstSetup {
    private FirstSetup() {}

    /** Wired by {@code client/SetupClient}. */
    public static volatile Consumer<SetupPayload> onShow = payload -> {};

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").playToClient(SetupPayload.TYPE, SetupPayload.CODEC, (payload, ctx) -> onShow.accept(payload)));
    }

    static void show(ServerPlayer player, int page) {
        KcNetwork.sendToPlayer(player, new SetupPayload(page));
    }
}
