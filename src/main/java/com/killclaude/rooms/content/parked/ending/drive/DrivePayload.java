package com.killclaude.rooms.content.parked.ending.drive;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** C2S: whoever drives a machine pressed a mouse button. @param own its own move, otherwise a punch */
public record DrivePayload(boolean own) implements CustomPacketPayload {
    public static final Type<DrivePayload> TYPE = new Type<>(KcIds.id("drive"));
    public static final StreamCodec<FriendlyByteBuf, DrivePayload> CODEC = StreamCodec.ofMember(DrivePayload::write, DrivePayload::new);

    private DrivePayload(FriendlyByteBuf buf) {
        this(buf.readBoolean());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeBoolean(own);
    }

    @Override
    public Type<DrivePayload> type() {
        return TYPE;
    }
}
