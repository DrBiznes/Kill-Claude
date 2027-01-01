package com.killclaude.net;

import com.killclaude.KcIds;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * C2S: a button on the lobby screen.
 *
 * @param set whose meaning goes with the action: a {@code StartingSet} id for CHOOSE, and otherwise empty
 * @param who whose seat SIT and WATCH are about: oneself, or anybody for whoever hosts
 */
public record LobbyActionPayload(Action action, String set, UUID who) implements CustomPacketPayload {
    public enum Action { CHOOSE, PLAY, SIT, WATCH }

    private static final UUID NOBODY = new UUID(0, 0);

    public LobbyActionPayload(Action action) {
        this(action, "");
    }

    public LobbyActionPayload(Action action, String set) {
        this(action, set, NOBODY);
    }

    public LobbyActionPayload(Action action, UUID who) {
        this(action, "", who);
    }

    public static final Type<LobbyActionPayload> TYPE = new Type<>(KcIds.id("lobby_action"));
    public static final StreamCodec<FriendlyByteBuf, LobbyActionPayload> CODEC = StreamCodec.ofMember(
            (payload, buf) -> buf.writeEnum(payload.action).writeUtf(payload.set, 32).writeUUID(payload.who),
            buf -> new LobbyActionPayload(buf.readEnum(Action.class), buf.readUtf(32), buf.readUUID()));

    @Override
    public Type<LobbyActionPayload> type() {
        return TYPE;
    }
}
