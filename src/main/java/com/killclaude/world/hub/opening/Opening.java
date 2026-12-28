package com.killclaude.world.hub.opening;

import com.killclaude.follower.WalkingClaude;
import com.killclaude.layout.Layers;
import com.killclaude.lobby.Lobby;
import com.killclaude.meta.Profiles;
import com.killclaude.net.KcNetwork;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.Run;
import com.killclaude.run.RunEvent;
import com.killclaude.run.RunEvents;
import com.killclaude.run.RunManager;
import com.killclaude.run.Says;
import com.killclaude.world.Home;
import com.killclaude.world.Playground;
import com.killclaude.world.hub.Hub;
import com.killclaude.world.hub.host.HostEntity;
import com.killclaude.world.hub.host.HubClaude;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The first walk from the landing to the gate, and the first arrival in a world. Nothing waits for it: whoever runs past is
 * not held up, and at the gate the hub's own way of starting a run takes over. Server thread only.
 */
public final class Opening {
    private Opening() {}

    /** Ticks between the lobby's camera letting go of a player and his first word. In the playground they have the letter to read first. */
    private static final int BREATH = 50, READING = 170;
    /** Somebody this near hears him. Nobody within {@link #ALONE}: he waits. */
    private static final double HEARS = 9, ALONE = 22;
    /** This near the gate, somebody who has run ahead is not coming back for him. */
    private static final double GATE = 34;
    /** Whoever is this far north of a stop has run past it. */
    private static final double PAST = 14;
    /** With nobody near for this long, he goes home. The next time somebody new is at the landing he begins again. */
    private static final int GIVES_UP = 20 * 60;
    /** After first arriving in a world: when he speaks. The title has the first seconds. */
    private static final int FIRST_WORDS = 90;

    /** For robots that test something else: they would find him on the road instead of at the gate. */
    public static final boolean OFF = Boolean.getBoolean("killclaude.dev.noOpening");

    /** Wired by {@code client/OpeningClient}. */
    public static volatile Consumer<LetterPayload> onLetter = payload -> {};

