package com.killclaude.meta;

import com.killclaude.net.KcNetwork;
import com.killclaude.world.Playground;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.UnaryOperator;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.level.ServerPlayer;

/**
 * What the players here keep between runs, on the server (docs/dev/PROFILE.md). Each player's own game brings their profile
 * along on joining and gets every change back at once; nothing of it is stored here. Server thread only.
 */
public final class Profiles {
    private Profiles() {}

    /** This stretch of the server running, so that a change's number from another host or an earlier evening means nothing. */
    private static UUID session = UUID.randomUUID();
    private static final Map<UUID, HostedProfile> PROFILES = new HashMap<>();

    static HostedProfile of(UUID player) {
        return PROFILES.computeIfAbsent(player, id -> new HostedProfile(session));
    }

    /** Whether the player's profile has arrived. Until then, a moment after they join, every part reads as empty. */
    public static boolean ready(ServerPlayer player) {
        return of(player.getUUID()).ready();
    }

    public static <T> T get(ServerPlayer player, ProfilePart<T> part) {
        return of(player.getUUID()).get(part);
    }

    /** Also of someone whose connection dropped, as {@link #change(UUID, ProfilePart, UnaryOperator)}. */
    public static <T> T get(UUID player, ProfilePart<T> part) {
        return of(player).get(part);
    }

    public static <T> void change(ServerPlayer player, ProfilePart<T> part, UnaryOperator<T> how) {
        change(player.getUUID(), part, how);
    }

    /**
     * Also for someone whose connection dropped: they get it if they come back before the host closes the game.
     *
     * @param how makes the new value of the old one. It may run later and more than once, so it uses only what it is given
     */
    public static <T> void change(UUID player, ProfilePart<T> part, UnaryOperator<T> how) {
        of(player).change(part, how);
    }

    /** Empties the copy a player has in the playground. Real progress can't be cleared: @return false there. */
    public static boolean clearCopy(ServerPlayer player) {
        return of(player.getUUID()).clear();
    }

    // ---- Wired by MetaModule --------------------------------------------------------------------

    static void joined(ServerPlayer player) {
        of(player.getUUID()).joined();
        // Game-test players have no game of their own that could send one.
        if (player.server instanceof GameTestServer) complete(player);
    }

    static void left(ServerPlayer player) {
        left(player.getUUID());
    }

    /** Their record stays, also with nothing owed: a change made while they are away must be numbered after those their game has. */
    static void left(UUID player) {
        of(player).left();
    }

    static void offered(ServerPlayer player, ProfileOfferPayload offer) {
        of(player.getUUID()).offered(offer.id(), offer.data(), offer.session(), offer.seq());
    }

    static void seen(ServerPlayer player, ProfileSeenPayload seen) {
        if (seen.equals(ProfileSeenPayload.ALL)) complete(player);
        else of(player.getUUID()).seen(seen.id(), seen.session(), seen.seq());
    }

    private static void complete(ServerPlayer player) {
        of(player.getUUID()).complete(Playground.owns(player.server), payload -> KcNetwork.sendToPlayer(player, payload));
    }

    static void stopped() {
        PROFILES.clear();
        session = UUID.randomUUID();
    }
}
