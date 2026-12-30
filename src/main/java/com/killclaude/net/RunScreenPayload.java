package com.killclaude.net;

import com.killclaude.KcIds;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: the moments of a run that get more than a line of chat (HUD_AND_UI §2p): you went down, a branch was passed, the layer was passed or the run decided, and how it went.
 *
 * @param outcome {@code Run.Outcome.ordinal()}; unused for {@link Kind#DOWN}, a colour for {@link Kind#PASSED}
 * @param title   the big words
 * @param lines   under them: why you wait, or the run's numbers
 */
public record RunScreenPayload(Kind kind, int outcome, Component title, List<Component> lines) implements CustomPacketPayload {
    public enum Kind {
        /** You are a ghost now. The line says what brings you back. */
        DOWN,
        /** A branch's wool is the party's. The title is the branch's name, {@code outcome} its colour; no lines. */
        PASSED,
        /** The run was won or lost this moment; the way out takes a few seconds more. */
        OVER,
        /** Back in the hub: everything the chat says about the run, as a page. */
        RESULTS
    }

    public static final Type<RunScreenPayload> TYPE = new Type<>(KcIds.id("run_screen"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RunScreenPayload> CODEC = StreamCodec.ofMember(RunScreenPayload::write, RunScreenPayload::new);

    private RunScreenPayload(RegistryFriendlyByteBuf buf) {
        this(buf.readEnum(Kind.class), buf.readVarInt(), ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf), buf.readList(b -> ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf)));
    }

    private void write(RegistryFriendlyByteBuf buf) {
        buf.writeEnum(kind);
        buf.writeVarInt(outcome);
        ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, title);
        buf.writeCollection(lines, (b, line) -> ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, line));
    }

    @Override
    public Type<RunScreenPayload> type() {
        return TYPE;
    }
}
