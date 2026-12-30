package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: a pipeline hit landed. Sent by the combat core to everyone tracking the target (and the
 * target/attacker themselves if players). The client spawns a damage number at (x, y, z) and, when
 * the local player is the attacker or the target, plays hit-stop for {@code hitStopTicks}.
 *
 * @param attackerId entity id, or -1 if none
 * @param targetIsPlayer true when a player took the hit (numbers render in the "you got hurt" style)
 * @param tags what the hit was, one bit for each {@code combat/HitTag} by its ordinal: what shows a hit goes by these
 */
public record HitFeedbackPayload(int attackerId, int targetId, double x, double y, double z, float amount,
                                 boolean crit, boolean killed, boolean targetIsPlayer, int hitStopTicks, int tags) implements CustomPacketPayload {
    public static final Type<HitFeedbackPayload> TYPE = new Type<>(KcIds.id("hit_feedback"));
    public static final StreamCodec<FriendlyByteBuf, HitFeedbackPayload> CODEC =
            StreamCodec.ofMember(HitFeedbackPayload::write, HitFeedbackPayload::new);

    private HitFeedbackPayload(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readFloat(),
                buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readVarInt(), buf.readVarInt());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(attackerId);
        buf.writeVarInt(targetId);
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
        buf.writeFloat(amount);
        buf.writeBoolean(crit);
        buf.writeBoolean(killed);
        buf.writeBoolean(targetIsPlayer);
        buf.writeVarInt(hitStopTicks);
        buf.writeVarInt(tags);
    }

    @Override
    public Type<HitFeedbackPayload> type() {
        return TYPE;
    }
}
