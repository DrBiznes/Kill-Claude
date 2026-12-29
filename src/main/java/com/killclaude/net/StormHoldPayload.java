package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C: whether The Frontier's dust storms have to wait, because a fight, a race or a round is on (docs/layers/frontier/README.md §1, rule 2). */
public record StormHoldPayload(boolean held) implements CustomPacketPayload {
    public static final Type<StormHoldPayload> TYPE = new Type<>(KcIds.id("storm_hold"));
    public static final StreamCodec<FriendlyByteBuf, StormHoldPayload> CODEC = StreamCodec.ofMember((payload, buf) -> buf.writeBoolean(payload.held), buf -> new StormHoldPayload(buf.readBoolean()));

    @Override
    public Type<StormHoldPayload> type() {
        return TYPE;
    }
}
