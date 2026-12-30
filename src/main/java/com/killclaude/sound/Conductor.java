package com.killclaude.sound;

import com.killclaude.KillClaude;
import com.killclaude.layout.Wings;
import com.killclaude.lobby.Lobby;
import com.killclaude.net.KcNetwork;
import com.killclaude.rooms.level.LiveSite;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.killclaude.run.RunManager;
import com.killclaude.sound.MusicPayload.Focus;
import com.killclaude.watch.Watchers;
import com.killclaude.world.Playground;
import com.killclaude.world.hub.Hub;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/** Decides what everybody should hear (docs/SOUND.md §3), from where they are and what is going on there. Server thread only. */
public final class Conductor {
    private Conductor() {}

    private static final int EVERY = 5, SECOND = 20, MINUTE = 60 * SECOND;
    /** How long after a boss the silence counts as cut and not faded. */
    private static final int CUT = 2 * SECOND;
    /** The pulse calms down one level at a time, this far apart. */
    private static final int CALMER = 3 * SECOND;

    private static int serials;
    private static final Map<UUID, MusicPayload> SENT = new HashMap<>();
    /** The hubs and the playground, by dimension. */
    private static final Map<ResourceKey<Level>, Quiet> PLACES = new HashMap<>();
    private static @Nullable Score score;

    static int serial() {
        return ++serials;
    }

