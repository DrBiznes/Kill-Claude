package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C: the server gave the air jumps back for a reason the client can't know of, a kill in the air with Hang Time. */
public record AirJumpRefillPayload() implements CustomPacketPayload {
    public static final Type<AirJumpRefillPayload> TYPE = new Type<>(KcIds.id("air_jump_refill"));
    public static final AirJumpRefillPayload INSTANCE = new AirJumpRefillPayload();
    public static final StreamCodec<FriendlyByteBuf, AirJumpRefillPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<AirJumpRefillPayload> type() {
        return TYPE;
    }
}
