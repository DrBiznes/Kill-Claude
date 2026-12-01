package com.killclaude.net;

import com.killclaude.KcIds;
import com.killclaude.combat.Move;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * C2S: the client performed a predicted movement upgrade (Slam, Wall Kick, Leap). The server checks
 * the player owns it, then does the landing damage and the effects other players see.
 */
public record MovePayload(Move move) implements CustomPacketPayload {
    public static final Type<MovePayload> TYPE = new Type<>(KcIds.id("move"));
    public static final StreamCodec<FriendlyByteBuf, MovePayload> CODEC = StreamCodec.ofMember(MovePayload::write, MovePayload::new);

    private MovePayload(FriendlyByteBuf buf) {
        this(buf.readEnum(Move.class));
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeEnum(move);
    }

    @Override
    public Type<MovePayload> type() {
        return TYPE;
    }
}
