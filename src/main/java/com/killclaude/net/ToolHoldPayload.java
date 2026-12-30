package com.killclaude.net;

import com.killclaude.KcIds;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/**
 * S2C, to everyone in the level: what a player holds with Tool Use, or that they hold nothing any more. For the beam and the marks round the
 * body, and so that the holder's crosshair looks through what they carry (physics/client/ToolUseClient).
 *
 * @param holder the player's entity id
 * @param held   false: they let go, and the rest means nothing
 * @param middle the body's middle in its own block grid
 * @param half   half its size along each of its own axes
 */
public record ToolHoldPayload(int holder, boolean held, UUID body, Vec3 middle, Vec3 half) implements CustomPacketPayload {
    public static final Type<ToolHoldPayload> TYPE = new Type<>(KcIds.id("tool_hold"));
    public static final StreamCodec<FriendlyByteBuf, ToolHoldPayload> CODEC = StreamCodec.of((buf, p) -> {
        buf.writeVarInt(p.holder);
        buf.writeBoolean(p.held);
        if (!p.held) return;
        buf.writeUUID(p.body);
        buf.writeVec3(p.middle);
        buf.writeVec3(p.half);
    }, buf -> {
        int holder = buf.readVarInt();
        if (!buf.readBoolean()) return letGo(holder);
        return new ToolHoldPayload(holder, true, buf.readUUID(), buf.readVec3(), buf.readVec3());
    });

    public static ToolHoldPayload letGo(int holder) {
        return new ToolHoldPayload(holder, false, new UUID(0, 0), Vec3.ZERO, Vec3.ZERO);
    }

    @Override
    public Type<ToolHoldPayload> type() {
        return TYPE;
    }
}
