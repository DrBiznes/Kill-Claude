package com.killclaude.meta.unlock;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C: open the receiver's list of achievements. For the playground's button; in the game it is in the pause menu. */
public record ShowAchievementsPayload() implements CustomPacketPayload {
    public static final Type<ShowAchievementsPayload> TYPE = new Type<>(KcIds.id("show_achievements"));
    public static final StreamCodec<FriendlyByteBuf, ShowAchievementsPayload> CODEC = StreamCodec.unit(new ShowAchievementsPayload());

    @Override
    public Type<ShowAchievementsPayload> type() {
        return TYPE;
    }
}
