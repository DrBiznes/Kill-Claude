package com.killclaude.playground.menu;

import com.killclaude.KcIds;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: what came of a press.
 *
 * @param close  the player was taken somewhere, so the menu is in the way
 * @param says   what the button had to say, or nothing
 * @param states what every switch is set to now, by page/button
 */
public record PressedPayload(boolean close, boolean success, Component says, Map<String, String> states) implements CustomPacketPayload {
    public static final Type<PressedPayload> TYPE = new Type<>(KcIds.id("playground_pressed"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PressedPayload> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, PressedPayload::close, ByteBufCodecs.BOOL,
            PressedPayload::success, ComponentSerialization.TRUSTED_STREAM_CODEC, PressedPayload::says,
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, ByteBufCodecs.STRING_UTF8), PressedPayload::states, PressedPayload::new);

    @Override
    public Type<PressedPayload> type() {
        return TYPE;
    }
}
