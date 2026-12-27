package com.killclaude.meta;

import com.killclaude.KcIds;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** C2S: the player's game has this part up to this change. */
public record ProfileSeenPayload(String id, UUID session, int seq) implements CustomPacketPayload {
    /** On joining: that was the whole profile. */
    public static final ProfileSeenPayload ALL = new ProfileSeenPayload("", new UUID(0, 0), 0);

    public static final Type<ProfileSeenPayload> TYPE = new Type<>(KcIds.id("profile_seen"));
    public static final StreamCodec<FriendlyByteBuf, ProfileSeenPayload> CODEC = StreamCodec.of((buf, p) -> {
        buf.writeUtf(p.id, ProfileData.MAX_ID);
        buf.writeUUID(p.session);
        buf.writeVarInt(p.seq);
    }, buf -> new ProfileSeenPayload(buf.readUtf(ProfileData.MAX_ID), buf.readUUID(), buf.readVarInt()));

    @Override
    public Type<ProfileSeenPayload> type() {
        return TYPE;
    }
}
