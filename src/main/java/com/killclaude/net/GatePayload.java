package com.killclaude.net;

import com.killclaude.KcIds;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import org.jetbrains.annotations.Nullable;

/**
 * S2C: how things stand at the hub's gate.
 *
 * @param open        the start screen is open on this player's side, or should open now
 * @param members     who goes, the one who starts it first
 * @param temperature id of the {@code Temperature} the next run starts with
 * @param modifiers   ids of the {@code RunModifier}s the next run starts with
 * @param left        the run that was left, or null
 * @param goesOn      the run being built is that one
 * @param built       how much of it stands, in percent
 */
public record GatePayload(Phase phase, boolean open, List<Member> members, String temperature, List<String> modifiers, @Nullable Left left, boolean goesOn, int built) implements CustomPacketPayload {
    /** Quiet: nobody has called a run. Called: it is being built and friends get ready. Leaving: the gate takes everyone. */
    public enum Phase { QUIET, CALLED, LEAVING }

    public static final GatePayload NONE = new GatePayload(Phase.QUIET, false, List.of(), "", List.of(), null, false, 0);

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

    /** @param world id of the layer it stopped in */
    public record Left(String world, int wools, int minutes) {}

    public static final Type<GatePayload> TYPE = new Type<>(KcIds.id("gate"));
    public static final StreamCodec<FriendlyByteBuf, GatePayload> CODEC = StreamCodec.ofMember(GatePayload::write, GatePayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeEnum(phase);
        buf.writeBoolean(open);
        buf.writeCollection(members, (out, member) -> member.write(out));
        buf.writeUtf(temperature);
        buf.writeCollection(modifiers, (out, id) -> out.writeUtf(id, 32));
        buf.writeBoolean(left != null);
        if (left != null) buf.writeUtf(left.world).writeVarInt(left.wools).writeVarInt(left.minutes);
        buf.writeBoolean(goesOn);
        buf.writeVarInt(built);
    }

    private static GatePayload read(FriendlyByteBuf buf) {
        return new GatePayload(buf.readEnum(Phase.class), buf.readBoolean(), buf.readList(Member::new), buf.readUtf(), buf.readList(in -> in.readUtf(32)),
                buf.readBoolean() ? new Left(buf.readUtf(), buf.readVarInt(), buf.readVarInt()) : null, buf.readBoolean(), buf.readVarInt());
    }

    @Override
    public Type<GatePayload> type() {
        return TYPE;
    }
}
