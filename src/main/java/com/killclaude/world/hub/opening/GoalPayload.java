package com.killclaude.world.hub.opening;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record GoalPayload() implements CustomPacketPayload {
    public static final GoalPayload INSTANCE = new GoalPayload();
    public static final Type<GoalPayload> TYPE = new Type<>(KcIds.id("opening_goal"));
    public static final StreamCodec<FriendlyByteBuf, GoalPayload> CODEC = StreamCodec.unit(INSTANCE);

    @Override
    public Type<GoalPayload> type() {
        return TYPE;
    }
}
