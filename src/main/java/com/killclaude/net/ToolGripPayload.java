package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C: what Tool Use would do for the player who holds it, for their crosshair. Only the server knows which bodies are loose and light enough. */
public record ToolGripPayload(Grip grip) implements CustomPacketPayload {
    public enum Grip { NOTHING, IN_REACH, HELD }

    public static final Type<ToolGripPayload> TYPE = new Type<>(KcIds.id("tool_grip"));
    public static final StreamCodec<FriendlyByteBuf, ToolGripPayload> CODEC =
            StreamCodec.of((buf, payload) -> buf.writeEnum(payload.grip), buf -> new ToolGripPayload(buf.readEnum(Grip.class)));

    @Override
    public Type<ToolGripPayload> type() {
        return TYPE;
    }
}
