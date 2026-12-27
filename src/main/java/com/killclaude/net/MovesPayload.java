package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C: which movement upgrades the player owns ({@code Move.bit()} mask) and how many air jumps they get, and how many Tail Calls they carry. */
public record MovesPayload(int mask, int airJumps, int tailCalls) implements CustomPacketPayload {
    public static final Type<MovesPayload> TYPE = new Type<>(KcIds.id("moves"));
    public static final StreamCodec<FriendlyByteBuf, MovesPayload> CODEC = StreamCodec.ofMember(MovesPayload::write, MovesPayload::new);

    private MovesPayload(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(mask);
        buf.writeVarInt(airJumps);
        buf.writeVarInt(tailCalls);
    }

    @Override
    public Type<MovesPayload> type() {
        return TYPE;
    }
}
