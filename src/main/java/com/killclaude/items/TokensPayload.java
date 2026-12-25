package com.killclaude.items;

import com.killclaude.KcIds;
import io.netty.buffer.ByteBuf;
import java.util.function.IntConsumer;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: how many Tokens the player has. */
public record TokensPayload(int amount) implements CustomPacketPayload {
    public static final Type<TokensPayload> TYPE = new Type<>(KcIds.id("tokens"));
    public static final StreamCodec<ByteBuf, TokensPayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, TokensPayload::amount, TokensPayload::new);

    /** Assigned only from client code. */
    public static volatile IntConsumer onReceive = amount -> {};

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
