package com.killclaude.rooms.content.frontier;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** C2S: the rider of a {@link FrontierHorse} pressed the sprint key, which feeds it a carrot. The server decides whether there is one. */
public record SpurPayload() implements CustomPacketPayload {
    public static final Type<SpurPayload> TYPE = new Type<>(KcIds.id("frontier_spur"));
    public static final SpurPayload INSTANCE = new SpurPayload();
    public static final StreamCodec<FriendlyByteBuf, SpurPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<SpurPayload> type() {
        return TYPE;
    }
}
