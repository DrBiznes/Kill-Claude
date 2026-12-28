package com.killclaude.items.swap;

import com.killclaude.KcIds;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.Item;

/**
 * C2S: destroy the whole stack in this slot, to make room.
 *
 * @param slot as the inventory counts
 * @param item what the player saw in it: if it holds something else by now, nothing happens
 */
public record DestroyItemPayload(int slot, Item item) implements CustomPacketPayload {
    public static final Type<DestroyItemPayload> TYPE = new Type<>(KcIds.id("destroy_item"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DestroyItemPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, DestroyItemPayload::slot,
            ByteBufCodecs.registry(Registries.ITEM), DestroyItemPayload::item, DestroyItemPayload::new);

    @Override
    public Type<DestroyItemPayload> type() {
        return TYPE;
    }
}
