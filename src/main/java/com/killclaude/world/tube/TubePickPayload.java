package com.killclaude.world.tube;

import com.killclaude.KcIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** C2S: a place clicked on the map of the station the player is at. */
public record TubePickPayload(int stop) implements CustomPacketPayload {
    public static final Type<TubePickPayload> TYPE = new Type<>(KcIds.id("tube_pick"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TubePickPayload> CODEC = ByteBufCodecs.VAR_INT.map(TubePickPayload::new, TubePickPayload::stop).cast();

    @Override
    public Type<TubePickPayload> type() {
        return TYPE;
    }
}
