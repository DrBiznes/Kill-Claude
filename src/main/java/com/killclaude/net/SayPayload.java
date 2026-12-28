package com.killclaude.net;

import com.killclaude.KcIds;
import com.killclaude.run.Says;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: Claude says something, for the box by his face ({@link Says}).
 *
 * @param text empty while he is still thinking about an answer
 * @param face {@link Says.Face} by number
 */
public record SayPayload(Component text, int face, boolean tip, boolean copy) implements CustomPacketPayload {
    public static final Type<SayPayload> TYPE = new Type<>(KcIds.id("say"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SayPayload> CODEC = StreamCodec.composite(ComponentSerialization.TRUSTED_STREAM_CODEC, SayPayload::text, ByteBufCodecs.VAR_INT,
            SayPayload::face, ByteBufCodecs.BOOL, SayPayload::tip, ByteBufCodecs.BOOL, SayPayload::copy, SayPayload::new);

    public static SayPayload of(Says says) {
        return new SayPayload(says.text(), says.face().ordinal(), says.tip(), says.copy());
    }

    public static SayPayload thinking(boolean copy) {
        return new SayPayload(Component.empty(), 0, false, copy);
    }

    @Override
    public Type<SayPayload> type() {
        return TYPE;
    }
}
