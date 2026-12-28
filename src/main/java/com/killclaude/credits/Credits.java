package com.killclaude.credits;

import com.killclaude.net.KcNetwork;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.killclaude.world.hub.Hub;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Rolls the credits for everybody who won a run, once they are home in the hub and have had a moment to look at it. Each player
 * has their own and can skip them. Practice has none.
 */
public final class Credits {
    private Credits() {}

    /** Ticks in the hub before they begin. The hub's own title takes the first six seconds. */
    private static final int LOOK_AROUND = 160;

    /** Wired by {@code client/CreditsClient}. */
    public static volatile Consumer<CreditsPayload> onCredits = payload -> {};

    /** Who is still owed them, and for how long they have been in the hub. Server thread only. */
    private static final Map<UUID, Integer> OWED = new HashMap<>();

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").playToClient(CreditsPayload.TYPE, CreditsPayload.CODEC,
                (payload, ctx) -> onCredits.accept(payload)));
        RunEvents.listen((run, event) -> {
            if (event instanceof RunEvent.Over over && over.outcome() == Run.Outcome.WON && run.counts()) run.party().forEach(p -> OWED.put(p.getUUID(), 0));
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> OWED.clear());
    }

    private static void tick(MinecraftServer server) {
        if (OWED.isEmpty()) return;
        OWED.entrySet().removeIf(owed -> {
            ServerPlayer player = server.getPlayerList().getPlayer(owed.getKey());
            if (player == null || !Hub.isHub(player.level())) return false;
            owed.setValue(owed.getValue() + 1);
            if (owed.getValue() < LOOK_AROUND) return false;
            roll(player, true);
            return true;
        });
    }

    static void roll(ServerPlayer player, boolean saved) {
        KcNetwork.sendToPlayer(player, new CreditsPayload(saved));
    }
}
