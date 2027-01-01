package com.killclaude.utility.sudo;

import com.killclaude.KcIds;
import com.killclaude.net.KcNetwork;
import io.netty.buffer.ByteBuf;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerPlayer;

/**
 * A countdown over the crosshair, for sudo and the Free Trial: how long is left of how long. Nothing left takes it away.
 *
 * @param which {@link #SUDO} or {@link #TRIAL}
 */
public record TimerPayload(int which, int left, int total) implements CustomPacketPayload {
    public static final int SUDO = 0, TRIAL = 1;

    public static final Type<TimerPayload> TYPE = new Type<>(KcIds.id("utility_timer"));
    public static final StreamCodec<ByteBuf, TimerPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, TimerPayload::which, ByteBufCodecs.VAR_INT, TimerPayload::left, ByteBufCodecs.VAR_INT, TimerPayload::total, TimerPayload::new);

    /** Set by the client. */
    public static volatile Consumer<TimerPayload> onReceive = payload -> {};

    @Override
    public Type<TimerPayload> type() {
        return TYPE;
    }

    public static void send(ServerPlayer player, int which, int left, int total) {
        KcNetwork.sendToPlayer(player, new TimerPayload(which, left, total));
    }

    /** The big announcement ({@code client/hud/Titles} draws Minecraft's titles in the game's look). */
    public static void title(ServerPlayer player, Component head, Component under) {
        if (player.connection == null) return;
        player.connection.send(new ClientboundSetTitlesAnimationPacket(3, 30, 8));
        player.connection.send(new ClientboundSetSubtitleTextPacket(under));
        player.connection.send(new ClientboundSetTitleTextPacket(head));
    }
}
