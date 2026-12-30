package com.killclaude.setup;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: show the first-time setup, for the playground.
 *
 * @param page which page it opens on, from 0
 */
public record SetupPayload(int page) implements CustomPacketPayload {
    public static final Type<SetupPayload> TYPE = new Type<>(KcIds.id("setup"));
    public static final StreamCodec<FriendlyByteBuf, SetupPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, SetupPayload::page, SetupPayload::new);

    @Override
    public Type<SetupPayload> type() {
        return TYPE;
    }
}
