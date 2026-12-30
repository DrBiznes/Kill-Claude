package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: a player has a loose body by its side and pushes it, or no longer ({@code physics.PlayerPush}, docs/MOTION.md). To everybody who
 * sees them, and to themselves. Sent again every {@link #EVERY} ticks while it lasts; a client that hears nothing for longer takes it as over.
 *
 * @param player the player's entity id
 */
public record PushingPayload(int player, boolean on) implements CustomPacketPayload {
    public static final int EVERY = 10;
    public static final Type<PushingPayload> TYPE = new Type<>(KcIds.id("pushing"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PushingPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, PushingPayload::player,
            ByteBufCodecs.BOOL, PushingPayload::on, PushingPayload::new);

    @Override
    public Type<PushingPayload> type() {
        return TYPE;
    }
}
