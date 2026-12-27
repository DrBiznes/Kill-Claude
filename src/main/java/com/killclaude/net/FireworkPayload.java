package com.killclaude.net;

import com.killclaude.KcIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.phys.Vec3;

/** S2C: a firework goes off here. Only light and sound: a real rocket's blast would hurt the people celebrating. */
public record FireworkPayload(double x, double y, double z, FireworkExplosion explosion) implements CustomPacketPayload {
    public static final Type<FireworkPayload> TYPE = new Type<>(KcIds.id("firework"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FireworkPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.DOUBLE, FireworkPayload::x, ByteBufCodecs.DOUBLE, FireworkPayload::y, ByteBufCodecs.DOUBLE, FireworkPayload::z,
            FireworkExplosion.STREAM_CODEC, FireworkPayload::explosion, FireworkPayload::new);

    public FireworkPayload(Vec3 at, FireworkExplosion explosion) {
        this(at.x, at.y, at.z, explosion);
    }

    @Override
    public Type<FireworkPayload> type() {
        return TYPE;
    }
}
