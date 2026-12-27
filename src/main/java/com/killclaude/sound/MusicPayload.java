package com.killclaude.sound;

import com.killclaude.KcIds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * S2C: what the receiver should hear. Sent when it changes.
 *
 * @param serial  another number is another start, also of the same song. Without a track: the song that may still play to its end
 * @param track   {@link Track#id}, or empty for silence
 * @param loop    a fight's: at full strength from the first note, and again from the start when it is over
 * @param jukebox somebody put it on
 * @param cut     whatever plays stops at once instead of fading
 * @param step    how many rounds of the fight are behind you
 * @param pulse   how pressed a small fight is, 0 to 4, or -1 without one. The track holds its breath meanwhile
 */
public record MusicPayload(int serial, String track, boolean loop, boolean jukebox, boolean cut, int step, int pulse) implements CustomPacketPayload {
    public static final MusicPayload SILENCE = new MusicPayload(0, "", false, false, false, 0, -1);

    public static final Type<MusicPayload> TYPE = new Type<>(KcIds.id("music"));
    public static final StreamCodec<FriendlyByteBuf, MusicPayload> CODEC = StreamCodec.ofMember(MusicPayload::write, MusicPayload::read);

    MusicPayload withPulse(int level) {
        return new MusicPayload(serial, track, loop, jukebox, cut, step, level);
    }

    private void write(FriendlyByteBuf buf) {
        buf.writeVarInt(serial).writeUtf(track).writeBoolean(loop).writeBoolean(jukebox).writeBoolean(cut);
        buf.writeVarInt(step).writeByte(pulse);
    }

    private static MusicPayload read(FriendlyByteBuf buf) {
        return new MusicPayload(buf.readVarInt(), buf.readUtf(), buf.readBoolean(), buf.readBoolean(), buf.readBoolean(), buf.readVarInt(), buf.readByte());
    }

    @Override
    public Type<MusicPayload> type() {
        return TYPE;
    }
}
