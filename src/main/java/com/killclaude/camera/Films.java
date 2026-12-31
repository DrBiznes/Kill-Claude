package com.killclaude.camera;

import com.killclaude.enemy.EnemyEntities;
import com.killclaude.enemy.boss.BossEntity;
import com.killclaude.enemy.boss.KeeperEntity;
import com.killclaude.net.FilmPayload;
import com.killclaude.net.FilmPayload.Kind;
import com.killclaude.net.FilmSeenPayload;
import com.killclaude.net.KcNetwork;
import com.killclaude.rooms.level.Site;
import com.killclaude.world.miniature.MiniWorld;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/** The server's side of the camera: it only says what happens, each client films it (docs/CAMERA.md §4). */
public final class Films {
    private Films() {}

    /** Farther off than this, a player isn't at the fight. */
    private static final double BOSS_RANGE = 64;

    /** Who was shown a boss coming in, and which. Nothing hurts them until it is up. */
    private static final Map<UUID, BossEntity> WATCHING = new ConcurrentHashMap<>();

    /**
     * Between two layers: the first of a party begins to come apart after {@link #START_TICKS}, the others {@link #APART_TICKS} after one
     * another. One takes {@link #DISSOLVE_TICKS} to come apart from the top down, a cube {@link #FLIGHT_TICKS} to fly into the model. The
     * screen is shut {@link #CLOSE_TICKS} after the last cube of the last of them is in, and then the party is moved.
     */
    public static final int START_TICKS = 18, APART_TICKS = 4, DISSOLVE_TICKS = 16, FLIGHT_TICKS = 14, CLOSE_TICKS = 14;
    /** Nothing hurts them until they have looked around on the other side. */
    public static final int LANDING_TICKS = 60;

    /** Who is between two layers, and until which tick of the server. */
    private static final Map<UUID, Integer> CROSSING = new ConcurrentHashMap<>();
    /** The playground's crossings that have not landed yet. */
    private static final Map<UUID, Tryout> TRYOUTS = new ConcurrentHashMap<>();
    /** Which world the playground shows next: each in turn, and then one that has no model. */
    private static int nextShown;

    /** @param keeper brought for it, or null where there was no room for them */
    private record Tryout(Ceremony ceremony, @Nullable KeeperEntity keeper, ServerLevel level) {
        void end() {
            ceremony.end();
            if (keeper != null) keeper.discard();
        }
    }

