package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/**
 * C2S: a Subagent at the ranch was clicked. Only the player's own game draws those who are at home, so it says which one it was.
 *
 * @param key {@code Herd.One#key} of the one to take along, or empty to send home the one that is with the player
 * @param at  where it stands
 */
public record RanchPayload(String key, Vec3 at) implements CustomPacketPayload {
    private static final int MAX = 64;

    public static final Type<RanchPayload> TYPE = new Type<>(KcIds.id("ranch"));
    public static final StreamCodec<FriendlyByteBuf, RanchPayload> CODEC = StreamCodec.ofMember((payload, buf) -> {
        buf.writeUtf(payload.key, MAX);
        buf.writeVec3(payload.at);
    }, buf -> new RanchPayload(buf.readUtf(MAX), buf.readVec3()));

    @Override
    public Type<RanchPayload> type() {
        return TYPE;
    }
}
