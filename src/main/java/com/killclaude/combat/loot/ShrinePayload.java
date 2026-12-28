package com.killclaude.combat.loot;

import com.killclaude.KcIds;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: what the cards over the weapon shrine's plates need to name a price. */
public record ShrinePayload(int layer, int gambles, int step) implements CustomPacketPayload {
    public static final Type<ShrinePayload> TYPE = new Type<>(KcIds.id("weapon_shrine"));
    public static final StreamCodec<ByteBuf, ShrinePayload> STREAM_CODEC =
            StreamCodec.composite(ByteBufCodecs.VAR_INT, ShrinePayload::layer, ByteBufCodecs.VAR_INT, ShrinePayload::gambles, ByteBufCodecs.VAR_INT, ShrinePayload::step, ShrinePayload::new);

    /** The last one that arrived. Client only. */
    public static volatile ShrinePayload latest = new ShrinePayload(1, 0, com.killclaude.director.Economy.REROLL_STEP);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
