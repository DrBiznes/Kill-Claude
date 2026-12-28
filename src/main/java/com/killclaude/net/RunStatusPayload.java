package com.killclaude.net;

import com.killclaude.KcIds;
import java.util.List;
import java.util.Optional;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: how the run stands, for the pause screen (HUD_AND_UI §6). Once a second to everyone in it or watching.
 *
 * @param title       the layer's name
 * @param layer       which one it is, from 1; 0 in the ending
 * @param temperature how hard the run is, with its colour
 * @param modifiers   ids of the {@code RunModifier}s that are on
 * @param ticks       how long the run has lasted
 * @param next        what to do now; empty when that speaks for itself
 */
public record RunStatusPayload(Component title, int layer, Component temperature, List<String> modifiers, int ticks, List<Branch> branches, Optional<Component> next) implements CustomPacketPayload {
    public static final Type<RunStatusPayload> TYPE = new Type<>(KcIds.id("run_status"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RunStatusPayload> CODEC = StreamCodec.ofMember(RunStatusPayload::write, RunStatusPayload::new);

    /** Where a branch's wool is: still in there, with somebody, with the receiver, on the monument. */
    public enum Wool { THERE, TAKEN, YOURS, PLACED }

    public record Branch(Component name, Wool wool) {}

    private static final StreamCodec<RegistryFriendlyByteBuf, Component> TEXT = ComponentSerialization.TRUSTED_STREAM_CODEC;

    private RunStatusPayload(RegistryFriendlyByteBuf buf) {
        this(TEXT.decode(buf), buf.readVarInt(), TEXT.decode(buf), buf.readList(b -> b.readUtf(32)), buf.readVarInt(),
                buf.readList(b -> new Branch(TEXT.decode(buf), b.readEnum(Wool.class))), buf.readOptional(b -> TEXT.decode(buf)));
    }

    private void write(RegistryFriendlyByteBuf buf) {
        TEXT.encode(buf, title);
        buf.writeVarInt(layer);
        TEXT.encode(buf, temperature);
        buf.writeCollection(modifiers, (b, id) -> b.writeUtf(id, 32));
        buf.writeVarInt(ticks);
        buf.writeCollection(branches, (b, branch) -> {
            TEXT.encode(buf, branch.name());
            b.writeEnum(branch.wool());
        });
        buf.writeOptional(next, (b, text) -> TEXT.encode(buf, text));
    }

    @Override
    public Type<RunStatusPayload> type() {
        return TYPE;
    }
}
