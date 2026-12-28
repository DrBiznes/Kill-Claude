package com.killclaude.items.swap;

import com.killclaude.KcIds;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.Item;

/**
 * C2S: the answer to a {@link SwapPayload}.
 *
 * @param slot what it replaces, as the inventory counts, or {@link #LEAVE}
 * @param item what the player saw in that slot: if it holds something else by now, nothing happens
 */
public record SwapChoicePayload(int id, int slot, Item item) implements CustomPacketPayload {
    public static final int LEAVE = -1;

    public static final Type<SwapChoicePayload> TYPE = new Type<>(KcIds.id("swap_choice"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SwapChoicePayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, SwapChoicePayload::id,
            ByteBufCodecs.VAR_INT, SwapChoicePayload::slot, ByteBufCodecs.registry(Registries.ITEM), SwapChoicePayload::item, SwapChoicePayload::new);

    @Override
    public Type<SwapChoicePayload> type() {
        return TYPE;
    }
}
