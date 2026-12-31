package com.killclaude.utility.grep;

import com.killclaude.KcIds;
import io.netty.buffer.ByteBuf;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * What one player's Grep sees. Sent again while it lasts, because enemies move and chests are opened.
 *
 * @param pulse a new one: the ring starts from {@code x y z}
 * @param left  ticks it still lasts, 0 to take it away
 */
public record GrepPayload(boolean pulse, int left, double x, double y, double z, List<Mark> marks) implements CustomPacketPayload {
    public static final int ENEMY = 0, CHEST = 1, HIDDEN_CHEST = 2, SECRET = 3;

    /** @param entity to follow on the client while it knows it, else -1 */
    public record Mark(int kind, int entity, double x, double y, double z) {
        static final StreamCodec<ByteBuf, Mark> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, Mark::kind, ByteBufCodecs.VAR_INT, Mark::entity,
                ByteBufCodecs.DOUBLE, Mark::x, ByteBufCodecs.DOUBLE, Mark::y, ByteBufCodecs.DOUBLE, Mark::z, Mark::new);
    }

    public static final Type<GrepPayload> TYPE = new Type<>(KcIds.id("grep"));
    public static final StreamCodec<ByteBuf, GrepPayload> CODEC = StreamCodec.of((buf, p) -> {
        ByteBufCodecs.BOOL.encode(buf, p.pulse);
        ByteBufCodecs.VAR_INT.encode(buf, p.left);
        buf.writeDouble(p.x).writeDouble(p.y).writeDouble(p.z);
        Mark.CODEC.apply(ByteBufCodecs.list()).encode(buf, p.marks);
    }, buf -> new GrepPayload(ByteBufCodecs.BOOL.decode(buf), ByteBufCodecs.VAR_INT.decode(buf), buf.readDouble(), buf.readDouble(), buf.readDouble(),
            Mark.CODEC.apply(ByteBufCodecs.list()).decode(buf)));

    /** Set by the client. */
    public static volatile Consumer<GrepPayload> onReceive = payload -> {};

    @Override
    public Type<GrepPayload> type() {
        return TYPE;
    }
}
