package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: a player's body makes a move ({@code motion.Motions}). To everybody who sees them, and to themselves.
 *
 * @param player the player's entity id
 * @param motion the animation's name; empty stops the one that plays
 * @param ticks  how long the move should take, or 0 for as long as it was drawn
 */
public record MotionPayload(int player, String motion, int ticks) implements CustomPacketPayload {
    public static final Type<MotionPayload> TYPE = new Type<>(KcIds.id("motion"));
    public static final StreamCodec<RegistryFriendlyByteBuf, MotionPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, MotionPayload::player,
            ByteBufCodecs.STRING_UTF8, MotionPayload::motion, ByteBufCodecs.VAR_INT, MotionPayload::ticks, MotionPayload::new);

    @Override
    public Type<MotionPayload> type() {
        return TYPE;
    }
}
