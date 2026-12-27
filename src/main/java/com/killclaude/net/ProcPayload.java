package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C: one of the player's items just did its thing. {@code passive} is {@code Passive.ordinal()}. */
public record ProcPayload(int passive) implements CustomPacketPayload {
    public static final Type<ProcPayload> TYPE = new Type<>(KcIds.id("proc"));
    public static final StreamCodec<FriendlyByteBuf, ProcPayload> CODEC =
            StreamCodec.ofMember((payload, buf) -> buf.writeVarInt(payload.passive()), buf -> new ProcPayload(buf.readVarInt()));

    @Override
    public Type<ProcPayload> type() {
        return TYPE;
    }
}
