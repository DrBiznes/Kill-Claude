package com.killclaude.net;

import com.killclaude.KcIds;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: what stands on the instruments in Claude's study, for everybody in it. Friends get it too, so it holds nothing they should not have:
 * of the key only whether there is one, and never the address of a server.
 *
 * @param other    another company's model instead of Anthropic's
 * @param choice   {@code Setup.Choice} by number. Counts only without {@code other}
 * @param thinks   the model that makes the plans, or empty
 * @param talks    the model that answers, or empty
 * @param example  the numbers are made up, for the playground
 * @param days     dollars for each of the last days, today last
 * @param runs     dollars for each of the last runs, the newest last
 * @param line     what he said when the bell was rung, or the key of what went wrong
 */
public record StudyPayload(boolean on, boolean other, int choice, String thinks, String talks, KeyState key, double capRun, double capMonth,
        double run, double month, double total, boolean example, List<Double> days, List<Double> runs, int calls, int failed, long read, long cached, long wrote,
        Bell bell, String line) implements CustomPacketPayload {

    public enum KeyState { NONE, THERE, NOT_NEEDED }

    public enum Bell { QUIET, THINKING, ANSWERED, FAILED }

    /** Whether he would really think in the next run. */
    public boolean awake() {
        return on && key != KeyState.NONE && !thinks.isEmpty();
    }

    public static final Type<StudyPayload> TYPE = new Type<>(KcIds.id("study"));
    public static final StreamCodec<FriendlyByteBuf, StudyPayload> CODEC = StreamCodec.ofMember(StudyPayload::write, StudyPayload::read);

    private void write(FriendlyByteBuf buf) {
        buf.writeBoolean(on).writeBoolean(other);
        buf.writeVarInt(choice).writeUtf(thinks).writeUtf(talks).writeEnum(key);
        buf.writeDouble(capRun).writeDouble(capMonth).writeDouble(run).writeDouble(month).writeDouble(total);
        buf.writeBoolean(example);
        buf.writeCollection(days, FriendlyByteBuf::writeDouble);
        buf.writeCollection(runs, FriendlyByteBuf::writeDouble);
        buf.writeVarInt(calls).writeVarInt(failed).writeVarLong(read).writeVarLong(cached).writeVarLong(wrote).writeEnum(bell).writeUtf(line);
    }

    private static StudyPayload read(FriendlyByteBuf buf) {
        return new StudyPayload(buf.readBoolean(), buf.readBoolean(), buf.readVarInt(), buf.readUtf(), buf.readUtf(), buf.readEnum(KeyState.class),
                buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readBoolean(),
                buf.readList(FriendlyByteBuf::readDouble), buf.readList(FriendlyByteBuf::readDouble), buf.readVarInt(), buf.readVarInt(), buf.readVarLong(), buf.readVarLong(), buf.readVarLong(),
                buf.readEnum(Bell.class), buf.readUtf());
    }

    @Override
    public Type<StudyPayload> type() {
        return TYPE;
    }
}
