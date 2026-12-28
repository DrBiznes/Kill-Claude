package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * C2S: this player has seen enough of a boss's film: it ended, they skipped it, or they have boss intros off
 * ({@code camera.Films}). The boss waits for nobody who has.
 *
 * @param entity the boss
 */
public record FilmSeenPayload(int entity) implements CustomPacketPayload {
    public static final Type<FilmSeenPayload> TYPE = new Type<>(KcIds.id("film_seen"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FilmSeenPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, FilmSeenPayload::entity, FilmSeenPayload::new);

    @Override
    public Type<FilmSeenPayload> type() {
        return TYPE;
    }
}
