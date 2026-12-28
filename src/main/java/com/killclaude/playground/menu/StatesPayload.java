package com.killclaude.playground.menu;

import com.killclaude.KcIds;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: a switch has changed, by this player's press or somebody else's.
 *
 * @param states what every switch is set to now, by page/button
 */
public record StatesPayload(Map<String, String> states) implements CustomPacketPayload {
    public static final Type<StatesPayload> TYPE = new Type<>(KcIds.id("playground_states"));
    public static final StreamCodec<ByteBuf, StatesPayload> CODEC = ByteBufCodecs.<ByteBuf, String, String, Map<String, String>>map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.STRING_UTF8)
            .map(StatesPayload::new, StatesPayload::states);

    @Override
    public Type<StatesPayload> type() {
        return TYPE;
    }
}