    private static @Nullable Walk walk;
    /** How long each new player has been on their own feet in the hub. */
    private static final Map<UUID, Integer> FREE = new HashMap<>();
    /** Who came from the playground to see it again. */
    private static final Set<UUID> SHOWN = new HashSet<>();
    /** Who has just come into their first world, and for how long. */
    private static final Map<UUID, Integer> ARRIVED = new HashMap<>();

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            event.registrar("1").playToClient(LetterPayload.TYPE, LetterPayload.CODEC, (payload, ctx) -> onLetter.accept(payload));
            Lesson.register(event.registrar("1"));
        });
        RunEvents.listen(Opening::told);
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener((ServerTickEvent.Post event) -> {
            tick(event.getServer());
            Lesson.tick(event.getServer());
        });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            FREE.remove(event.getEntity().getUUID());
            SHOWN.remove(event.getEntity().getUUID());
            ARRIVED.remove(event.getEntity().getUUID());
            Lesson.left(event.getEntity().getUUID());
        });
        bus.addListener((ServerStoppedEvent event) -> {
            walk = null;
            FREE.clear();
            SHOWN.clear();
            ARRIVED.clear();
            Lesson.clear();
        });
    }

    /** Whether he is telling this player something of ours, so that nobody else talks over it. */
    public static boolean running(ServerPlayer player) {
        return ARRIVED.containsKey(player.getUUID()) || walk != null && due(player);
    }

    /** From the playground: the letter and the walk, as a new player has them. The copy of their profile there forgets it. */
    public static void show(ServerPlayer player) {
        Profiles.change(player, Seen.PART, seen -> Seen.NONE);
        Profiles.change(player, Lesson.PART, done -> 0);
        FREE.remove(player.getUUID());
        SHOWN.add(player.getUUID());
        KcNetwork.sendToPlayer(player, LetterPayload.INSTANCE);
    }

    // ---- The walk -------------------------------------------------------------------------------

    /** Still has the walk before them, and is in the hub it belongs to. */
    private static boolean due(ServerPlayer player) {
        if (player.level().dimension() != HubLayout.LAND.dimension(false) || !player.isAlive() || player.isSpectator()) return false;
        if ((OFF || !Home.isHome(player.server)) && !SHOWN.contains(player.getUUID())) return false;
        return Profiles.ready(player) && !Lobby.waiting(player) && !Profiles.get(player, Seen.PART).walked();
    }

    private static void tick(MinecraftServer server) {
        arrivals(server);
        ServerLevel hub = server.getLevel(HubLayout.LAND.dimension(false));
        if (hub == null) return;
        List<ServerPlayer> due = hub.players().stream().filter(Opening::due).toList();
        FREE.keySet().removeIf(id -> due.stream().noneMatch(p -> p.getUUID().equals(id)));
        due.forEach(p -> FREE.merge(p.getUUID(), 1, Integer::sum));
        if (walk != null) {
            if (due.isEmpty() || RunManager.busy() || !walk.tick(due)) {
                HubClaude.stopLeading(hub);
                walk = null;
            }
            return;
        }
        if (RunManager.busy() || server.getTickCount() % 10 != 0) return;
        // Friends come in one at a time. For one who comes late he doesn't leave the others at the gate; they get the walk in a game of their own.
        if (hub.players().stream().anyMatch(p -> !Lobby.waiting(p) && !due.contains(p))) return;
        if (due.stream().noneMatch(p -> FREE.get(p.getUUID()) >= (SHOWN.contains(p.getUUID()) ? READING : BREATH) && near(p, HubLayout.LAND.world(HubLayout.LAND.row()), ALONE))) return;
        if (Hub.ready(false)) walk = new Walk(hub);
    }

    private static boolean near(ServerPlayer player, Vec3 at, double blocks) {
        return player.position().distanceToSqr(at) < blocks * blocks;
    }

    /** On the ground there, in the world. */
    static Vec3 place(Stop stop) {
        Site site = Levels.get(HubLayout.LAND.id(false)).join();
        BlockPos feet = site.standNear(stop.at());
        return site.world(feet == null || stop.last() ? stop.at() : Vec3.atBottomCenterOf(feet));
    }

    /** What he says at each stop, and when he may go on. How he gets there is {@link HubClaude}'s business. */
    private static final class Walk {
        /** Where he stands or has last stood. */
        private int stop, line, quiet, alone;
        /** On his way to the next one. */
        private boolean walking;
        /** They have run ahead of him: he is left to find his own way to the gate, and has only his line there to say. */
        private boolean overtaken;

        Walk(ServerLevel hub) {
            List<Vec3> stops = Stop.ALL.stream().skip(1).map(Opening::place).toList();
            HubClaude.lead(hub, place(Stop.ALL.getFirst()), stops, i -> {
                if (overtaken) return;
                stop = i + 1;
                line = 0;
                walking = false;
            }, () -> walking);
            // He has been waiting for them, so he doesn't begin with his back to them.
            for (ServerPlayer player : hub.players()) {
                HostEntity claude = HubClaude.near(player, 200);
                if (claude == null) continue;
                claude.setYRot(0);
                claude.setYHeadRot(0);
                claude.setYBodyRot(0);
                break;
            }
            quiet = 10;
        }

        /** @return false once he is done, or alone */
        boolean tick(List<ServerPlayer> due) {
            if (quiet > 0) {
                quiet--;
                return true;
            }
            ServerPlayer front = due.stream().min(Comparator.comparingDouble(ServerPlayer::getZ)).orElseThrow();
            Vec3 now = due.stream().map(p -> HubClaude.near(p, 200)).filter(Objects::nonNull).map(Entity::position).findFirst().orElse(null);
            if (!overtaken && now != null && front.getZ() < now.z - ALONE && near(front, place(Stop.ALL.getLast()), GATE)) {
                overtaken = true;
                stop = Stop.ALL.size() - 1;
                line = 0;
                walking = false;
                HubClaude.stopLeading(front.serverLevel());
                return true;
            }
            // At the gate he is wherever they find him again.
            boolean company = due.stream().anyMatch(p -> HubClaude.near(p, ALONE) != null);
            alone = company || overtaken ? 0 : alone + 1;
            if (alone >= GIVES_UP) return false;
            if (walking) return true;
            Stop here = Stop.ALL.get(stop);
            if (overtaken && (now == null || now.distanceToSqr(place(here)) > 4 * 4)) return true;
            // Whoever has gone past this one doesn't want to hear about it.
            if (!here.last() && line == 0 && front.getZ() < place(here).z - PAST) {
                walking = true;
                return true;
            }
            ServerPlayer listener = due.stream().filter(p -> HubClaude.near(p, HEARS) != null).findFirst().orElse(null);
            if (listener == null) return true;
            HostEntity claude = HubClaude.near(listener, HEARS);
            List<String> lines = here.lines();
            boolean gift = here.gift() && line == lines.size();
            Component said = gift ? Lesson.line() : Component.translatable(lines.get(line));
            quiet = 45 + said.getString().length();
            claude.lookAt(listener);
            claude.say(said, quiet);
            for (ServerPlayer player : due) {
                if (HubClaude.near(player, ALONE) != null) player.sendSystemMessage(Says.chat(said, false));
                if (gift) Lesson.begin(player);
                if (stop == 0) Profiles.change(player, Seen.PART, Seen::withMet);
            }
            if (++line < lines.size() + (here.gift() ? 1 : 0)) return true;
            if (!here.last()) {
                walking = true;
                return true;
            }
            // Whoever is still looking at the tulips has had it too: a party has one Claude.
            due.forEach(p -> {
                Profiles.change(p, Seen.PART, Seen::withWalked);
                SHOWN.remove(p.getUUID());
            });
            return false;
        }
    }

    // ---- The first world ------------------------------------------------------------------------

    private static void told(Run run, RunEvent event) {
        if (!(event instanceof RunEvent.Arrived arrived) || arrived.back() || arrived.ghost() || !run.counts() || run.layer() != 1 || OFF) return;
        if (!Layers.ROUTE.getFirst().contains(run.world().id())) return;
        ServerPlayer player = run.party().stream().filter(p -> p.getUUID().equals(arrived.player())).findFirst().orElse(null);
        if (player != null && !Playground.owns(player.server) && Profiles.ready(player) && !Profiles.get(player, Seen.PART).arrived()) ARRIVED.put(arrived.player(), 0);
    }

    private static void arrivals(MinecraftServer server) {
        ARRIVED.entrySet().removeIf(entry -> {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            Run run = RunManager.current();
            if (player == null || run == null || run.layer() != 1) return true;
            int now = entry.getValue() + 1 - FIRST_WORDS;
            entry.setValue(now + FIRST_WORDS);
            List<String> lines = Stop.lines(run.world().id());
            int each = 110;
            if (now < 0 || now % each != 0) return false;
            if (now / each < lines.size()) {
                Component line = Component.translatable(lines.get(now / each));
                // He has come along, so it is over his head too. In the chat it is there for whoever looks the other way.
                WalkingClaude claude = WalkingClaude.of(run);
                if (claude != null) claude.say(line);
                player.sendSystemMessage(Says.chat(line, false));
                return false;
            }
            Profiles.change(player, Seen.PART, Seen::withArrived);
            return true;
        });
    }
}
