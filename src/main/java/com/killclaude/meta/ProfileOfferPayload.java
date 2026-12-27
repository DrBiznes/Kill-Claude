package com.killclaude.meta;

import com.killclaude.KcIds;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * C2S: one part of the player's profile, on joining. {@link ProfileSeenPayload#ALL} ends them.
 *
 * @param session of the host who changed it last
 * @param seq     that change's number there
 */
public record ProfileOfferPayload(String id, byte[] data, UUID session, int seq) implements CustomPacketPayload {
    public static final Type<ProfileOfferPayload> TYPE = new Type<>(KcIds.id("profile_offer"));
    public static final StreamCodec<FriendlyByteBuf, ProfileOfferPayload> CODEC = StreamCodec.of((buf, p) -> {
        buf.writeUtf(p.id, ProfileData.MAX_ID);
        buf.writeByteArray(p.data);
        buf.writeUUID(p.session);
        buf.writeVarInt(p.seq);
    }, buf -> new ProfileOfferPayload(buf.readUtf(ProfileData.MAX_ID), buf.readByteArray(ProfileData.MAX_BYTES), buf.readUUID(), buf.readVarInt()));

    @Override
    public Type<ProfileOfferPayload> type() {
        return TYPE;
    }
}
