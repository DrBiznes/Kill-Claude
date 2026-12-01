package com.killclaude.net;

import com.killclaude.KcIds;
import com.killclaude.combat.ActionSlot;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * C2S: the player pressed or released an action input. The server decides what (if anything) happens,
 * using its own view of the player's position, rotation and held weapon.
 */
public record ActionInputPayload(ActionSlot slot, boolean pressed) implements CustomPacketPayload {
    public static final Type<ActionInputPayload> TYPE = new Type<>(KcIds.id("action_input"));
    public static final StreamCodec<FriendlyByteBuf, ActionInputPayload> CODEC =
            StreamCodec.ofMember(ActionInputPayload::write, ActionInputPayload::new);

    private ActionInputPayload(FriendlyByteBuf buf) {
        this(buf.readEnum(ActionSlot.class), buf.readBoolean());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeEnum(slot);
        buf.writeBoolean(pressed);
    }

    @Override
    public Type<ActionInputPayload> type() {
        return TYPE;
    }
}
