package com.killclaude.world.hub.keepsakes;

import com.killclaude.KcIds;
import com.killclaude.meta.Profiles;
import com.killclaude.net.KcNetwork;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * The lighthouse keeper's log (docs/HUB.md §2b): click him and he opens it. All of it is in the player's own profile already, so the server
 * only says "open". The screen is {@code client/LogScreen}.
 */
public final class KeeperLog {
    private KeeperLog() {}

    /** Who answers a click with the screen ({@code Resident}). */
    public static final String ID = "lighthouse_keeper";

    /** S2C: he opens it for you. */
    public record Open() implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(KcIds.id("log_open"));
        public static final StreamCodec<FriendlyByteBuf, Open> CODEC = StreamCodec.unit(new Open());

        @Override
        public Type<Open> type() {
            return TYPE;
        }
    }

    /** Wired by {@code client/KeepsakesClient}. */
    public static volatile Runnable onOpen = () -> {};

    static void register(PayloadRegistrar registrar) {
        registrar.playToClient(Open.TYPE, Open.CODEC, (payload, ctx) -> onOpen.run());
    }

    /** A click on the keeper. @return false if he has to talk instead */
    public static boolean open(ServerPlayer player) {
        if (!Profiles.ready(player)) return false;
        KcNetwork.sendToPlayer(player, new Open());
        return true;
    }
}
