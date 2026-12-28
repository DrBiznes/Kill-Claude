package com.killclaude.world.hub.opening;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C, only from the playground: open the letter again. In the game the main menu does it, before there is a server. */
public record LetterPayload() implements CustomPacketPayload {
    public static final LetterPayload INSTANCE = new LetterPayload();
    public static final Type<LetterPayload> TYPE = new Type<>(KcIds.id("opening_letter"));
    public static final StreamCodec<FriendlyByteBuf, LetterPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<LetterPayload> type() {
        return TYPE;
    }
}
