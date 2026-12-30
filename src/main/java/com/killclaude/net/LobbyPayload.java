package com.killclaude.net;

import com.killclaude.KcIds;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C: the whole lobby lineup, in the order they came, and what the big button does for you. No members means the player is no longer in the lobby. */
public record LobbyPayload(List<Member> members, Go go) implements CustomPacketPayload {
    public static final LobbyPayload CLOSED = new LobbyPayload(List.of(), Go.WAIT);

    /** Until whoever hosts has gone in, the others wait. After that everybody goes when they like, and while a run is on they watch it. */
    public enum Go { WAIT, PLAY, WATCH }

    /**
     * @param set   id of a {@code StartingSet}
     * @param place where in the row they stand ({@code LobbyStage.spot})
     */
    public record Member(UUID id, String name, String set, boolean host, int place) {
        private Member(FriendlyByteBuf buf) {
            this(UUIDUtil.STREAM_CODEC.decode(buf), buf.readUtf(), buf.readUtf(), buf.readBoolean(), buf.readVarInt());
        }

        private void write(FriendlyByteBuf buf) {
            UUIDUtil.STREAM_CODEC.encode(buf, id);
            buf.writeUtf(name);
            buf.writeUtf(set);
            buf.writeBoolean(host);
            buf.writeVarInt(place);
        }
    }

    public static final Type<LobbyPayload> TYPE = new Type<>(KcIds.id("lobby"));
    public static final StreamCodec<FriendlyByteBuf, LobbyPayload> CODEC = StreamCodec.ofMember(
            (payload, buf) -> {
                buf.writeCollection(payload.members, (out, member) -> member.write(out));
                buf.writeEnum(payload.go);
            },
            buf -> new LobbyPayload(buf.readList(Member::new), buf.readEnum(Go.class)));

    @Override
    public Type<LobbyPayload> type() {
        return TYPE;
    }
}