    public static void init() {
        KcNetwork.onFilmSeen = (payload, player) -> seen(player, payload);
        NeoForge.EVENT_BUS.addListener((LivingIncomingDamageEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && (shielded(player) || crossing(player))) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            WATCHING.remove(event.getEntity().getUUID());
            CROSSING.remove(event.getEntity().getUUID());
            Tryout tryout = TRYOUTS.remove(event.getEntity().getUUID());
            if (tryout != null) tryout.end();
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> {
            TRYOUTS.values().forEach(Tryout::end);
            TRYOUTS.clear();
        });
        // The next server of this game counts its ticks from the start.
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            WATCHING.clear();
            CROSSING.clear();
        });
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            if (TRYOUTS.isEmpty()) return;
            for (UUID id : List.copyOf(TRYOUTS.keySet())) {
                Tryout tryout = TRYOUTS.get(id);
                ServerPlayer player = event.getServer().getPlayerList().getPlayer(id);
                boolean here = player != null && player.isAlive() && player.level() == tryout.level;
                if (here && !tryout.ceremony.tick(List.of(player), List.of())) continue;
                TRYOUTS.remove(id);
                tryout.end();
                if (here) land(List.of(player), List.of());
            }
        });
    }

    /**
     * The party leaves a layer for the next (docs/CAMERA.md §4d): one after the other they come apart and stream into the world that is shown,
     * and their screens close. Take them away when the ticks this returns are over, and call {@link #land} once they stand somewhere else.
     * {@link Ceremony} is what calls this, and keeps them from harm.
     *
     * @param watchers see the party go, and stay as they are
     */
    static int leave(Collection<ServerPlayer> party, Collection<ServerPlayer> watchers) {
        List<ServerPlayer> players = List.copyOf(party);
        int all = leaveTicks(players.size());
        for (int i = 0; i < players.size(); i++) {
            ServerPlayer goes = players.get(i);
            toAll(players, watchers, new FilmPayload(Kind.LEAVE, goes.getId(), (START_TICKS + APART_TICKS * i) * 1000 + all));
        }
        return all;
    }

    /** From the film's first tick until a party of so many can be taken away. */
    public static int leaveTicks(int players) {
        return START_TICKS + APART_TICKS * Math.max(0, players - 1) + DISSOLVE_TICKS + FLIGHT_TICKS + CLOSE_TICKS;
    }

    private static void toAll(Collection<ServerPlayer> party, Collection<ServerPlayer> watchers, FilmPayload payload) {
        for (Collection<ServerPlayer> some : List.of(party, watchers)) {
            for (ServerPlayer sees : some) if (sees.connection != null && sees.connection.hasChannel(payload)) KcNetwork.sendToPlayer(sees, payload);
        }
    }

    /**
     * Nothing hurts these players in this tick and the next ones. Called every tick from the second answer to the Keeper on, so that it ends
     * by itself whichever way the crossing is called off.
     */
    public static void guard(Collection<ServerPlayer> party) {
        for (ServerPlayer player : party) CROSSING.merge(player.getUUID(), player.server.getTickCount() + 2, Math::max);
    }

    /** They stand in the next layer: the screens open, and one after the other they are put together again. */
    public static void land(Collection<ServerPlayer> party, Collection<ServerPlayer> watchers) {
        List<ServerPlayer> players = List.copyOf(party);
        for (int i = 0; i < players.size(); i++) {
            ServerPlayer comes = players.get(i);
            CROSSING.put(comes.getUUID(), comes.server.getTickCount() + LANDING_TICKS);
            toAll(players, watchers, new FilmPayload(Kind.LAND, comes.getId(), i));
        }
    }

    /** Whether this player is on the way from one layer to the next. Nothing may hurt them: they can't move, and then can't see. */
    public static boolean crossing(ServerPlayer player) {
        Integer until = CROSSING.get(player.getUUID());
        if (until == null) return false;
        if (player.server.getTickCount() <= until) return true;
        CROSSING.remove(player.getUUID());
        return false;
    }

    /** For the playground: the whole of it where they stand, away and back. Each time the Keeper shows another world. */
    public static void cross(ServerPlayer player) {
        if (TRYOUTS.containsKey(player.getUUID())) return;
        int worlds = MiniWorld.ALL.size(), now = (nextShown++ + 1) % (worlds + 1);
        cross(player, now == worlds ? "" : MiniWorld.ALL.get(now).id());
    }

    /** @param world as in {@link MiniWorld}. One without a model is shown under its sheet */
    public static void cross(ServerPlayer player, String world) {
        if (TRYOUTS.containsKey(player.getUUID())) return;
        ServerLevel level = player.serverLevel();
        Vec3 ahead = Vec3.directionFromRotation(0, player.getYRot()), right = Vec3.directionFromRotation(0, player.getYRot() + 90);
        KeeperEntity keeper = null;
        for (double far = 4.5; far >= 2.5 && keeper == null; far--) {
            Vec3 at = Ceremony.keeperStands(level, player.position().add(ahead.scale(far)).add(right.scale(1.1)));
            if (at == null) continue;
            keeper = EnemyEntities.KEEPER.get().create(level);
            if (keeper == null) break;
            keeper.world(MiniWorld.ALL.getFirst().id());
            keeper.moveTo(at.x, at.y, at.z, player.getYRot() + 180, 0);
            keeper.setYHeadRot(keeper.getYRot());
            keeper.setYBodyRot(keeper.getYRot());
            keeper.addTag(Site.RUN_TAG);
            // From the first tick, so that they are never saved.
            keeper.show(player.position());
            level.addFreshEntity(keeper);
        }
        TRYOUTS.put(player.getUUID(), new Tryout(new Ceremony(level, world, keeper), keeper, level));
    }

    /**
     * A boss comes in. It waits out of sight while the film leaves the players, gets up, and stands for its name (docs/CAMERA.md §4a).
     * Whoever is too far off or only watching gets its name the plain way.
     */
    public static void bossEnters(BossEntity boss, Collection<ServerPlayer> players) {
        Intro intro = Intro.of(boss);
        // The pictures are shot from the players' side, so that is the way it looks.
        boss.facePartyFor(players.stream().filter(p -> !p.isSpectator() && p.position().closerThan(boss.position(), BOSS_RANGE)).toList());
        List<UUID> watchers = new ArrayList<>();
        for (ServerPlayer player : players) {
            FilmPayload film = new FilmPayload(Kind.BOSS, boss.getId(), intro.ticks());
            if (!player.isSpectator() && player.position().closerThan(boss.position(), BOSS_RANGE) && player.connection != null && player.connection.hasChannel(film)) {
                watchers.add(player.getUUID());
                WATCHING.put(player.getUUID(), boss);
                KcNetwork.sendToPlayer(player, film);
            } else if (player.connection != null) {
                player.connection.send(new ClientboundSetTitlesAnimationPacket(8, 45, 15));
                player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("killclaude.boss." + boss.getType().builtInRegistryHolder().key().location().getPath() + ".sub")));
                player.connection.send(new ClientboundSetTitleTextPacket(boss.getType().getDescription()));
            }
        }
        boss.film(intro.lead(), intro.hold(), watchers);
    }

    /** Whether a boss is coming in before this player's eyes. Then nothing may hurt them: they can't move. */
    public static boolean shielded(ServerPlayer player) {
        BossEntity boss = WATCHING.get(player.getUUID());
        if (boss == null) return false;
        if (!boss.isRemoved() && boss.entering() && boss.level() == player.level()) return true;
        WATCHING.remove(player.getUUID());
        return false;
    }

    /**
     * Something that is no boss comes in with a boss's film: a game's machine during its countdown. Nothing waits for the film,
     * so nobody is shielded and everybody skips it for themselves.
     */
    public static void enters(Entity filmed, Collection<ServerPlayer> players) {
        if (!(filmed instanceof Filmed film)) return;
        FilmPayload payload = new FilmPayload(Kind.BOSS, filmed.getId(), Intro.of(film).ticks());
        for (ServerPlayer player : players) if (!player.isSpectator() && player.connection != null && player.connection.hasChannel(payload)) KcNetwork.sendToPlayer(player, payload);
    }

    private static void seen(ServerPlayer player, FilmSeenPayload payload) {
        Entity filmed = player.level().getEntity(payload.entity());
        if (payload.skip() && filmed instanceof Filmed && !(filmed instanceof BossEntity)) KcNetwork.sendToPlayer(player, new FilmPayload(Kind.SKIP, payload.entity(), 0));
        if (!(filmed instanceof BossEntity boss)) return;
        if (payload.skip()) boss.votes(player.getUUID());
        else boss.seen(player.getUUID());
        // Everybody who still watches reads how many want it skipped. The boss ends it on its next tick if that is all of them.
        tell(boss, new FilmPayload(Kind.VOTES, boss.getId(), boss.votes() * 100 + boss.watchers().size()));
    }

    /** Everybody who watches this boss come in wants it skipped: it is, for all of them at once (docs/CAMERA.md §4a). */
    public static void skip(BossEntity boss) {
        tell(boss, new FilmPayload(Kind.SKIP, boss.getId(), 0));
    }

    private static void tell(BossEntity boss, FilmPayload payload) {
        for (UUID id : boss.watchers()) if (boss.level().getPlayerByUUID(id) instanceof ServerPlayer watcher) KcNetwork.sendToPlayer(watcher, payload);
    }

    /** @param strength 0 to 1. Big hits of bosses shake by themselves, from their sound ({@code camera.client.Shake}) */
    public static void shake(ServerPlayer player, float strength) {
        KcNetwork.sendToPlayer(player, new FilmPayload(Kind.SHAKE, 0, Math.round(strength * 100)));
    }

    /** The room they are in has gone over by so much: send it right before a teleport into a copy of it that lies on another side. Built for The Wreck, which left with The Cache; no branch uses it now. */
    public static void roll(ServerPlayer player, int degrees, int ticks) {
        KcNetwork.sendToPlayer(player, new FilmPayload(Kind.ROLL, ticks, degrees));
    }

    /** The places near this player that are seen from the side, in place of any sent before. An empty list ends it. */
    public static void sideViews(ServerPlayer player, java.util.List<SideZone> zones) {
        KcNetwork.sendToPlayer(player, new com.killclaude.net.SideViewPayload(zones));
    }

    /** For the playground: the view from behind stands this many blocks farther off, or nearer. */
    public static void distance(ServerPlayer player, float blocks) {
        KcNetwork.sendToPlayer(player, new FilmPayload(Kind.DISTANCE, 0, Math.round(blocks * 10)));
    }

    /** For the playground: the view over the shoulder, and films that belong to other places, around wherever the player stands. */
    public static void play(ServerPlayer player, Kind kind) {
        KcNetwork.sendToPlayer(player, new FilmPayload(kind, 0, 0));
    }
}
