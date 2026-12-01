package com.killclaude.combat.arsenal;

import com.killclaude.KcIds;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: LMB (primary) or RMB (secondary) went down or up while an {@link ActionItem} is held. */
public record ArsenalInputPayload(boolean secondary, boolean pressed) implements CustomPacketPayload {
    public static final Type<ArsenalInputPayload> TYPE = new Type<>(KcIds.id("arsenal_input"));
    public static final StreamCodec<ByteBuf, ArsenalInputPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, ArsenalInputPayload::secondary,
            ByteBufCodecs.BOOL, ArsenalInputPayload::pressed,
            ArsenalInputPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
