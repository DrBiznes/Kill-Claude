package com.killclaude.sound;

import com.killclaude.KcIds;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** C2S: put this song on. @param track empty stops it */
public record JukeboxPayload(BlockPos at, String track) implements CustomPacketPayload {
    public static final Type<JukeboxPayload> TYPE = new Type<>(KcIds.id("jukebox"));
    public static final StreamCodec<FriendlyByteBuf, JukeboxPayload> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC, JukeboxPayload::at,
            ByteBufCodecs.stringUtf8(64), JukeboxPayload::track, JukeboxPayload::new);

    @Override
    public Type<JukeboxPayload> type() {
        return TYPE;
    }
}
