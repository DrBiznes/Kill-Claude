package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * C2S: what this player says to a boss's film ({@code camera.Films}).
 *
 * @param entity the boss
 * @param skip   true: they want it skipped, which happens once everybody who watches wants it. False: they don't watch it any more,
 *               because it ended or they have boss intros off, and nobody waits for them
 */
public record FilmSeenPayload(int entity, boolean skip) implements CustomPacketPayload {
    public static final Type<FilmSeenPayload> TYPE = new Type<>(KcIds.id("film_seen"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FilmSeenPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, FilmSeenPayload::entity, ByteBufCodecs.BOOL, FilmSeenPayload::skip, FilmSeenPayload::new);

    @Override
    public Type<FilmSeenPayload> type() {
        return TYPE;
    }
}
