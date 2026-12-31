package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** C2S: the Subagent that is with the player was clicked at the ranch, and stays there from now on. Those at home are clicked as any entity is. */
public record RanchPayload() implements CustomPacketPayload {
    public static final Type<RanchPayload> TYPE = new Type<>(KcIds.id("ranch"));
    public static final StreamCodec<FriendlyByteBuf, RanchPayload> CODEC = StreamCodec.unit(new RanchPayload());

    @Override
    public Type<RanchPayload> type() {
        return TYPE;
    }
}
