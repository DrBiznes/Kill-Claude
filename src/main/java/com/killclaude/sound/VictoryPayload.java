package com.killclaude.sound;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C: a wool goes into the monument, so the victory piece begins (docs/SOUND.md §3b). @param count how many are in now: each lifts it by half a tone */
public record VictoryPayload(int count) implements CustomPacketPayload {
    public static final Type<VictoryPayload> TYPE = new Type<>(KcIds.id("victory"));
    public static final StreamCodec<FriendlyByteBuf, VictoryPayload> CODEC = StreamCodec.ofMember((payload, buf) -> buf.writeVarInt(payload.count), buf -> new VictoryPayload(buf.readVarInt()));

    @Override
    public Type<VictoryPayload> type() {
        return TYPE;
    }
}
