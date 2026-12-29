package com.killclaude.meta.unlock;

import com.killclaude.KcIds;
import com.killclaude.meta.Profiles;
import com.killclaude.net.KcNetwork;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubStorage;
import com.killclaude.world.hub.people.People;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * The storekeeper's ledger (docs/UNLOCKS.md §4): click him, and one screen lists every weapon and item with its task and how far you
 * are, and the milestones on a page of their own. It only reads the player's profile, so the server does no more than open it. The
 * screen is {@code client/LedgerScreen}.
 */
public final class Ledger {
    private Ledger() {}

    /** Who answers a click with the ledger. */
    public static final String STOREKEEPER = "storekeeper";
    /** The screen shuts when you are further from his desk than this. */
    private static final double REACH = 12;

    /** S2C: he opens it for you. */
    public record Open() implements CustomPacketPayload {
        public static final Type<Open> TYPE = new Type<>(KcIds.id("ledger_open"));
        public static final StreamCodec<FriendlyByteBuf, Open> CODEC = StreamCodec.unit(new Open());

        @Override
        public Type<Open> type() {
            return TYPE;
        }
    }

    /** Wired by {@code client/UnlockClient}. */
    public static volatile Runnable onOpen = () -> {};

    static void init() {
        People.DESKS.put(STOREKEEPER, Ledger::open);
    }

    /** A click on the storekeeper, and the playground's button. @return false if they have to talk instead */
    public static boolean open(ServerPlayer player) {
        if (!Profiles.ready(player)) return false;
        KcNetwork.sendToPlayer(player, new Open());
        return true;
    }

    /** Whether they are still with him. The same on both sides. */
    public static boolean at(Player player) {
        return HubLayout.of(player.level()) == HubLayout.LAND && player.position().distanceToSqr(HubLayout.LAND.world(HubStorage.DESK)) < REACH * REACH;
    }
}
