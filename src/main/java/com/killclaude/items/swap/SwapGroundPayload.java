package com.killclaude.items.swap;

import com.killclaude.KcIds;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** C2S: a click on an item that lies there because the pack is full. */
public record SwapGroundPayload(int entity) implements CustomPacketPayload {
    public static final Type<SwapGroundPayload> TYPE = new Type<>(KcIds.id("swap_ground"));
    public static final StreamCodec<ByteBuf, SwapGroundPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, SwapGroundPayload::entity, SwapGroundPayload::new);

    @Override
    public Type<SwapGroundPayload> type() {
        return TYPE;
    }
}
