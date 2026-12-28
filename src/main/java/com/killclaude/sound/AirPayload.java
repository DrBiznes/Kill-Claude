package com.killclaude.sound;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C: the playground's board wants this place's air to be heard here. @param air the name of an {@link Air}, or empty for the place's own */
public record AirPayload(String air) implements CustomPacketPayload {
    public static final Type<AirPayload> TYPE = new Type<>(KcIds.id("air"));
    public static final StreamCodec<FriendlyByteBuf, AirPayload> CODEC = StreamCodec.ofMember((payload, buf) -> buf.writeUtf(payload.air), buf -> new AirPayload(buf.readUtf()));

    @Override
    public Type<AirPayload> type() {
        return TYPE;
    }
}
