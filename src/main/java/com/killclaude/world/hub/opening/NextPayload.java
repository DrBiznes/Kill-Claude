package com.killclaude.world.hub.opening;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C: which errand of the first walk a player is on, for the line under the minimap. An {@link Errand}'s ordinal. */
public record NextPayload(int errand) implements CustomPacketPayload {
    public static final Type<NextPayload> TYPE = new Type<>(KcIds.id("opening_next"));
    public static final StreamCodec<FriendlyByteBuf, NextPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, NextPayload::errand, NextPayload::new);

    @Override
    public Type<NextPayload> type() {
        return TYPE;
    }
}
