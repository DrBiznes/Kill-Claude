package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** C2S: what the player wrote on the name tag of the Subagent that is with them. Empty takes the tag off. */
public record NamePayload(String name) implements CustomPacketPayload {
    private static final int MAX = 64;

    public static final Type<NamePayload> TYPE = new Type<>(KcIds.id("subagent_name"));
    public static final StreamCodec<FriendlyByteBuf, NamePayload> CODEC = StreamCodec.ofMember((payload, buf) -> buf.writeUtf(payload.name, MAX), buf -> new NamePayload(buf.readUtf(MAX)));

    @Override
    public Type<NamePayload> type() {
        return TYPE;
    }
}
