package com.killclaude.net;

import com.killclaude.KcIds;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C: the blocks of the level the receiver is in that do something when clicked, in the world's coordinates. Sent when they change. */
public record ClickSpotsPayload(Set<BlockPos> spots) implements CustomPacketPayload {
    public static final Type<ClickSpotsPayload> TYPE = new Type<>(KcIds.id("click_spots"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClickSpotsPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC.apply(ByteBufCodecs.collection(HashSet::new)), p -> new HashSet<>(p.spots()), ClickSpotsPayload::new);

    @Override
    public Type<ClickSpotsPayload> type() {
        return TYPE;
    }
}
