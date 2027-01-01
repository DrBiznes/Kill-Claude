package com.killclaude.watch;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.lobby.Lobby;
import com.killclaude.rooms.content.hub.HubGate;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.run.Run;
import com.killclaude.run.RunManager;
import com.killclaude.world.ArenaSession;
import com.killclaude.world.hub.Hub;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Who watches instead of playing. A watcher is a spectator in the run's world who is not in {@link Run#party}, so whatever asks the
 * party doesn't count them. A ghost is a spectator too: {@link Run#has} tells the two apart, never the game mode.
 *
 * <p>What they had in the hub waits in the same stash as a player's, so every way out of a run gives it back. Server thread only.
 */
public final class Watchers {
    private Watchers() {}

    private static final int EVERY = 10;
    /** After a login, for it to put them in their place first. As long as {@code Run.comeBack} waits. */
    private static final int SETTLED = 20;
    /** Further than this from everybody who plays, they are taken back to them. */
    private static final double LEASH = 48;

    /** Those who chose it. It holds until they choose again or the server stops, also through a lost connection. */
    private static final Set<UUID> CHOSE = new HashSet<>();
    /** Those who came in the middle of a run: they watch this one and play the next. */
    private static final Set<UUID> LATE = new HashSet<>();
    /** To be taken to the run that is on. */
    private static final Set<UUID> WAITING = new LinkedHashSet<>();
    /** In the run's world now. */
    private static final Set<UUID> WATCHING = new LinkedHashSet<>();

