package com.killclaude.world.hub.opening;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C, only from the playground: show his message again. In the game the lobby does it, before the classes. */
public record MessagePayload() implements CustomPacketPayload {
    public static final MessagePayload INSTANCE = new MessagePayload();
    public static final Type<MessagePayload> TYPE = new Type<>(KcIds.id("opening_message"));
    public static final StreamCodec<FriendlyByteBuf, MessagePayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<MessagePayload> type() {
        return TYPE;
    }
}
