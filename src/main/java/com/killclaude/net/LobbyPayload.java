package com.killclaude.net;

import com.killclaude.KcIds;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: the whole lobby lineup, left to right. Empty means the player is no longer in the lobby.
 *
 * @param temperature id of the {@code Temperature} the next run starts with
 */
public record LobbyPayload(List<Member> members, String temperature) implements CustomPacketPayload {
    public static final LobbyPayload CLOSED = new LobbyPayload(List.of(), "");

    /** @param set id of a {@code StartingSet} */
    public record Member(UUID id, String name, String set, boolean host, boolean ready) {
        private Member(FriendlyByteBuf buf) {
            this(UUIDUtil.STREAM_CODEC.decode(buf), buf.readUtf(), buf.readUtf(), buf.readBoolean(), buf.readBoolean());
        }

        private void write(FriendlyByteBuf buf) {
            UUIDUtil.STREAM_CODEC.encode(buf, id);
            buf.writeUtf(name);
            buf.writeUtf(set);
            buf.writeBoolean(host);
            buf.writeBoolean(ready);
        }
    }

    public static final Type<LobbyPayload> TYPE = new Type<>(KcIds.id("lobby"));
    public static final StreamCodec<FriendlyByteBuf, LobbyPayload> CODEC = StreamCodec.ofMember(
            (payload, buf) -> {
                buf.writeCollection(payload.members, (out, member) -> member.write(out));
                buf.writeUtf(payload.temperature);
            },
            buf -> new LobbyPayload(buf.readList(Member::new), buf.readUtf()));

    @Override
    public Type<LobbyPayload> type() {
        return TYPE;
    }
}
