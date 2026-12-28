package com.killclaude.playground.menu;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * C2S: something in the playground's menu was pressed.
 *
 * @param key {@link #OPEN} to be sent the menu, {@link #GO} and a page to be taken there, {@link #BACK} to leave a run or the hub, {@link #GIVE} and an item for a stack of it, otherwise page/button
 */
public record PressPayload(String key) implements CustomPacketPayload {
    public static final String OPEN = "", GO = "go:", BACK = "back:", GIVE = "give:";
    public static final Type<PressPayload> TYPE = new Type<>(KcIds.id("playground_press"));
    public static final StreamCodec<FriendlyByteBuf, PressPayload> CODEC = StreamCodec.composite(ByteBufCodecs.stringUtf8(128), PressPayload::key, PressPayload::new);

    @Override
    public Type<PressPayload> type() {
        return TYPE;
    }
}
