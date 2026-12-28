package com.killclaude.playground.menu;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: the player came to another part of the playground.
 *
 * @param on    whether the menu's key works at all: only in the playground's own save
 * @param title what the key opens here
 */
public record PlacePayload(boolean on, String title) implements CustomPacketPayload {
    public static final Type<PlacePayload> TYPE = new Type<>(KcIds.id("playground_place"));
    public static final StreamCodec<FriendlyByteBuf, PlacePayload> CODEC = StreamCodec.composite(ByteBufCodecs.BOOL, PlacePayload::on, ByteBufCodecs.STRING_UTF8,
            PlacePayload::title, PlacePayload::new);

    @Override
    public Type<PlacePayload> type() {
        return TYPE;
    }
}
