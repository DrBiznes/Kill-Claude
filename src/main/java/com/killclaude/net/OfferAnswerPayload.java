package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** C2S: the player pressed the key for yes or for no on what Claude offers them. The server checks that something waits for their answer. */
public record OfferAnswerPayload(boolean yes) implements CustomPacketPayload {
    public static final Type<OfferAnswerPayload> TYPE = new Type<>(KcIds.id("offer_answer"));
    public static final StreamCodec<FriendlyByteBuf, OfferAnswerPayload> CODEC = StreamCodec.of((buf, payload) -> buf.writeBoolean(payload.yes), buf -> new OfferAnswerPayload(buf.readBoolean()));

    @Override
    public Type<OfferAnswerPayload> type() {
        return TYPE;
    }
}
