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
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The server's side of the lobby (docs/LOBBY.md): who picks at the hub's way in, where they stand, and letting them
 * go: first whoever hosts, then each of the others when they like. Who has one of the four seats stands in the row; whoever
 * watches gets the same screen without a place in it, and can take a seat there ({@link Watchers}). Server thread only.
 */
public final class Lobby {
    private Lobby() {}

    /** The levels are built for up to four: so many seats. Whoever comes after that watches ({@link Watchers}). */
    public static final int MAX_PARTY = 4;

    /** Seats and watchers together: what Minecraft lets into an opened world, and enough for four against four. */
    public static final int MAX_PEOPLE = 8;

    /** In the order they arrived. */
    private static final Set<UUID> LINEUP = new LinkedHashSet<>();
    /** Which place in the row each has. They keep it, so nobody moves when somebody comes or goes. */
    private static final Map<UUID, Integer> PLACES = new HashMap<>();
    /** What the screens were told last, to tell them again when it is no longer so. */
    private static Object told;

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
            // Seats change here, at the bench, by command and as people come and go.
            if (seat(event.getServer())) lineUp(event.getServer());
            holdStill(event.getServer());
            if (!state(event.getServer()).equals(told)) sync(event.getServer());
        });
        bus.addListener((LivingIncomingDamageEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && LINEUP.contains(player.getUUID())) event.setCanceled(true);
        });
        bus.addListener((ServerStoppedEvent event) -> {
            LINEUP.clear();
            PLACES.clear();
        });
    }

    /** Still picking, with the menu's song in their ears. */
    public static boolean waiting(ServerPlayer player) {
        return LINEUP.contains(player.getUUID());
    }

    private static boolean arrive(ServerPlayer player) {
        if (!player.connection.isAcceptingMessages()) return true;  // just turned away
        if (!Hub.enter(player)) return false;
        LINEUP.add(player.getUUID());
        seat(player.server);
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
            case SIT, WATCH -> {
                ServerPlayer whom = player.server.getPlayerList().getPlayer(payload.who());
                // Your own seat is yours to choose; somebody else's only for whoever hosts.
                if (whom == null || whom != player && !isHost(player)) return;
                Watchers.choose(whom, payload.action() == LobbyActionPayload.Action.WATCH);
                if (seat(player.server)) lineUp(player.server);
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
        boolean placed = PLACES.remove(player.getUUID()) != null;
        if (host) Home.setDoor(Home.Door.HUB);
        // Whoever watches had no place in the row, and sets off from its middle.
        Vec3 from = placed ? player.position() : LobbyStage.spot(LobbyStage.ALONE);
        player.teleportTo(player.serverLevel(), from.x, from.y, from.z, Set.of(), LobbyStage.GO_YAW, 0);
        KcNetwork.sendToPlayer(player, LobbyPayload.CLOSED);
        lineUp(player.server);
        sync(player.server);
    }

    private static void remove(ServerPlayer player) {
        if (!LINEUP.remove(player.getUUID())) return;
        PLACES.remove(player.getUUID());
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

    /** Gives a place in the row to whoever has a seat and takes it from whoever watches. True if anybody's changed. */
    private static boolean seat(MinecraftServer server) {
        boolean changed = false;
        for (ServerPlayer player : lineup(server)) {
            UUID id = player.getUUID();
            if (Watchers.chose(id)) changed |= PLACES.remove(id) != null;
            else if (!PLACES.containsKey(id)) {
                PLACES.put(id, freePlace());
                changed = true;
            }
        }
        return changed;
    }

    /** Those in the row. */
    private static List<ServerPlayer> seated(MinecraftServer server) {
        return lineup(server).stream().filter(p -> PLACES.containsKey(p.getUUID())).toList();
    }

    /** The first place nobody has, from the middle outwards. A fifth would stand beside the row. */
    private static int freePlace() {
        for (int n = 0; n < LobbyStage.PLACES; n++) if (!PLACES.containsValue(LobbyStage.order(n))) return LobbyStage.order(n);
        return PLACES.size();
    }

    /** Whoever plays alone, in a world that is closed to others, stands in the middle. */
    private static int place(ServerPlayer player) {
        boolean alone = LINEUP.size() == 1 && Home.door() == Home.Door.SOLO && !player.server.isPublished();
        return alone ? LobbyStage.ALONE : PLACES.getOrDefault(player.getUUID(), LobbyStage.ALONE);
    }

    private static void lineUp(MinecraftServer server) {
        // Whoever watches waits behind the camera, in nobody's way: their place in the row may be somebody else's now.
        for (ServerPlayer player : lineup(server)) {
            if (PLACES.containsKey(player.getUUID())) continue;
            Vec3 spot = LobbyStage.BEHIND;
            player.teleportTo(player.serverLevel(), spot.x, spot.y, spot.z, Set.of(), LobbyStage.GO_YAW, 0);
        }
        for (ServerPlayer player : seated(server)) {
            Vec3 spot = LobbyStage.spot(place(player));
            player.teleportTo(player.serverLevel(), spot.x, spot.y, spot.z, Set.of(), LobbyStage.WAIT_YAW, 0);
            // A teleport turns the body only; the head is what the others are shown.
            player.setYHeadRot(LobbyStage.WAIT_YAW);
        }
    }

    /** The client keeps its own player still; this catches pushes and anything else that moves or turns one, such as what a game sends while it joins. */
    private static void holdStill(MinecraftServer server) {
        for (ServerPlayer player : seated(server)) {
            if (player.position().distanceToSqr(LobbyStage.spot(place(player))) > 0.01 || Mth.degreesDifferenceAbs(player.getYRot(), LobbyStage.WAIT_YAW) > 1) {
                lineUp(server);
                sync(server);
                return;
            }
        }
    }

    private static List<LobbyPayload.Person> everyone(MinecraftServer server) {
        return server.getPlayerList().getPlayers().stream()
                .map(p -> new LobbyPayload.Person(p.getUUID(), p.getGameProfile().getName(), !Watchers.chose(p.getUUID()), isHost(p))).toList();
    }

    /** What the screens show that can change without anybody pressing a button on them. */
    private static Object state(MinecraftServer server) {
        return List.of(everyone(server), runIsOn(), open(server));
    }

    private static void sync(MinecraftServer server) {
        told = state(server);
        List<LobbyPayload.Member> members = new ArrayList<>();
        for (ServerPlayer player : seated(server)) members.add(new LobbyPayload.Member(player.getUUID(), player.getGameProfile().getName(), Loadouts.get(player).id(), isHost(player), place(player)));
        List<LobbyPayload.Person> everyone = everyone(server);
        LobbyPayload.Go others = !open(server) ? LobbyPayload.Go.WAIT : runIsOn() ? LobbyPayload.Go.WATCH : LobbyPayload.Go.PLAY;
        for (ServerPlayer player : lineup(server)) KcNetwork.sendToPlayer(player, new LobbyPayload(members, everyone, isHost(player) ? LobbyPayload.Go.PLAY : others));
    }
}
