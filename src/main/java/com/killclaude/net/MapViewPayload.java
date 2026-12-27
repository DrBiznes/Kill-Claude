package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: how the minimap looks at where the receiver is (HUD_AND_UI §3). Sent when it changes.
 *
 * @param view {@code run.MapFeed.View.ordinal()}
 * @param run  another number is another run: the map forgets what it has seen
 */
public record MapViewPayload(int view, int run) implements CustomPacketPayload {
    public static final Type<MapViewPayload> TYPE = new Type<>(KcIds.id("map_view"));
    public static final StreamCodec<FriendlyByteBuf, MapViewPayload> CODEC = StreamCodec.ofMember(
            (payload, buf) -> {
                buf.writeByte(payload.view);
                buf.writeVarInt(payload.run);
            },
            buf -> new MapViewPayload(buf.readByte(), buf.readVarInt()));

    @Override
    public Type<MapViewPayload> type() {
        return TYPE;
    }
}
