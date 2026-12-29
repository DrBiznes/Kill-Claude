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
 * The museum's curator (docs/HUB.md §2b): click him, and one screen has the whole bestiary, which the cases and the gallery show a piece at
 * a time. Everything on it is in the player's own profile already, so the server only says "open". The screen is {@code client/BestiaryScreen}.
 */
public final class Curator {
    private Curator() {}

    /** Who answers a click with the screen ({@code Resident}). */
    public static final String ID = "curator";

    /** S2C: he opens it for you. */
    public record Open() implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(KcIds.id("bestiary_open"));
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

    /** A click on the curator. @return false if they have to talk instead */
    public static boolean open(ServerPlayer player) {
        if (!Profiles.ready(player)) return false;
        KcNetwork.sendToPlayer(player, new Open());
        return true;
    }
}
