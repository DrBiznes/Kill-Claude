package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C, to the host only: Claude at the gate offers to show them his study. */
public record StudyOfferPayload() implements CustomPacketPayload {
    public static final StudyOfferPayload INSTANCE = new StudyOfferPayload();
    public static final Type<StudyOfferPayload> TYPE = new Type<>(KcIds.id("study_offer"));
    public static final StreamCodec<FriendlyByteBuf, StudyOfferPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<StudyOfferPayload> type() {
        return TYPE;
    }
}
