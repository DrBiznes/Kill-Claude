package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/**
 * S2C: one of our own guns shows something (combat/gun/own/GunFx). Looks only.
 *
 * @param gun     its id
 * @param what    which of its effects, by the gun's own count
 * @param shooter entity id
 * @param target  entity id, or -1
 */
public record GunFxPayload(String gun, int what, int shooter, int target, Vec3 at, Vec3 to, float size) implements CustomPacketPayload {
    public static final Type<GunFxPayload> TYPE = new Type<>(KcIds.id("gun_fx"));
    public static final StreamCodec<FriendlyByteBuf, GunFxPayload> CODEC = StreamCodec.ofMember(GunFxPayload::write, GunFxPayload::new);

    private GunFxPayload(FriendlyByteBuf buf) {
        this(buf.readUtf(64), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVec3(), buf.readVec3(), buf.readFloat());
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeUtf(gun, 64);
        buf.writeVarInt(what);
        buf.writeVarInt(shooter);
        buf.writeVarInt(target);
        buf.writeVec3(at);
        buf.writeVec3(to);
        buf.writeFloat(size);
    }

    @Override
    public Type<GunFxPayload> type() {
        return TYPE;
    }
}
