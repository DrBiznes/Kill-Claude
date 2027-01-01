package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** C2S: a button of the start screen, or the ready key. {@code what} is a {@code StartingSet} id for CHOOSE, a {@code Temperature} id for TEMPERATURE, a {@code RunModifier} id for MODIFIER, and otherwise empty. */
public record GateActionPayload(Action action, String what) implements CustomPacketPayload {
    /** START begins a new run and throws away the one that was left. MODIFIER switches one on, or off if it was on. GO_NOW doesn't wait for whoever isn't ready. WATCH and PLAY give up one's own seat and take it back. */
    public enum Action { CLOSED, CHOOSE, TEMPERATURE, START, GO_ON, READY, NOT_READY, GO_NOW, CALL_OFF, MODIFIER, WATCH, PLAY }

    public GateActionPayload(Action action) {
        this(action, "");
    }

    public static final Type<GateActionPayload> TYPE = new Type<>(KcIds.id("gate_action"));
    public static final StreamCodec<FriendlyByteBuf, GateActionPayload> CODEC = StreamCodec.ofMember(
            (payload, buf) -> buf.writeEnum(payload.action).writeUtf(payload.what, 32),
            buf -> new GateActionPayload(buf.readEnum(Action.class), buf.readUtf(32)));

    @Override
    public Type<GateActionPayload> type() {
        return TYPE;
    }
}
