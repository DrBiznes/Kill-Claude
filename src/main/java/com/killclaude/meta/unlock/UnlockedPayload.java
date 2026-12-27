package com.killclaude.meta.unlock;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C: the receiver has just earned an item. */
public record UnlockedPayload(String item) implements CustomPacketPayload {
    public static final Type<UnlockedPayload> TYPE = new Type<>(KcIds.id("unlocked"));
    public static final StreamCodec<FriendlyByteBuf, UnlockedPayload> CODEC = StreamCodec.of((buf, p) -> buf.writeUtf(p.item, 64), buf -> new UnlockedPayload(buf.readUtf(64)));

    @Override
    public Type<UnlockedPayload> type() {
        return TYPE;
    }
}
