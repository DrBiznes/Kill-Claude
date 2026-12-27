package com.killclaude.world.hub.people;

import com.killclaude.KcIds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/** How the postmaster and the host's own game talk about a letter. The address is in neither: it never leaves the host's screen. */
public final class LetterPayloads {
    private LetterPayloads() {}

    /** S2C: this player took a letter, so open their world to friends. */
    public record Open() implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(KcIds.id("letter_open"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = StreamCodec.unit(new Open());

        @Override
        public Type<Open> type() {
            return TYPE;
        }
    }

    public enum News { READY, FAILED, COPIED }

    /** C2S: how it went. */
    public record Report(News news) implements CustomPacketPayload {
        public static final Type<Report> TYPE = new Type<>(KcIds.id("letter_report"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Report> CODEC = ByteBufCodecs.VAR_INT
                .map(i -> new Report(News.values()[Math.floorMod(i, News.values().length)]), r -> r.news().ordinal()).cast();

        @Override
        public Type<Report> type() {
            return TYPE;
        }
    }

    /** Set by the client. */
    public static volatile Runnable onOpen = () -> {};

    static void register(PayloadRegistrar registrar) {
        registrar.playToClient(Open.TYPE, Open.CODEC, (payload, ctx) -> onOpen.run());
        registrar.playToServer(Report.TYPE, Report.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) Postmaster.report(player, payload.news());
        });
    }
}
