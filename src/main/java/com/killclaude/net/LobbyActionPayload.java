package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** C2S: a button on the lobby screen. {@code set} is what was picked: a {@code StartingSet} id for CHOOSE, a {@code Temperature} id for TEMPERATURE, and otherwise empty. */
public record LobbyActionPayload(Action action, String set) implements CustomPacketPayload {
    public enum Action { CHOOSE, TEMPERATURE, READY, NOT_READY, START }

    public LobbyActionPayload(Action action) {
        this(action, "");
    }

    public static final Type<LobbyActionPayload> TYPE = new Type<>(KcIds.id("lobby_action"));
    public static final StreamCodec<FriendlyByteBuf, LobbyActionPayload> CODEC = StreamCodec.ofMember(
            (payload, buf) -> buf.writeEnum(payload.action).writeUtf(payload.set, 32),
            buf -> new LobbyActionPayload(buf.readEnum(Action.class), buf.readUtf(32)));

    @Override
    public Type<LobbyActionPayload> type() {
        return TYPE;
    }
}
