package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** C2S: the player clicked a {@link com.killclaude.rooms.block.ClickBlock}, with either button. */
public record ClickPayload(BlockPos pos) implements CustomPacketPayload {
    public static final Type<ClickPayload> TYPE = new Type<>(KcIds.id("click"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClickPayload> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, ClickPayload::pos, ClickPayload::new);

    @Override
    public Type<ClickPayload> type() {
        return TYPE;
    }
}
