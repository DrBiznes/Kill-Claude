package com.killclaude.meta;

import com.killclaude.KcIds;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: a part of the receiver's own profile as it is now.
 *
 * @param data empty if there is no such part any more, which only happens to a copy
 * @param seq  the change it is as new as, in this session of the host
 * @param keep into the file, or only for as long as they are here
 */
public record ProfilePartPayload(String id, byte[] data, UUID session, int seq, boolean keep) implements CustomPacketPayload {
    public static final Type<ProfilePartPayload> TYPE = new Type<>(KcIds.id("profile_part"));
    public static final StreamCodec<FriendlyByteBuf, ProfilePartPayload> CODEC = StreamCodec.of((buf, p) -> {
        buf.writeUtf(p.id, ProfileData.MAX_ID);
        buf.writeByteArray(p.data);
        buf.writeUUID(p.session);
        buf.writeVarInt(p.seq);
        buf.writeBoolean(p.keep);
    }, buf -> new ProfilePartPayload(buf.readUtf(ProfileData.MAX_ID), buf.readByteArray(ProfileData.MAX_BYTES), buf.readUUID(), buf.readVarInt(), buf.readBoolean()));

    @Override
    public Type<ProfilePartPayload> type() {
        return TYPE;
    }
}
