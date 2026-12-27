package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * C2S: one of the hub's places was clicked on the big map. The server checks that the player is in a hub.
 *
 * @param place its place in the list the server sent ({@link MapViewPayload#places})
 */
public record TravelPayload(int place) implements CustomPacketPayload {
    public static final Type<TravelPayload> TYPE = new Type<>(KcIds.id("travel"));
    public static final StreamCodec<FriendlyByteBuf, TravelPayload> CODEC = StreamCodec.ofMember((payload, buf) -> buf.writeVarInt(payload.place),
            buf -> new TravelPayload(buf.readVarInt()));

    @Override
    public Type<TravelPayload> type() {
        return TYPE;
    }
}
