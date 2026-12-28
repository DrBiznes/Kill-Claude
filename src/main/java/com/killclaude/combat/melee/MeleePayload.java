package com.killclaude.combat.melee;

import com.killclaude.KcIds;
import io.netty.buffer.ByteBuf;
import java.util.function.Consumer;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/**
 * Server to the player who swings: what the hands do now, and where it carries them. The client moves itself, so that it is smooth.
 *
 * @param speed how fast the hands are; 1 is as drawn
 * @param push  a speed in blocks a tick
 * @param glide 0 adds the push once; more keeps the player at that speed along the floor for so many ticks
 */
public record MeleePayload(Move move, float speed, Vec3 push, int glide) implements CustomPacketPayload {
    public static final Type<MeleePayload> TYPE = new Type<>(KcIds.id("melee_move"));
    private static final StreamCodec<ByteBuf, Vec3> VEC = StreamCodec.composite(ByteBufCodecs.DOUBLE, Vec3::x, ByteBufCodecs.DOUBLE, Vec3::y, ByteBufCodecs.DOUBLE, Vec3::z, Vec3::new);
    public static final StreamCodec<ByteBuf, MeleePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(i -> Move.ALL[Math.floorMod(i, Move.ALL.length)], Move::ordinal), MeleePayload::move,
            ByteBufCodecs.FLOAT, MeleePayload::speed, VEC, MeleePayload::push, ByteBufCodecs.VAR_INT, MeleePayload::glide, MeleePayload::new);

    /** Set by the client. */
    public static volatile Consumer<MeleePayload> onClient = payload -> {};

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
