package com.killclaude.rooms.chest;

import com.killclaude.KcIds;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * C2S: a player's hand on a chest.
 *
 * @param what {@link #OPEN}, {@link #ALL}, or the {@link ChestPayload.Item#id()} they take
 */
public record ChestUsePayload(BlockPos pos, int what) implements CustomPacketPayload {
    public static final int OPEN = -1, ALL = -2;

    public static final Type<ChestUsePayload> TYPE = new Type<>(KcIds.id("chest_use"));
    public static final StreamCodec<ByteBuf, ChestUsePayload> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, ChestUsePayload::pos,
            ByteBufCodecs.VAR_INT, ChestUsePayload::what, ChestUsePayload::new);

    @Override
    public Type<ChestUsePayload> type() {
        return TYPE;
    }
}
