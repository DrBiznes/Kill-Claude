package com.killclaude.items.swap;

import com.killclaude.KcIds;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/**
 * S2C: there is no room for this, so what should it replace?
 *
 * @param id    of the offer, for {@link SwapChoicePayload}. {@link #CLOSE} ends whatever was offered
 * @param stack what the player gets, as many as they get
 * @param price what it costs them on top, in Tokens
 */
public record SwapPayload(int id, ItemStack stack, int price) implements CustomPacketPayload {
    public static final int CLOSE = 0;

    public static final Type<SwapPayload> TYPE = new Type<>(KcIds.id("swap"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SwapPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, SwapPayload::id,
            ItemStack.OPTIONAL_STREAM_CODEC, SwapPayload::stack, ByteBufCodecs.VAR_INT, SwapPayload::price, SwapPayload::new);

    /** Assigned only from client code. */
    public static volatile Consumer<SwapPayload> onReceive = payload -> {};

    @Override
    public Type<SwapPayload> type() {
        return TYPE;
    }
}
