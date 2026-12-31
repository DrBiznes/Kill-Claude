package com.killclaude.net;

import com.killclaude.KcIds;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C: the whole lobby lineup, in the order they came, and what the big button does for you. No members means the player is no longer in the lobby. */
public record LobbyPayload(List<Member> members, List<Person> everyone, Go go) implements CustomPacketPayload {
    public static final LobbyPayload CLOSED = new LobbyPayload(List.of(), List.of(), Go.WAIT);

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

    /**
     * Anybody in the game, in the row or not: who has one of the seats and who watches.
     *
     * @param plays has a seat
     */
    public record Person(UUID id, String name, boolean plays, boolean host) {
        private Person(FriendlyByteBuf buf) {
            this(UUIDUtil.STREAM_CODEC.decode(buf), buf.readUtf(), buf.readBoolean(), buf.readBoolean());
        }

        private void write(FriendlyByteBuf buf) {
            UUIDUtil.STREAM_CODEC.encode(buf, id);
            buf.writeUtf(name);
            buf.writeBoolean(plays);
            buf.writeBoolean(host);
        }
    }

    public static final Type<LobbyPayload> TYPE = new Type<>(KcIds.id("lobby"));
    public static final StreamCodec<FriendlyByteBuf, LobbyPayload> CODEC = StreamCodec.ofMember(
            (payload, buf) -> {
                buf.writeCollection(payload.members, (out, member) -> member.write(out));
                buf.writeCollection(payload.everyone, (out, person) -> person.write(out));
                buf.writeEnum(payload.go);
            },
            buf -> new LobbyPayload(buf.readList(Member::new), buf.readList(Person::new), buf.readEnum(Go.class)));

    @Override
    public Type<LobbyPayload> type() {
        return TYPE;
    }
}
