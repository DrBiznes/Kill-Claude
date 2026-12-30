package com.killclaude.items.swap;

import com.killclaude.KcIds;
import com.killclaude.items.StatPreview.Numbers;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: what the player's numbers are and what each swap would make them. Follows a {@link SwapPayload}, and comes again when
 * they change.
 *
 * @param id    of the offer
 * @param after by the slot that would go
 */
public record SwapStatsPayload(int id, Numbers now, Map<Integer, Numbers> after) implements CustomPacketPayload {
    public static final Type<SwapStatsPayload> TYPE = new Type<>(KcIds.id("swap_stats"));
    public static final StreamCodec<FriendlyByteBuf, SwapStatsPayload> CODEC = StreamCodec.ofMember(SwapStatsPayload::write, SwapStatsPayload::new);

    /** Assigned only from client code. */
    public static volatile Consumer<SwapStatsPayload> onReceive = payload -> {};

    private SwapStatsPayload(FriendlyByteBuf buf) {
        this(buf.readVarInt(), read(buf), buf.readMap(HashMap::new, FriendlyByteBuf::readVarInt, SwapStatsPayload::read));
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(id);
        write(buf, now);
        buf.writeMap(after, FriendlyByteBuf::writeVarInt, SwapStatsPayload::write);
    }

    private static Numbers read(FriendlyByteBuf buf) {
        return new Numbers(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat());
    }

    private static void write(FriendlyByteBuf buf, Numbers n) {
        for (float value : new float[] {n.damage(), n.rate(), n.crit(), n.critDamage(), n.reload(), n.guard(), n.speed(), n.health(), n.luck()}) buf.writeFloat(value);
    }

    @Override
    public Type<SwapStatsPayload> type() {
        return TYPE;
    }
}
