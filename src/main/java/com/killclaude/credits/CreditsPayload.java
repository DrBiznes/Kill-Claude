package com.killclaude.credits;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: roll the credits.
 *
 * @param saved see {@link Roll#read}
 */
public record CreditsPayload(boolean saved) implements CustomPacketPayload {
    public static final Type<CreditsPayload> TYPE = new Type<>(KcIds.id("credits"));
    public static final StreamCodec<FriendlyByteBuf, CreditsPayload> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, CreditsPayload::saved, CreditsPayload::new);

    @Override
    public Type<CreditsPayload> type() {
        return TYPE;
    }
}
