package com.killclaude.combat.melee;

import com.killclaude.KcIds;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to everyone in a level: everything there that stands still in time ({@link Stasis}), so that it is drawn standing still.
 *
 * @param still ids of what doesn't move at all
 * @param slow  ids of what moves at half its speed
 * @param ticks how long this is true unless it is said again
 */
public record StasisPayload(List<Integer> still, List<Integer> slow, int ticks) implements CustomPacketPayload {
    public static final Type<StasisPayload> TYPE = new Type<>(KcIds.id("stasis"));
    private static final StreamCodec<ByteBuf, List<Integer>> IDS = ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list());
    public static final StreamCodec<ByteBuf, StasisPayload> STREAM_CODEC = StreamCodec.composite(IDS, StasisPayload::still, IDS, StasisPayload::slow,
            ByteBufCodecs.VAR_INT, StasisPayload::ticks, StasisPayload::new);

    /** Set by the client. */
    public static volatile Consumer<StasisPayload> onClient = payload -> {};

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