    public static void init() {
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) cameIn(player);
        });
        // Their stash is given back by whoever does that for players.
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            UUID id = event.getEntity().getUUID();
            WATCHING.remove(id);
            WAITING.remove(id);
            LATE.remove(id);
        });
        bus.addListener((ServerTickEvent.Post event) -> {
            if (event.getServer().getTickCount() % EVERY == 0) tick(event.getServer());
        });
        bus.addListener((ServerStoppedEvent event) -> {
            for (Set<UUID> all : List.of(CHOSE, LATE, WAITING, WATCHING)) all.clear();
        });
        // Before the hub turns off using its furniture.
        bus.addListener(EventPriority.HIGH, Watchers::onUseBlock);
        bus.addListener(Watchers::register);
    }

    // ---- Asked by others ------------------------------------------------------------------------

    /** Doesn't want to play. */
    public static boolean chose(UUID id) {
        return CHOSE.contains(id);
    }

    /** Whether a seat is free for somebody who watches. */
    public static boolean hasRoom(MinecraftServer server) {
        return !limited(server) || players(server) < Lobby.MAX_PARTY;
    }

    /** Is in the run's world, watching. */
    public static boolean isWatching(ServerPlayer player) {
        return WATCHING.contains(player.getUUID());
    }

    /** Of these, the ones a run can start with. */
    public static List<ServerPlayer> playing(Collection<ServerPlayer> players) {
        return players.stream().filter(p -> !chose(p.getUUID())).toList();
    }

    /** Everyone watching the run that is on. */
    public static List<ServerPlayer> of(MinecraftServer server) {
        return WATCHING.stream().map(id -> server.getPlayerList().getPlayer(id)).filter(java.util.Objects::nonNull).toList();
    }

    /** Who in the party a watcher is with: whose eyes they look through, or the nearest who is up, or the nearest ghost. */
    public static @Nullable ServerPlayer guide(Run run, ServerPlayer watcher) {
        if (watcher.getCamera() instanceof ServerPlayer seen && seen != watcher && run.has(seen)) return seen;
        boolean there = watcher.level().dimension() == KcIds.RUN;
        return run.party().stream().min(Comparator.<ServerPlayer, Boolean>comparing(ServerPlayer::isSpectator)
                .thenComparing(p -> there ? p.distanceToSqr(watcher) : 0)).orElse(null);
    }

    // ---- Choosing -------------------------------------------------------------------------------

    /** The bench by the gate. */
    public static void toggle(ServerPlayer player) {
        choose(player, !chose(player.getUUID()));
    }

    public static void choose(ServerPlayer player, boolean watch) {
        UUID id = player.getUUID();
        Run run = RunManager.current();
        if (run != null && run.has(player)) {
            player.sendSystemMessage(Component.translatable("killclaude.watch.playing"));
            return;
        }
        if (watch) {
            boolean fresh = CHOSE.add(id);
            // Asked again, it is about the run that is on.
            if (run != null && !isWatching(player)) WAITING.add(id);
            player.sendSystemMessage(Component.translatable(run != null ? "killclaude.watch.on.now" : "killclaude.watch.on", Component.keybind("key.use")).withStyle(ChatFormatting.GOLD));
            if (fresh) tellOthers(player, "killclaude.watch.said.on");
        } else {
            if (!CHOSE.contains(id)) return;
            if (!hasRoom(player.server)) {
                player.sendSystemMessage(Component.translatable("killclaude.watch.full"));
                return;
            }
            CHOSE.remove(id);
            WAITING.remove(id);
            // Whoever dropped out of the run and only watched since then is let back in by the run itself.
            boolean later = run != null && !run.away().contains(id) || run == null && RunManager.busy() && !RunManager.held();
            player.sendSystemMessage(Component.translatable(later ? "killclaude.watch.off.now" : "killclaude.watch.off").withStyle(ChatFormatting.GOLD));
            tellOthers(player, "killclaude.watch.said.off");
        }
        player.playNotifySound(SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5f, watch ? 0.8f : 1.2f);
    }

    private static void tellOthers(ServerPlayer player, String key) {
        for (ServerPlayer other : player.server.getPlayerList().getPlayers()) {
            if (other != player) other.sendSystemMessage(Component.translatable(key, player.getDisplayName()).withStyle(ChatFormatting.GRAY));
        }
    }

    private static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        HubLayout hub = HubLayout.of(event.getLevel());
        if (hub == null || !hub.world(HubGate.BENCH).isInside(event.getPos())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (event.getHand() == InteractionHand.MAIN_HAND && event.getEntity() instanceof ServerPlayer player) toggle(player);
    }

    private static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("killclaude").then(Commands.literal("watch")
                .then(Commands.literal("on").executes(ctx -> {
                    choose(ctx.getSource().getPlayerOrException(), true);
                    return 1;
                }))
                .then(Commands.literal("off").executes(ctx -> {
                    choose(ctx.getSource().getPlayerOrException(), false);
                    return 1;
                }))
                .then(Commands.literal("leave").executes(ctx -> {
                    if (leave(ctx.getSource().getPlayerOrException())) return 1;
                    ctx.getSource().sendFailure(Component.translatable("killclaude.watch.none"));
                    return 0;
                }))));
    }

    // ---- Coming in ------------------------------------------------------------------------------

    private static void cameIn(ServerPlayer player) {
        // Just turned away.
        if (!player.connection.isAcceptingMessages()) return;
        makeRoom(player);
        // While a run is only being built, everybody is still in the hub and can come along.
        if (!RunManager.busy() || RunManager.held()) return;
        LATE.add(player.getUUID());
        WAITING.add(player.getUUID());
    }

    /** Only four can play. A dedicated server has its own limit. */
    private static boolean limited(MinecraftServer server) {
        return !server.isDedicatedServer() && (com.killclaude.world.Home.isHome(server) || com.killclaude.world.Playground.owns(server));
    }

    private static int players(MinecraftServer server) {
        return playing(server.getPlayerList().getPlayers()).size();
    }

    /** A fifth watches. Not somebody the run is waiting for: then it is one of those who came later. */
    private static void makeRoom(ServerPlayer newcomer) {
        MinecraftServer server = newcomer.server;
        if (!limited(server) || players(server) <= Lobby.MAX_PARTY) return;
        Run run = RunManager.current();
        ServerPlayer sits = newcomer;
        if (run != null && run.away().contains(newcomer.getUUID())) {
            sits = playing(server.getPlayerList().getPlayers()).stream().filter(p -> LATE.contains(p.getUUID())).findFirst().orElse(newcomer);
        }
        CHOSE.add(sits.getUUID());
        sits.sendSystemMessage(Component.translatable("killclaude.watch.fifth").withStyle(ChatFormatting.GOLD));
    }

    // ---- With the run ---------------------------------------------------------------------------

    /**
     * A run or its next layer has begun, with its party in it.
     *
     * @param crossing the next layer: whoever went back to the hub before stays there
     */
    public static void began(MinecraftServer server, Run run, boolean crossing) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID id = player.getUUID();
            if (run.has(player)) {
                WAITING.remove(id);
                LATE.remove(id);
            } else if (isWatching(player)) {
                follow(run, player);
                run.title(player, run.world().title(), run.world().subtitle());
            } else if (LATE.contains(id) || chose(id) && !crossing) {
                WAITING.add(id);
            }
        }
    }

    /**
     * The run is over, or it is put away to be opened again.
     *
     * @param again it goes on at once from its save, and whoever watched it comes along again
     */
    public static void over(MinecraftServer server, boolean again) {
        List<ServerPlayer> all = of(server);
        WATCHING.clear();
        if (!again) {
            LATE.clear();
            WAITING.clear();
        }
        for (ServerPlayer player : all) {
            if (again) LATE.add(player.getUUID());
            ArenaSession.leave(player);
        }
    }

    /** Back to the hub while the run goes on. They stay there until they click the bench. */
    public static boolean leave(ServerPlayer player) {
        if (!WATCHING.remove(player.getUUID())) return false;
        LATE.remove(player.getUUID());
        ArenaSession.leave(player);
        return true;
    }

    private static void tick(MinecraftServer server) {
        Run run = RunManager.current();
        if (run == null) return;
        for (ServerPlayer player : of(server)) {
            // An operator or the spectators' own menu took them somewhere else.
            if (player.level().dimension() != KcIds.RUN) {
                leave(player);
                continue;
            }
            if (!player.isSpectator()) player.setGameMode(GameType.SPECTATOR);
            follow(run, player);
        }
        if (run.outcome() != null) return;
        for (UUID id : List.copyOf(WAITING)) {
            ServerPlayer player = server.getPlayerList().getPlayer(id);
            if (player == null || player.tickCount < SETTLED || !player.isAlive() || Lobby.waiting(player)) continue;
            // Lost the connection and is on the way back in, to play.
            if (!chose(id) && (run.away().contains(id) || RunManager.expects(id))) continue;
            if (run.has(player)) {
                WAITING.remove(id);
                LATE.remove(id);
            } else if (enter(run, player)) WAITING.remove(id);
        }
    }

    private static boolean enter(Run run, ServerPlayer player) {
        ServerPlayer guide = guide(run, player);
        if (guide == null) return false;
        Vec3 at = above(guide);
        if (ArenaSession.enter(player, List.of(), guide.serverLevel(), at, guide.getYRot()) != ArenaSession.EnterResult.ENTERED) return false;
        player.setGameMode(GameType.SPECTATOR);
        WATCHING.add(player.getUUID());
        run.title(player, Component.translatable("killclaude.watch.title"), LATE.contains(player.getUUID()) && !chose(player.getUUID()) ? Component.translatable("killclaude.watch.title.late") : run.world().title());
        player.sendSystemMessage(Component.translatable("killclaude.watch.how", Component.keybind("key.use"), Component.keybind("key.sneak")).append(Component.translatable("killclaude.watch.back")
                .withStyle(style -> style.withColor(ChatFormatting.GOLD).withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/killclaude watch leave")))));
        run.party().forEach(p -> p.sendSystemMessage(Component.translatable("killclaude.watch.came", player.getDisplayName()).withStyle(ChatFormatting.GRAY)));
        KillClaude.LOGGER.info("[watch] {} watches the run", player.getScoreboardName());
        return true;
    }

    private static void follow(Run run, ServerPlayer watcher) {
        ServerPlayer guide = guide(run, watcher);
        if (guide == null || guide.position().closerThan(watcher.position(), LEASH)) return;
        Vec3 at = above(guide);
        // Lets go of whoever they looked through, who is gone then.
        watcher.setCamera(watcher);
        watcher.teleportTo(guide.serverLevel(), at.x, at.y, at.z, Set.of(), guide.getYRot(), watcher.getXRot());
    }

    /** A little above them, so that nobody starts inside somebody's head. */
    private static Vec3 above(ServerPlayer guide) {
        return guide.position().add(0, 1.2, 0);
    }
}
