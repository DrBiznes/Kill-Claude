package com.killclaude.physics.page;

import com.killclaude.KcIds;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Whoever a page has thrown touches no loose thing until they are down, only the page. Somebody who stood against a beam
 * would otherwise be batted away by it as both leave. A player's own game decides what they bump into, so it is told.
 */
public final class Passing {
    private Passing() {}

    private record Flight(UUID page, long until) {}

    private static final Map<UUID, Flight> SERVER = new ConcurrentHashMap<>(), CLIENT = new ConcurrentHashMap<>();

    /** S2C: you are in the air for that many ticks, and this is the page. */
    public record Payload(UUID page, int ticks) implements CustomPacketPayload {
        public static final Type<Payload> TYPE = new Type<>(KcIds.id("page_passing"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Payload> CODEC = StreamCodec.composite(UUIDUtil.STREAM_CODEC, Payload::page, ByteBufCodecs.VAR_INT, Payload::ticks, Payload::new);

        @Override
        public Type<Payload> type() {
            return TYPE;
        }
    }

    static void start(LivingEntity one, UUID page, int ticks) {
        put(one, page, ticks);
        if (one instanceof ServerPlayer player) PacketDistributor.sendToPlayer(player, new Payload(page, ticks));
    }

    static void put(Entity one, UUID page, int ticks) {
        flights(one.level()).put(one.getUUID(), new Flight(page, one.level().getGameTime() + ticks));
    }

    /** Whether somebody can bump into a body now. */
    public static boolean touches(Entity one, UUID body) {
        Map<UUID, Flight> flights = flights(one.level());
        if (flights.isEmpty()) return true;
        Flight flight = flights.get(one.getUUID());
        if (flight == null || flight.page.equals(body)) return true;
        if (one.level().getGameTime() <= flight.until) return false;
        flights.remove(one.getUUID());
        return true;
    }

    static void clear() {
        SERVER.clear();
        CLIENT.clear();
    }

    private static Map<UUID, Flight> flights(Level level) {
        return level.isClientSide ? CLIENT : SERVER;
    }
}
