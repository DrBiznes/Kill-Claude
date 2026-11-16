package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * C2S: the client performed a predicted air jump. The server validates the count against AIR_JUMPS,
 * resets fall distance, fires ON_JUMP and plays the effect for other players.
 */
public record AirJumpPayload() implements CustomPacketPayload {
    public static final Type<AirJumpPayload> TYPE = new Type<>(KcIds.id("air_jump"));
    public static final AirJumpPayload INSTANCE = new AirJumpPayload();
    public static final StreamCodec<FriendlyByteBuf, AirJumpPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<AirJumpPayload> type() {
        return TYPE;
    }
}
