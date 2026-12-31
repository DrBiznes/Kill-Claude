package com.killclaude.harbour;

import com.killclaude.KcIds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** A click on a harbour star. It goes this way because a weapon in the hand takes the click for itself. */
public record HarbourStarPayload(BlockPos at) implements CustomPacketPayload {
    public static final Type<HarbourStarPayload> TYPE = new Type<>(KcIds.id("harbour_star"));
    public static final StreamCodec<FriendlyByteBuf, HarbourStarPayload> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, HarbourStarPayload::at, HarbourStarPayload::new);

    @Override
    public Type<HarbourStarPayload> type() {
        return TYPE;
    }
}
