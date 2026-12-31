package com.killclaude.combat.melee;

import com.killclaude.KcIds;
import com.killclaude.net.KcNetwork;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

/**
 * Server to everyone near: what Zero Latency's magic looks like now. Looks only. {@code client/ZeroLatencyClient} draws it.
 *
 * @param owner whose sword it is
 * @param size  a radius or a reach in blocks
 * @param ticks how long it takes or lasts
 * @param n     a number of its own, or 0
 */
public record ZeroLatencyPayload(Kind kind, int owner, Vec3 a, Vec3 b, float size, int ticks, int n) implements CustomPacketPayload {
    public enum Kind {
        /** Time stops round a, size out, for ticks. n is 1 after a perfect draw. */
        OPEN,
        /** A cut opens from a to b in so many ticks and hangs there. */
        CUT,
        /** The cut that opened last ends at b after all: a wall was in the way. */
        CUT_END,
        /** Enemy n has been cut, along b, and now has as many cuts as ticks says. */
        MARK,
        /** Into the sheath: the bang comes in so many ticks. */
        CLOSE,
        /** Every cut goes off. n is 1 if the last slash is still to come. */
        BURST,
        /** The last slash: a sword as long as size comes down ahead of a, where b looks, and hits in so many ticks. */
        SPLIT,
        /** Called off: all of it is gone, and nothing goes off. */
        GONE,
        /** The ghost blade does a cut again, from a along b, in so many ticks. n is the {@link Hit.Way}. */
        GHOST,
        /** The sword is in its sheath: it glints after so many ticks, n ticks after that are right on it, and size ticks is as long as it stays. */
        SHEATHE,
        /** Out of the sheath again, or whatever else took it out. */
        PUT_AWAY
    }

    public static final Type<ZeroLatencyPayload> TYPE = new Type<>(KcIds.id("zero_latency"));
    public static final StreamCodec<FriendlyByteBuf, ZeroLatencyPayload> STREAM_CODEC = StreamCodec.ofMember(ZeroLatencyPayload::write, ZeroLatencyPayload::new);
    private static final double SEEN = 96;

    /** Set by the client. */
    public static volatile Consumer<ZeroLatencyPayload> onClient = payload -> {};

    private ZeroLatencyPayload(FriendlyByteBuf buf) {
        this(buf.readEnum(Kind.class), buf.readVarInt(), buf.readVec3(), buf.readVec3(), buf.readFloat(), buf.readVarInt(), buf.readVarInt());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeEnum(kind);
        buf.writeVarInt(owner);
        buf.writeVec3(a);
        buf.writeVec3(b);
        buf.writeFloat(size);
        buf.writeVarInt(ticks);
        buf.writeVarInt(n);
    }

    static void init(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> event.registrar("1").playToClient(TYPE, STREAM_CODEC,
                (payload, context) -> context.enqueueWork(() -> onClient.accept(payload))));
    }

    static void send(ServerPlayer owner, Kind kind, Vec3 a, Vec3 b, double size, int ticks, int n) {
        ZeroLatencyPayload payload = new ZeroLatencyPayload(kind, owner.getId(), a, b, (float) size, ticks, n);
        for (ServerPlayer viewer : owner.serverLevel().players()) {
            if (viewer == owner || viewer.distanceToSqr(owner) <= SEEN * SEEN) KcNetwork.sendToPlayer(viewer, payload);
        }
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
