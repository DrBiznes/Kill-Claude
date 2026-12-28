package com.killclaude.lobby;

import com.killclaude.net.KcNetwork;
import com.killclaude.net.LobbyActionPayload;
import com.killclaude.net.LobbyPayload;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.Loadouts;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.watch.Watchers;
import com.killclaude.world.Home;
import com.killclaude.world.hub.Hub;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The server's side of the lobby (docs/LOBBY.md): who picks at the hub's way in, where they stand, and letting them
 * go: first whoever hosts, then each of the others when they like. Server thread only.
 */
public final class Lobby {
    private Lobby() {}

    /** The levels are built for up to four. Whoever comes after that watches ({@link Watchers}). */
    public static final int MAX_PARTY = 4;

    /** In the order they arrived. */
    private static final Set<UUID> LINEUP = new LinkedHashSet<>();
    /** What the buttons said last: whether there is a run to watch. */
    private static boolean watchable;

    private static final List<Consumer<ServerPlayer>> GO = new ArrayList<>();

    /** Told of each player who goes on into the hub. Whoever hosts is the first. */
    public static void onGo(Consumer<ServerPlayer> told) {
        GO.add(told);
    }

    public static void init() {
        Home.onArrive(Home.Door.LOBBY, Lobby::arrive);
        Home.onArrive(Home.Door.SOLO, Lobby::arrive);
        Home.onArrive(Home.Door.LATE, Lobby::arriveLate);
        KcNetwork.onLobbyAction = Lobby::act;
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) remove(player);
        });
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> {
            if (!Hub.isHub(event.getEntity().level()) && event.getEntity() instanceof ServerPlayer player) remove(player);
        });
        bus.addListener((ServerTickEvent.Post event) -> {
            if (LINEUP.isEmpty()) return;
            holdStill(event.getServer());
            if (watchable != runIsOn()) sync(event.getServer());
        });
        bus.addListener((LivingIncomingDamageEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && LINEUP.contains(player.getUUID())) event.setCanceled(true);
        });
        bus.addListener((ServerStoppedEvent event) -> {
            LINEUP.clear();
        });
    }

    /** Still picking, with the menu's song in their ears. */
    public static boolean waiting(ServerPlayer player) {
        return LINEUP.contains(player.getUUID());
    }

    private static boolean arrive(ServerPlayer player) {
        if (!player.connection.isAcceptingMessages()) return true;  // just turned away
        if (!Hub.enter(player)) return false;
        // A fifth, or somebody who only watches: straight into the hub.
        if (Watchers.chose(player.getUUID())) return true;
        LINEUP.add(player.getUUID());
        lineUp(player.server);
        sync(player.server);
        return true;
    }

    /** After whoever hosts has gone in. False: straight into the hub. */
    private static boolean arriveLate(ServerPlayer player) {
        if (player.server.isDedicatedServer() || isHost(player)) return false;
        // Back after losing the connection: the run takes them, with what they had.
        Run run = RunManager.current();
        if (run != null && run.away().contains(player.getUUID()) || RunManager.expects(player.getUUID())) return false;
        return arrive(player);
    }

    private static void act(LobbyActionPayload payload, ServerPlayer player) {
        if (!LINEUP.contains(player.getUUID())) return;
        switch (payload.action()) {
            case CHOOSE -> {
                StartingSet set = StartingSet.byId(payload.set());
                if (set == null) return;
                // They hold its items from now on, so the lineup shows who plays what.
                Loadouts.choose(player, set);
            }
            case PLAY -> {
                if (!isHost(player) && !open(player.server)) return;
                go(player);
                return;
            }
        }
        sync(player.server);
    }

    /** They are in the hub already: they turn round, and the camera hands over to their own eyes. Nothing for somebody who isn't picking. */
    public static void go(ServerPlayer player) {
        // Asked before they leave the row, because a dedicated server's host is the first in it.
        boolean host = isHost(player);
        if (!LINEUP.remove(player.getUUID())) return;
        if (host) Home.setDoor(Home.Door.HUB);
        player.teleportTo(player.serverLevel(), player.getX(), player.getY(), player.getZ(), Set.of(), LobbyStage.GO_YAW, 0);
        KcNetwork.sendToPlayer(player, LobbyPayload.CLOSED);
        lineUp(player.server);
        sync(player.server);
        GO.forEach(told -> told.accept(player));
    }

    private static void remove(ServerPlayer player) {
        if (!LINEUP.remove(player.getUUID())) return;
        KcNetwork.sendToPlayer(player, LobbyPayload.CLOSED);
        lineUp(player.server);
        sync(player.server);
    }

    private static List<ServerPlayer> lineup(MinecraftServer server) {
        List<ServerPlayer> players = new ArrayList<>();
        for (UUID id : LINEUP) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player != null) players.add(player);
        }
        return players;
    }

    /** The world's owner; on a dedicated server, whoever has waited longest. */
    private static boolean isHost(ServerPlayer player) {
        if (!player.server.isDedicatedServer()) return player.server.isSingleplayerOwner(player.getGameProfile());
        return !LINEUP.isEmpty() && LINEUP.iterator().next().equals(player.getUUID());
    }

    /** Nobody walks around in the hub before whoever hosts does. */
    private static boolean open(MinecraftServer server) {
        return Home.door() == Home.Door.HUB && lineup(server).stream().noneMatch(Lobby::isHost);
    }

    private static boolean runIsOn() {
        return RunManager.busy() && !RunManager.held();
    }

    private static void lineUp(MinecraftServer server) {
        List<ServerPlayer> players = lineup(server);
        for (int i = 0; i < players.size(); i++) {
            Vec3 spot = LobbyStage.spot(i, players.size());
            ServerPlayer player = players.get(i);
            player.teleportTo(player.serverLevel(), spot.x, spot.y, spot.z, Set.of(), LobbyStage.WAIT_YAW, 0);
        }
    }

    /** The client keeps its own player still; this catches pushes and anything else that moves one. */
    private static void holdStill(MinecraftServer server) {
        List<ServerPlayer> players = lineup(server);
        for (int i = 0; i < players.size(); i++) {
            if (players.get(i).position().distanceToSqr(LobbyStage.spot(i, players.size())) > 0.01) {
                lineUp(server);
                return;
            }
        }
    }

    private static void sync(MinecraftServer server) {
        watchable = runIsOn();
        List<ServerPlayer> players = lineup(server);
        List<LobbyPayload.Member> members = new ArrayList<>();
        for (ServerPlayer player : players) members.add(new LobbyPayload.Member(player.getUUID(), player.getGameProfile().getName(), Loadouts.get(player).id(), isHost(player)));
        LobbyPayload.Go others = !open(server) ? LobbyPayload.Go.WAIT : watchable ? LobbyPayload.Go.WATCH : LobbyPayload.Go.PLAY;
        for (ServerPlayer player : players) KcNetwork.sendToPlayer(player, new LobbyPayload(members, isHost(player) ? LobbyPayload.Go.PLAY : others));
    }
}
