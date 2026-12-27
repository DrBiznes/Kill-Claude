package com.killclaude.net;

import com.killclaude.KcIds;
import java.util.List;
import java.util.UUID;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: what our HUD shows beside the vanilla parts (HUD_AND_UI §2). Sent a few times a second, when it changed.
 *
 * @param difficulty the run's, from 1 up; 0 when there is no run to speak of
 * @param clock      whether the difficulty is rising by itself right now
 * @param fights     what the boss bars mean, by the bar's id
 * @param party      everyone in it, the receiver too
 * @param stats      the receiver's own
 */
public record HudPayload(float difficulty, boolean clock, List<Fight> fights, List<Member> party, Stats stats) implements CustomPacketPayload {
    public static final Type<HudPayload> TYPE = new Type<>(KcIds.id("hud"));
    public static final StreamCodec<FriendlyByteBuf, HudPayload> CODEC = StreamCodec.ofMember(HudPayload::write, HudPayload::new);

    /** @param left enemies still standing or on their way, of {@code total} in this wave; both 0 for a boss */
    public record Fight(UUID bar, boolean boss, int round, int rounds, int left, int total) {}

    public record Member(UUID id, String name, float health, float maxHealth, boolean downed) {}

    /** Multipliers where 1 is normal, except {@code crit} and {@code guard}, which are shares. */
    public record Stats(float damage, float rate, float crit, float reload, float guard, float speed) {
        public static final Stats NORMAL = new Stats(1, 1, 0.05f, 1, 0, 1);
    }

    private HudPayload(FriendlyByteBuf buf) {
        this(buf.readFloat(), buf.readBoolean(),
                buf.readList(b -> new Fight(b.readUUID(), b.readBoolean(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt())),
                buf.readList(b -> new Member(b.readUUID(), b.readUtf(), b.readFloat(), b.readFloat(), b.readBoolean())),
                new Stats(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat()));
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeFloat(difficulty);
        buf.writeBoolean(clock);
        buf.writeCollection(fights, (b, f) -> {
            b.writeUUID(f.bar());
            b.writeBoolean(f.boss());
            b.writeVarInt(f.round());
            b.writeVarInt(f.rounds());
            b.writeVarInt(f.left());
            b.writeVarInt(f.total());
        });
        buf.writeCollection(party, (b, m) -> {
            b.writeUUID(m.id());
            b.writeUtf(m.name());
            b.writeFloat(m.health());
            b.writeFloat(m.maxHealth());
            b.writeBoolean(m.downed());
        });
        for (float value : new float[] {stats.damage(), stats.rate(), stats.crit(), stats.reload(), stats.guard(), stats.speed()}) buf.writeFloat(value);
    }

    @Override
    public Type<HudPayload> type() {
        return TYPE;
    }
}
