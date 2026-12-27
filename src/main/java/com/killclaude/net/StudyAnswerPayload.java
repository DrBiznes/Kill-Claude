package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** C2S: the answer to {@link StudyOfferPayload}. {@code go} takes them there. */
public record StudyAnswerPayload(boolean go) implements CustomPacketPayload {
    public static final Type<StudyAnswerPayload> TYPE = new Type<>(KcIds.id("study_answer"));
    public static final StreamCodec<FriendlyByteBuf, StudyAnswerPayload> CODEC = StreamCodec.ofMember(
            (payload, buf) -> buf.writeBoolean(payload.go), buf -> new StudyAnswerPayload(buf.readBoolean()));

    @Override
    public Type<StudyAnswerPayload> type() {
        return TYPE;
    }
}
