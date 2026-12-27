package com.killclaude.meta;

import java.util.function.Consumer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** Wires what players keep between runs. */
public final class MetaModule {
    private MetaModule() {}

    /** Wired by meta.client.MyProfile. */
    public static volatile Consumer<ProfilePartPayload> onPart = payload -> {};

    public static void init(IEventBus modBus) {
        modBus.addListener(MetaModule::registerPayloads);
        IEventBus bus = NeoForge.EVENT_BUS;
        // First and last, so that whatever else happens on the way in and out can already, or still, change something.
        bus.addListener(EventPriority.HIGHEST, (PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) Profiles.joined(player);
        });
        bus.addListener(EventPriority.LOWEST, (PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) Profiles.left(player);
        });
        bus.addListener((ServerTickEvent.Post event) -> RunWatch.tick());
        bus.addListener((ServerStoppedEvent event) -> {
            RunWatch.stopped();
            Profiles.stopped();
        });
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(ProfileOfferPayload.TYPE, ProfileOfferPayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) Profiles.offered(player, payload);
        });
        registrar.playToServer(ProfileSeenPayload.TYPE, ProfileSeenPayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) Profiles.seen(player, payload);
        });
        registrar.playToClient(ProfilePartPayload.TYPE, ProfilePartPayload.CODEC, (payload, ctx) -> onPart.accept(payload));
    }
}
