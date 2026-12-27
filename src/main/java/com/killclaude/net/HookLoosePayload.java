package com.killclaude.net;

import com.killclaude.KcIds;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C: the physics bodies near a player with a Hookshot that come to them when hooked. */
public record HookLoosePayload(Set<UUID> bodies) implements CustomPacketPayload {
    public static final Type<HookLoosePayload> TYPE = new Type<>(KcIds.id("hook_loose"));
    public static final StreamCodec<FriendlyByteBuf, HookLoosePayload> CODEC = UUIDUtil.STREAM_CODEC
            .apply(ByteBufCodecs.<io.netty.buffer.ByteBuf, UUID, Set<UUID>>collection(HashSet::new))
            .map(HookLoosePayload::new, HookLoosePayload::bodies).cast();

    @Override
    public Type<HookLoosePayload> type() {
        return TYPE;
    }
}
