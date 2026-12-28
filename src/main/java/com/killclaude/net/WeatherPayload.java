package com.killclaude.net;

import com.killclaude.KcIds;
import java.util.Locale;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** S2C: how the layers' weather behaves from now on. Only the playground's button sends it. */
public record WeatherPayload(Mode mode) implements CustomPacketPayload {
    public enum Mode {
        /** As the world's clock has it. */
        NATURAL("as it comes"),
        CALM("calm"),
        FULL("full strength");

        /** For the playground's button. */
        public final String label;

        Mode(String label) {
            this.label = label;
        }

        public Mode next() {
            return values()[(ordinal() + 1) % values().length];
        }

        public static Mode byName(String name) {
            for (Mode mode : values()) if (mode.name().toLowerCase(Locale.ROOT).equals(name)) return mode;
            return NATURAL;
        }
    }

    public static final Type<WeatherPayload> TYPE = new Type<>(KcIds.id("weather"));
    public static final StreamCodec<FriendlyByteBuf, WeatherPayload> CODEC = StreamCodec.ofMember((payload, buf) -> buf.writeEnum(payload.mode), buf -> new WeatherPayload(buf.readEnum(Mode.class)));

    @Override
    public Type<WeatherPayload> type() {
        return TYPE;
    }
}
