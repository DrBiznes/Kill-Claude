package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: the camera should do something ({@code camera.Films}).
 *
 * @param kind   {@link Kind} by number
 * @param entity whom it is about, for {@link Kind#BOSS}, {@link Kind#VOTES} and {@link Kind#SKIP}; ticks for {@link Kind#ROLL}
 * @param amount ticks for {@link Kind#BOSS}, percent for {@link Kind#SHAKE}, degrees for {@link Kind#ROLL}. For {@link Kind#VOTES}: how many
 *               want the boss's film skipped, times 100, plus how many watch it
 */
public record FilmPayload(int kind, int entity, int amount) implements CustomPacketPayload {
    public enum Kind { BOSS, SHAKE, SHOULDER, ENTRANCE, GATE, ARRIVAL, ROLL, VOTES, SKIP }

    public static final Type<FilmPayload> TYPE = new Type<>(KcIds.id("film"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FilmPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, FilmPayload::kind,
            ByteBufCodecs.VAR_INT, FilmPayload::entity, ByteBufCodecs.VAR_INT, FilmPayload::amount, FilmPayload::new);

    public FilmPayload(Kind kind, int entity, int amount) {
        this(kind.ordinal(), entity, amount);
    }

    @Override
    public Type<FilmPayload> type() {
        return TYPE;
    }
}
