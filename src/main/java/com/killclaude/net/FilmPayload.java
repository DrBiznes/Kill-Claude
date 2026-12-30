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
 * @param entity whom it is about, for {@link Kind#BOSS}, {@link Kind#VOTES}, {@link Kind#SKIP}, {@link Kind#LEAVE} and {@link Kind#LAND}; ticks for
 *               {@link Kind#ROLL}
 * @param amount ticks for {@link Kind#BOSS}, percent for {@link Kind#SHAKE}, degrees for {@link Kind#ROLL}. For {@link Kind#VOTES}: how many
 *               want the boss's film skipped, times 100, plus how many watch it. For {@link Kind#LEAVE}: the ticks until that player is gone,
 *               times 1000, plus the ticks until the whole party is. For {@link Kind#LAND}: how many land before them. For {@link Kind#DISTANCE}: tenths of a block
 *               farther behind the player, or nearer
 */
public record FilmPayload(int kind, int entity, int amount) implements CustomPacketPayload {
    public enum Kind { BOSS, SHAKE, SHOULDER, ENTRANCE, GATE, ARRIVAL, ROLL, VOTES, SKIP, LEAVE, LAND, DISTANCE }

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
