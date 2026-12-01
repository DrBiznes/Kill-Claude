package com.killclaude.net;

import com.killclaude.KcIds;
import com.killclaude.combat.ActionSlot;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C: a slot went on cooldown (or was reset with remaining = 0). The client counts it down locally. */
public record CooldownPayload(ActionSlot slot, int totalTicks, int remainingTicks) implements CustomPacketPayload {
    public static final Type<CooldownPayload> TYPE = new Type<>(KcIds.id("cooldown"));
    public static final StreamCodec<FriendlyByteBuf, CooldownPayload> CODEC =
            StreamCodec.ofMember(CooldownPayload::write, CooldownPayload::new);

    private CooldownPayload(FriendlyByteBuf buf) {
        this(buf.readEnum(ActionSlot.class), buf.readVarInt(), buf.readVarInt());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeEnum(slot);
        buf.writeVarInt(totalTicks);
        buf.writeVarInt(remainingTicks);
    }

    @Override
    public Type<CooldownPayload> type() {
        return TYPE;
    }
}
