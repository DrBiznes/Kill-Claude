package com.killclaude.world.shop;

import com.killclaude.KcIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** C2S: the player left-clicked a shopkeeper. */
public record PokePayload(int entity) implements CustomPacketPayload {
    public static final Type<PokePayload> TYPE = new Type<>(KcIds.id("poke"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PokePayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, PokePayload::entity, PokePayload::new);

    @Override
    public Type<PokePayload> type() {
        return TYPE;
    }
}
