package com.killclaude.lobby;

import com.killclaude.KcIds;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.LobbyActionPayload;
import com.killclaude.net.LobbyPayload;
import com.killclaude.run.kits.Loadouts;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.world.ArenaSession;
import com.killclaude.world.Home;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * The server's side of the lobby (docs/LOBBY.md): who is in the lineup, where they stand, who is ready, and
 * leaving for the hub. Server thread only.
 */
public final class Lobby {
    private Lobby() {}

    /** The levels are built for up to four (docs/FIRST_PLAYABLE.md). */
    public static final int MAX_PARTY = 4;

    /** In the order they arrived. */
    private static final Set<UUID> LINEUP = new LinkedHashSet<>();
    private static final Set<UUID> READY = new HashSet<>();
    private static WeakReference<MinecraftServer> built = new WeakReference<>(null);

    public static void init() {
        Home.onArrive(Home.Door.LOBBY, Lobby::arrive);
        KcNetwork.onLobbyAction = Lobby::act;
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener(EventPriority.HIGHEST, Lobby::onLoggedIn);
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) remove(player);
        });
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> {
            if (event.getFrom() == KcIds.LOBBY && event.getEntity() instanceof ServerPlayer player) remove(player);
        });
        bus.addListener((ServerTickEvent.Post event) -> holdStill(event.getServer()));
        bus.addListener((LivingIncomingDamageEvent event) -> {
            if (event.getEntity() instanceof Player player && player.level().dimension() == KcIds.LOBBY) event.setCanceled(true);
        });
        bus.addListener((ServerStoppedEvent event) -> {
            LINEUP.clear();
            READY.clear();
        });
    }

    /** A fifth player is turned away wherever the party is. Only for games hosted by a player: a dedicated server has its own limit. */
    private static void onLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.server.isDedicatedServer() || player.server.getPlayerCount() <= MAX_PARTY || !Home.isHome(player.server)) return;
        player.connection.disconnect(Component.translatable("killclaude.lobby.full", MAX_PARTY));
    }

    private static boolean arrive(ServerPlayer player) {
        if (!player.connection.isAcceptingMessages()) return true;  // just turned away
        ServerLevel level = player.server.getLevel(KcIds.LOBBY);
        if (level == null) return false;
        if (built.get() != player.server) {
            LobbyStage.build(level);
            built = new WeakReference<>(player.server);
        }
        LINEUP.add(player.getUUID());
        player.stopRiding();
        player.setGameMode(GameType.ADVENTURE);
        lineUp(player.server);
        if (player.level() != level) {
            remove(player);
            return false;
        }
        showSet(player);
        sync(player.server);
        return true;
    }

    private static void act(LobbyActionPayload payload, ServerPlayer player) {
        if (!LINEUP.contains(player.getUUID())) return;
        switch (payload.action()) {
            case CHOOSE -> {
                StartingSet set = StartingSet.byId(payload.set());
                if (set == null) return;
                Loadouts.choose(player, set);
                showSet(player);
            }
            case READY -> READY.add(player.getUUID());
            case NOT_READY -> READY.remove(player.getUUID());
            case START -> {
                if (!isHost(player) || !canStart(player.server)) return;
                leaveForHub(player.server);
                return;
            }
        }
        sync(player.server);
    }

    /** The set's items in hand, so the lineup shows who plays what. */
    private static void showSet(ServerPlayer player) {
        player.containerMenu.setCarried(ItemStack.EMPTY);
        player.getInventory().clearContent();
        ArenaSession.giveKit(player, Loadouts.get(player).startingItems());
    }

    private static void leaveForHub(MinecraftServer server) {
        // From here on, friends who join late go straight to the hub.
        Home.setDoor(Home.Door.HUB);
        for (ServerPlayer player : lineup(server)) {
            remove(player);
            Home.toHub(player);
        }
    }

    private static void remove(ServerPlayer player) {
        READY.remove(player.getUUID());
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

    /** The host starts when they like; everyone else must be ready. */
    private static boolean canStart(MinecraftServer server) {
        return lineup(server).stream().allMatch(player -> isHost(player) || READY.contains(player.getUUID()));
    }

    private static void lineUp(MinecraftServer server) {
        ServerLevel level = server.getLevel(KcIds.LOBBY);
        if (level == null) return;
        List<ServerPlayer> players = lineup(server);
        for (int i = 0; i < players.size(); i++) {
            Vec3 spot = LobbyStage.spot(i, players.size());
            players.get(i).teleportTo(level, spot.x, spot.y, spot.z, Set.of(), LobbyStage.PLAYER_YAW, 0);
        }
    }

    /** The client keeps its own player still; this catches pushes and anything else that moves one. */
    private static void holdStill(MinecraftServer server) {
        if (LINEUP.isEmpty()) return;
        List<ServerPlayer> players = lineup(server);
        for (int i = 0; i < players.size(); i++) {
            if (players.get(i).position().distanceToSqr(LobbyStage.spot(i, players.size())) > 0.01) {
                lineUp(server);
                return;
            }
        }
    }

    private static void sync(MinecraftServer server) {
        List<ServerPlayer> players = lineup(server);
        List<LobbyPayload.Member> members = new ArrayList<>();
        for (ServerPlayer player : players) {
            members.add(new LobbyPayload.Member(player.getUUID(), player.getGameProfile().getName(), Loadouts.get(player).id(),
                    isHost(player), READY.contains(player.getUUID())));
        }
        LobbyPayload payload = new LobbyPayload(members);
        for (ServerPlayer player : players) KcNetwork.sendToPlayer(player, payload);
    }
}
