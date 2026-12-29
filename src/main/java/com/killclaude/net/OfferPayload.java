package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: what Claude offers this player right now, for the box in their HUD (HUD_AND_UI §2o). The note in the world stays; this is the
 * same question with keys to answer it. Sent twice a second while it waits for their answer, and once with {@code open} false when it is gone.
 *
 * @param left  ticks until it is withdrawn, of {@code total}
 * @param said  how many have said yes, of {@code need}; both 0 when it asks one player only
 */
public record OfferPayload(boolean open, Component head, Component body, int left, int total, int said, int need) implements CustomPacketPayload {
    public static final Type<OfferPayload> TYPE = new Type<>(KcIds.id("offer"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OfferPayload> CODEC = StreamCodec.ofMember(OfferPayload::write, OfferPayload::new);
    public static final OfferPayload NONE = new OfferPayload(false, Component.empty(), Component.empty(), 0, 0, 0, 0);

    private OfferPayload(RegistryFriendlyByteBuf buf) {
        this(buf.readBoolean(), ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf), ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt());
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeBoolean(open);
        ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, head);
        ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, body);
        buf.writeVarInt(left);
        buf.writeVarInt(total);
        buf.writeVarInt(said);
        buf.writeVarInt(need);
    }

    @Override
    public Type<OfferPayload> type() {
        return TYPE;
    }
}