    static void init(IEventBus bus) {
        RunEvents.listen(Conductor::heard);
        bus.addListener((ServerTickEvent.Post event) -> {
            if (event.getServer().getTickCount() % EVERY == 0) tick(event.getServer());
        });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> SENT.remove(event.getEntity().getUUID()));
        // The client forgets everything when it changes level.
        bus.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> SENT.remove(event.getEntity().getUUID()));
        bus.addListener((PlayerEvent.PlayerRespawnEvent event) -> SENT.remove(event.getEntity().getUUID()));
        bus.addListener((ServerStoppedEvent event) -> {
            SENT.clear();
            PLACES.clear();
            score = null;
            WALKED.clear();
            Demo.off();
        });
    }

    // ---- A run ----------------------------------------------------------------------------------

    /** @param until the run's tick its song stops at */
    private record Ride(String branch, MusicPayload hears, long until) {}

    /** How long a ride's song goes on after the ride, so that a fall doesn't start it again. */
    private static final int AFTER_RIDE = 6 * SECOND;

    private record Fight(String place, String id, int serial, @Nullable Track boss) {}

    /** What a run sounds like at the moment. None of it is saved: a run that is opened again starts with quiet. */
    private static final class Score {
        final Run run;
        final Quiet calm;
        final List<Fight> fights = new ArrayList<>();
        /** Ticks left of a boss's cut, by place. */
        final Map<String, Integer> cut = new HashMap<>();
        int pulse, sinceCalmer;
        /** Asked for by whoever runs this part of the way, for everybody. It comes before all other music. */
        @Nullable MusicPayload cue;
        /** Who is on a sled, and hears its song. */
        final Map<UUID, Ride> rides = new HashMap<>();

        Score(Run run) {
            this.run = run;
            calm = new Quiet(() -> Tracks.world(run.map()).calm().songs(), 25 * SECOND, 2 * MINUTE, 4 * MINUTE);
        }
    }

    private static Score of(Run run) {
        if (score == null || score.run != run) score = new Score(run);
        return score;
    }

    /**
     * A part of the way with a song of its own, until the next one or the end of the run.
     *
     * @param moment one of {@link Tracks#ending}, or empty: then the music breaks off and it stays silent
     * @param focus  see {@link Focus}. A boss fight decides that itself
     */
    public static void cue(Run run, String moment, Focus focus) {
        Tracks.Moment what = Tracks.ending(moment);
        of(run).cue = (what == null ? new MusicPayload(0, "", false, false, true, 0, -1) : new MusicPayload(serial(), what.first().id(), true, false, false, -1, -1)).with(focus);
    }

    /** Tell it on every tick of a ride: the branch's song plays from the start of it, the same for everybody who is on the way. */
    public static void riding(Run run, String branch, List<ServerPlayer> crew) {
        if (crew.isEmpty()) return;
        Score s = of(run);
        long until = crew.getFirst().serverLevel().getGameTime() + AFTER_RIDE;
        MusicPayload hears = s.rides.values().stream().filter(r -> r.branch.equals(branch)).findFirst().map(Ride::hears)
                .orElseGet(() -> new MusicPayload(serial(), Tracks.boss(run.map(), branch, "").id(), true, false, false, -1, -1));
        for (ServerPlayer player : crew) s.rides.put(player.getUUID(), new Ride(branch, hears, until));
    }

    /** How long a game's song goes on after its bell. */
    private static final int AFTER_GAME = SECOND;

    /**
     * A game with a clock and no boss, such as a race or a shooting gallery. Tell it on every tick from the countdown to the bell:
     * the branch's song plays for those who are in it, and leaves when the calls stop.
     */
    public static void game(Run run, String branch, List<ServerPlayer> crew) {
        riding(run, branch, crew);
        long until = crew.isEmpty() ? 0 : crew.getFirst().serverLevel().getGameTime() + AFTER_GAME;
        for (ServerPlayer player : crew) of(run).rides.computeIfPresent(player.getUUID(), (id, ride) -> new Ride(ride.branch, ride.hears, until));
    }

    private static void heard(Run run, RunEvent event) {
        switch (event) {
            case RunEvent.FightBegan f -> of(run).fights.add(new Fight(f.place(), f.fight(), serial(), f.boss() ? Tracks.boss(run.map(), f.place(), f.fight()) : null));
            case RunEvent.FightOver f -> {
                Score s = of(run);
                s.fights.removeIf(fight -> fight.place().equals(f.place()) && fight.id().equals(f.fight()));
                if (f.boss() && f.won()) s.cut.put(f.place(), CUT);
            }
            case RunEvent.WoolPlaced wool -> {
                // The moment belongs to the victory piece, and a while after it to the place.
                of(run).calm.stop();
                victory(run, wool.count());
            }
            case RunEvent.Over over -> {
                Score s = of(run);
                s.fights.clear();
                s.rides.clear();
                s.calm.stop();
                s.cue = null;
            }
            default -> {}
        }
    }

    /** For everybody who can see the monument. */
    private static void victory(Run run, int count) {
        List<ServerPlayer> there = run.party().stream().filter(player -> run.placeOf(player).equals(run.map())).toList();
        VictoryPayload piece = new VictoryPayload(count);
        there.forEach(player -> KcNetwork.sendToPlayer(player, piece));
        for (ServerPlayer player : run.party()) {
            for (ServerPlayer watcher : Watchers.of(player.server)) if (Watchers.guide(run, watcher) == player && there.contains(player)) KcNetwork.sendToPlayer(watcher, piece);
        }
    }

    /** The level a place is in: a branch that stands on the map is part of the map's. */
    private static String level(Run run, String place) {
        return Wings.exists(place) && Wings.get(place).building() ? run.map() : place;
    }

    private static void tick(Score s, List<ServerPlayer> party, Map<UUID, MusicPayload> out) {
        Run run = s.run;
        s.cut.replaceAll((place, left) -> left - EVERY);
        s.cut.values().removeIf(left -> left <= 0);
        int wants = (int) Math.clamp(run.pacer().intensity() * 5 - 0.5, 0, 4);
        if (wants >= s.pulse) {
            s.pulse = wants;
            s.sinceCalmer = 0;
        } else if ((s.sinceCalmer += EVERY) >= CALMER) {
            s.pulse--;
            s.sinceCalmer = 0;
        }
        boolean quietPlease = run.outcome() != null || run.finaleBegan();
        Set<UUID> exploring = new HashSet<>();
        Set<UUID> pressed = new HashSet<>();
        if (!party.isEmpty()) s.rides.values().removeIf(ride -> ride.until < party.getFirst().serverLevel().getGameTime());
        for (ServerPlayer player : party) {
            UUID id = player.getUUID();
            String place = run.placeOf(player);
            LiveSite site = run.siteOf(player);
            Set<String> near = site == null ? Set.of() : site.fightsAround(player.position());
            Fight boss = null;
            for (Fight fight : s.fights) {
                boolean here = level(run, fight.place()).equals(level(run, place)) && near.contains(fight.id());
                if (fight.boss() != null && (here || fight.place().equals(place))) boss = fight;
                else if (here) pressed.add(id);
            }
            if (s.cue != null) {
                out.put(id, boss != null ? s.cue.with(Focus.FIGHT) : s.cue);
            } else if (boss != null) {
                pressed.remove(id);
                out.put(id, new MusicPayload(boss.serial(), boss.boss().id(), true, false, false, 0, -1, Focus.FIGHT));
            } else if (s.rides.containsKey(id)) {
                pressed.remove(id);
                out.put(id, s.rides.get(id).hears);
            } else if (!quietPlease && !run.stage() && place.equals(run.map())) {
                exploring.add(id);
            }
        }
        // With a wool in hand no song begins, or it would run into the moment on the monument.
        s.calm.tick(EVERY, exploring, !pressed.isEmpty() && pressed.containsAll(exploring) || s.calm.waiting() && run.carriesWool());
        for (ServerPlayer player : party) {
            UUID id = player.getUUID();
            if (out.containsKey(id)) continue;
            MusicPayload hears = exploring.contains(id) ? s.calm.heardBy(id) : MusicPayload.SILENCE;
            if (s.cut.containsKey(run.placeOf(player)) && hears.track().isEmpty()) hears = new MusicPayload(0, "", false, false, true, 0, -1);
            if (pressed.contains(id)) hears = hears.withPulse(s.pulse).with(Focus.FIGHT);
            else if (!run.placeOf(player).equals(run.map())) hears = hears.with(Focus.INSIDE);
            out.put(id, hears);
        }
    }

    // ---- Everywhere else ------------------------------------------------------------------------

    /** Who is in a game on a map walked without a run, as the playground's Frontier is, and what they hear until when. */
    private static final Map<UUID, Ride> WALKED = new HashMap<>();

    /** As {@link #game}, where there is no run: tell it on every tick from the countdown to the bell. */
    public static void walkGame(List<ServerPlayer> crew, String map, String branch) {
        if (crew.isEmpty()) return;
        long now = crew.getFirst().server.overworld().getGameTime();
        WALKED.values().removeIf(ride -> ride.until < now);
        MusicPayload hears = WALKED.values().stream().filter(ride -> ride.branch.equals(branch)).findFirst().map(Ride::hears)
                .orElseGet(() -> new MusicPayload(serial(), Tracks.boss(map, branch, "").id(), true, false, false, -1, -1));
        for (ServerPlayer player : crew) WALKED.put(player.getUUID(), new Ride(branch, hears, now + AFTER_GAME));
    }

    /** The music of a hub or the playground, or null for any other world: nobody puts a record on in a run. */
    static @Nullable Quiet place(Level level) {
        if (Hub.isHub(level)) return PLACES.computeIfAbsent(level.dimension(), key -> new Quiet(Tracks.HUB::songs, 20 * SECOND, 3 * MINUTE, 6 * MINUTE));
        if (Playground.isPlayground(level)) return PLACES.computeIfAbsent(level.dimension(), key -> new Quiet(Tracks.PLAYGROUND::songs, 3 * SECOND, MINUTE, 2 * MINUTE));
        return null;
    }

    /** Those there whose ears are free. In the lobby the menu's song goes on. */
    static List<UUID> listeners(Level level) {
        return level.players().stream().filter(p -> !(p instanceof ServerPlayer player && Lobby.waiting(player))).map(p -> p.getUUID()).toList();
    }

    private static void tick(MinecraftServer server) {
        Map<UUID, MusicPayload> out = new HashMap<>();
        Run run = RunManager.current();
        if (run == null) score = null;
        else {
            tick(of(run), run.party(), out);
            // Watching, you hear what whoever you are with hears.
            for (ServerPlayer watcher : Watchers.of(server)) {
                ServerPlayer guide = Watchers.guide(run, watcher);
                if (guide != null && out.containsKey(guide.getUUID())) out.put(watcher.getUUID(), out.get(guide.getUUID()));
            }
        }
        long time = server.overworld().getGameTime();
        WALKED.values().removeIf(ride -> ride.until < time);
        WALKED.forEach((id, ride) -> out.putIfAbsent(id, ride.hears));
        for (var level : server.getAllLevels()) {
            Quiet quiet = place(level);
            if (quiet == null) continue;
            List<UUID> here = listeners(level);
            quiet.tick(EVERY, here, Demo.on() && Playground.isPlayground(level));
            for (UUID id : here) if (!out.containsKey(id)) out.put(id, Demo.on() && Playground.isPlayground(level) ? Demo.now() : quiet.heardBy(id));
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            MusicPayload now = out.getOrDefault(player.getUUID(), MusicPayload.SILENCE);
            if (now.equals(SENT.put(player.getUUID(), now))) continue;
            KillClaude.LOGGER.debug("[music] {} hears {}", player.getScoreboardName(), now);
            KcNetwork.sendToPlayer(player, now);
        }
    }

    /** On the playground a boss comes in without a fight: its song plays to its film all the same. False if it has none. */
    public static boolean demoFight(net.minecraft.resources.ResourceLocation boss, String name) {
        Tracks.Moment moment = Tracks.of(boss, name);
        if (moment != null) Demo.play(moment, moment.first(), true);
        return moment != null;
    }

    /** The end of {@link #demoFight}. */
    public static void demoOver() {
        Demo.off();
    }

    /** What the playground's board plays to everybody there, instead of its own song. */
    static final class Demo {
        private Demo() {}

        private static @Nullable MusicPayload now;
        static @Nullable Tracks.Moment moment;

        static boolean on() {
            return now != null;
        }

        static MusicPayload now() {
            return now;
        }

        static void play(Tracks.Moment what, Track track, boolean fight) {
            moment = what;
            now = new MusicPayload(serial(), track.id(), fight, false, false, 0, -1, fight ? Focus.FIGHT : Focus.OPEN);
        }

        /** One round further, three in all. */
        static void round() {
            if (now != null && now.loop()) now = new MusicPayload(now.serial(), now.track(), true, false, false, (now.step() + 1) % 3, -1, Focus.FIGHT);
        }

        /** The small fight, one level more; after the highest it is won. */
        static void pulse() {
            int level = now == null ? 0 : now.pulse() + 1;
            if (moment != null) level = 0;
            moment = null;
            now = level > 4 ? null : MusicPayload.SILENCE.withPulse(level).with(Focus.FIGHT);
        }

        /** No music, only how busy somebody is. */
        static void focus(Focus focus) {
            moment = null;
            now = MusicPayload.SILENCE.with(focus);
        }

        static int round(Tracks.Moment what) {
            return moment == what && now != null ? now.step() : 0;
        }

        static void off() {
            now = null;
            moment = null;
        }
    }
}
