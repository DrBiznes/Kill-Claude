package com.killclaude.world.hub.opening;

import com.killclaude.follower.WalkingClaude;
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
import com.killclaude.talk.Talk;
import com.killclaude.world.Home;
import com.killclaude.world.Playground;
import com.killclaude.world.hub.Hub;
import com.killclaude.world.hub.TalkingClaude;
import com.killclaude.world.hub.people.People;
import com.killclaude.world.hub.people.ResidentEntity;
import com.killclaude.world.tube.Mailman;
import com.killclaude.world.hub.host.HostEntity;
import com.killclaude.world.hub.host.HubClaude;
import com.killclaude.world.locals.LocalEntity;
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
 * The first walk from the landing to the gate, and the first arrival in each world. Nothing waits for it: whoever runs past is
 * not held up, and at the gate the hub's own way of starting a run takes over. Server thread only.
 */
public final class Opening {
    private Opening() {}

    /** Ticks between the lobby's camera letting go of a player and his first word. In the playground they have his message to read first. */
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
    public static volatile Consumer<MessagePayload> onMessage = payload -> {};

    public static volatile Consumer<GoalPayload> onGoal = payload -> {};

    private static @Nullable Walk walk;
    /** How long each new player has been on their own feet in the hub. */
    private static final Map<UUID, Integer> FREE = new HashMap<>();
    /** Who came from the playground to see it again. */
    private static final Set<UUID> SHOWN = new HashSet<>();
    /** Who has just come into a world for the first time, and for how long. */
    private static final Map<UUID, Integer> ARRIVED = new HashMap<>();
    /** Who asked in the playground to be greeted there once more. */
    private static final Set<UUID> FIRST_TIME = new HashSet<>();
    private static @Nullable Welcome welcome;

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterPayloadHandlersEvent event) -> {
            event.registrar("1").playToClient(MessagePayload.TYPE, MessagePayload.CODEC, (payload, ctx) -> onMessage.accept(payload));
            event.registrar("1").playToClient(GoalPayload.TYPE, GoalPayload.CODEC, (payload, ctx) -> onGoal.accept(payload));
            Practice.register(event.registrar("1"));
            FirstTimes.register(event.registrar("1"));
        });
        RunEvents.listen(Opening::told);
        FirstTimes.init();
        IEventBus bus = NeoForge.EVENT_BUS;
        bus.addListener((ServerTickEvent.Post event) -> {
            tick(event.getServer());
            Practice.tick(event.getServer());
            FirstTimes.tick(event.getServer());
        });
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            FirstTimes.left(event.getEntity().getUUID());
            FREE.remove(event.getEntity().getUUID());
            SHOWN.remove(event.getEntity().getUUID());
            ARRIVED.remove(event.getEntity().getUUID());
            FIRST_TIME.remove(event.getEntity().getUUID());
            if (event.getEntity() instanceof ServerPlayer player) Practice.stop(player);
        });
        bus.addListener((net.neoforged.neoforge.event.entity.item.ItemTossEvent event) -> {
            if (Practice.isPractice(event.getEntity().getItem())) event.setCanceled(true);
        });
        bus.addListener((net.neoforged.neoforge.event.server.ServerStoppingEvent event) -> {
            for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) Practice.stop(player);
        });
        bus.addListener((ServerStoppedEvent event) -> {
            walk = null;
            FREE.clear();
            SHOWN.clear();
            ARRIVED.clear();
            FIRST_TIME.clear();
            welcome = null;
            Practice.clear();
            FirstTimes.clear();
        });
    }

    /** Whether he is telling this player something of ours, so that nobody else talks over it. */
    public static boolean running(ServerPlayer player) {
        return ARRIVED.containsKey(player.getUUID()) || walk != null && due(player);
    }

    /** From the playground: his message and the walk, as a new player has them. The copy of their profile there forgets it. */
    public static void show(ServerPlayer player) {
        showQuay(player);
        FREE.remove(player.getUUID());
        KcNetwork.sendToPlayer(player, MessagePayload.INSTANCE);
    }

    public static void showGoal(ServerPlayer player) {
        KcNetwork.sendToPlayer(player, GoalPayload.INSTANCE);
    }

    public static void showQuay(ServerPlayer player) {
        Profiles.change(player, Seen.PART, seen -> Seen.NONE);
        Practice.stop(player);
        FREE.put(player.getUUID(), READING - BREATH);
        SHOWN.add(player.getUUID());
    }

    public static boolean atQuay(ServerPlayer player) {
        return due(player) && (walk == null || walk.stop == 0 && !walk.walking);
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
                Mailman.release(hub);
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
        private boolean solo;
        private List<String> quay = Stop.QUAY.lines();

        Walk(ServerLevel hub) {
            Mailman.hold(hub, HubLayout.LAND.world(Stop.MAILMAN));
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
            ServerPlayer front = due.stream().min(Comparator.comparingDouble(ServerPlayer::getZ)).orElseThrow();
            Vec3 now = due.stream().map(p -> HubClaude.near(p, 200)).filter(Objects::nonNull).map(Entity::position).findFirst().orElse(null);
            if (!overtaken && now != null && front.getZ() < now.z - ALONE && near(front, place(Stop.ALL.getLast()), GATE)) {
                overtaken = true;
                Mailman.release(front.serverLevel());
                quiet = 0;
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
            double distance = here.last() ? HEARS : 16;
            ServerPlayer listener = due.stream().filter(p -> HubClaude.near(p, distance) != null).findFirst().orElse(null);
            if (!here.last() && (line == 0 && front.getZ() < place(here).z - PAST || listener == null && line > 0)) {
                Mailman.release(front.serverLevel());
                quiet = 0;
                walking = true;
                return true;
            }
            if (quiet > 0) {
                quiet--;
                return true;
            }
            if (listener == null) return true;
            HostEntity claude = HubClaude.near(listener, distance);
            if (claude == null) return true;
            ServerLevel hub = listener.serverLevel();
            if (!here.last() && line >= quay.size()) {
                Mailman.release(hub);
                due.stream().filter(p -> HubClaude.near(p, 16) != null).forEach(Practice::begin);
                walking = true;
                return true;
            }
            ResidentEntity mail = here.last() ? null : Mailman.body(hub);
            ResidentEntity captain = here.last() ? null : People.find(hub, "greeter", claude.position());
            if (!here.last() && !solo && (mail == null || captain == null) && !quay.get(line).endsWith(".you")) {
                solo = true;
                quay = List.of(Stop.BASE + "quay.alone.1", quay.get(7), quay.get(8));
                line = 0;
            }
            List<String> lines = here.last() ? here.lines() : quay;
            String key = lines.get(line++);
            TalkingClaude speaker = key.endsWith(".mailman") ? mail : key.endsWith(".greeter") ? captain : claude;
            if (key.equals(Stop.BASE + "gate.1")) {
                List<ServerPlayer> returning = due.stream().filter(Practice::hasThings)
                        .filter(p -> HubClaude.near(p, ALONE) != null).toList();
                returning.forEach(Practice::stop);
                if (returning.isEmpty()) return true;
                Component said = Component.translatable(key);
                quiet = Talk.say(speaker, said);
                returning.forEach(p -> p.sendSystemMessage(Says.chat(said, false)));
                return true;
            }
            Component said = Component.translatable(key);
            quiet = Talk.say(speaker, said);
            claude.lookAt(listener);
            if (mail != null) mail.face(claude.getEyePosition(), quiet);
            if (captain != null) captain.face(claude.getEyePosition(), quiet);
            Component chat = speaker == claude ? Says.chat(said, false)
                    : Component.translatable("killclaude.claude.says", speaker.getName().copy().withColor(0xE8D5A8), said);
            for (ServerPlayer player : due) {
                if (HubClaude.near(player, here.last() ? ALONE : distance) == null) continue;
                player.sendSystemMessage(chat);
                if (key.equals(Stop.BASE + "gate.3")) showGoal(player);
                if (mail != null) mail.metAtQuay(player);
                if (captain != null) captain.metAtQuay(player);
                if (stop == 0 && !Profiles.get(player, Seen.PART).met()) Profiles.change(player, Seen.PART, Seen::withMet);
            }
            if (!here.last() || line < lines.size()) return true;
            // Whoever is still looking at the tulips has had it too: a party has one Claude.
            due.forEach(p -> {
                Practice.stop(p);
                Profiles.change(p, Seen.PART, Seen::withWalked);
                SHOWN.remove(p.getUUID());
            });
            return false;
        }
    }

    // ---- The first world ------------------------------------------------------------------------

    /** One line of the talk on a first arrival. @param claude who says it: he, or the local. A local's line that ends in {@code .you} is said to the player */
    public record Line(String key, boolean claude) {
        /** Not quite him. */
        boolean off() {
            return key.endsWith(".off");
        }
    }

    /** What is said on the first arrival in this world. Empty if nothing has been written for it. */
    public static List<Line> talk(String world) {
        return Welcome.lines(world);
    }

    private static void told(Run run, RunEvent event) {
        if (!(event instanceof RunEvent.Arrived arrived) || arrived.back() || arrived.ghost() || OFF) return;
        String world = run.world().id();
        if (Welcome.lines(world).isEmpty() && Stop.lines(world).isEmpty()) return;
        ServerPlayer player = run.party().stream().filter(p -> p.getUUID().equals(arrived.player())).findFirst().orElse(null);
        if (player == null || !Profiles.ready(player)) return;
        // The playground's button shows it in a run that doesn't count.
        boolean shown = FIRST_TIME.remove(player.getUUID());
        if (!shown && (!run.counts() || Playground.owns(player.server) || Profiles.get(player, Seen.PART).arrived(world))) return;
        ARRIVED.put(arrived.player(), 0);
        if (welcome == null || welcome.run != run || welcome.layer != run.layer()) welcome = new Welcome(run);
    }

    /** From the playground: the next world this player comes to greets them as it does a new player. */
    public static void showArrival(ServerPlayer player) {
        FIRST_TIME.add(player.getUUID());
    }

    private static void arrivals(MinecraftServer server) {
        if (welcome == null) return;
        ARRIVED.replaceAll((id, ticks) -> ticks + 1);
        List<ServerPlayer> due = welcome.run != RunManager.current() || welcome.run.layer() != welcome.layer || welcome.run.outcome() != null ? List.of()
                : welcome.run.party().stream().filter(p -> ARRIVED.containsKey(p.getUUID()) && p.isAlive() && !p.isSpectator()).toList();
        if (!due.isEmpty() && welcome.tick(due)) return;
        welcome.end();
        // Whoever walked away has had it: it never comes twice.
        String world = welcome.world;
        if (welcome.begun) due.forEach(p -> Profiles.change(p, Seen.PART, seen -> seen.withArrived(world)));
        welcome = null;
        ARRIVED.clear();
    }

    /**
     * The first arrival in a world (docs/STORY.md §2c): the local by the way in runs up to Claude, says what they saw him do, and
     * sends the party to the branches. Lines are {@code killclaude.opening.<world>.talk.<n>.<local|claude>}, n from 1; a line of
     * his that ends in {@code .claude.off} he says with the wrong face. Walking away ends it, and so does a fight. Without a
     * local, or without Claude, he says {@code killclaude.opening.<world>.<n>} alone.
     */
    private static final class Welcome {
        /** The title of the world has the first seconds. The local sets off before anybody speaks. */
        private static final int SETS_OFF = 30, GIVES_UP = 20 * 12;
        /** Somebody this near the local when it sets off is who it runs to; all of them further than {@link #LEAVES} have walked away. */
        private static final double CALLS = 40, LEAVES = 13;
        private static final int NAME = 0xE8D5A8;

        final Run run;
        /** Which world of the run this is, and its place in it. */
        final String world;
        final int layer;
        private int age, line, quiet;
        private @Nullable LocalEntity local;
        /** Whether anybody has been told anything, so that it counts as seen. */
        boolean begun;
        private boolean alone;

        Welcome(Run run) {
            this.run = run;
            world = run.world().id();
            layer = run.layer();
        }

        /** @return false once it is over */
        boolean tick(List<ServerPlayer> due) {
            if (++age < SETS_OFF) return true;
            WalkingClaude claude = WalkingClaude.of(run);
            if (due.stream().anyMatch(com.killclaude.subagent.Fights::on)) return !begun && age < GIVES_UP;
            if (alone) return monologue(due, claude);
            if (claude == null || claude.body() == null) {
                // He has not appeared yet: they are still in the air.
                alone = age > GIVES_UP;
                return true;
            }
            if (local == null) {
                ServerPlayer first = due.getFirst();
                local = first.level().getEntitiesOfClass(LocalEntity.class, first.getBoundingBox().inflate(CALLS), l -> !l.keeper() && l.mood() == LocalEntity.Mood.USUAL).stream()
                        .min(Comparator.<LocalEntity, Boolean>comparing(l -> !l.who().endsWith(".greeter")).thenComparingDouble(l -> l.distanceToSqr(first))).orElse(null);
                if (local == null || lines(world).isEmpty()) {
                    alone = true;
                    return true;
                }
            }
            if (!local.isAlive()) return false;
            List<Line> lines = lines(world);
            if (!begun) {
                // To him, wherever his player takes him meanwhile.
                if (age % 10 == 0) local.call(claude.body().position());
                local.attend(claude.body().position());
                claude.attend(local, 20);
                if (age > GIVES_UP) return false;
                if (!local.there() || age < FIRST_WORDS - 30) return true;
                begun = true;
                local.call(local.position());
            } else if (due.stream().noneMatch(p -> p.distanceTo(local) < LEAVES)) {
                return false;
            }
            if (quiet-- > 0) return true;
            if (line >= lines.size()) return false;
            Line now = lines.get(line++);
            Component said = Component.translatable(now.key());
            quiet = Talk.say(now.claude() ? claude.body() : local, said);
            boolean last = line == lines.size();
            ServerPlayer listener = due.stream().min(Comparator.comparingDouble(p -> p.distanceToSqr(local))).orElseThrow();
            Component chat;
            if (now.claude()) {
                // His last word is for whoever came with him.
                if (last) {
                    claude.attend(listener, quiet);
                    claude.gesture(WalkingClaude.Gesture.POINT);
                } else {
                    claude.attend(local, quiet);
                }
                // The other voice, for as long as it speaks.
                if (now.off()) claude.talking(quiet, WalkingClaude.Face.SMUG);
                chat = Says.chat(said, false);
            } else {
                claude.attend(local, quiet);
                // What to do is said to the one who will do it.
                local.attend(now.key().endsWith(".you") ? listener.position() : claude.body().position());
                chat = Component.translatable("killclaude.claude.says", Objects.requireNonNull(local.getCustomName()).copy().withColor(NAME), said);
            }
            due.forEach(p -> p.sendSystemMessage(chat));
            return true;
        }

        /** As it was before there was anybody to talk to. */
        private boolean monologue(List<ServerPlayer> due, @Nullable WalkingClaude claude) {
            if (quiet-- > 0) return true;
            List<String> lines = Stop.lines(world);
            if (line >= lines.size()) return false;
            Component said = Component.translatable(lines.get(line++));
            quiet = claude != null && claude.body() != null ? Talk.say(claude.body(), said) : Talk.takes(said);
            begun = true;
            due.forEach(p -> p.sendSystemMessage(Says.chat(said, false)));
            return true;
        }

        void end() {
            if (local != null) local.release();
            WalkingClaude claude = WalkingClaude.of(run);
            // His last line may stand; one he was cut off in may not.
            if (claude != null && local != null && begun && line < lines(world).size()) claude.hush();
        }

        static List<Line> lines(String world) {
            List<Line> out = new java.util.ArrayList<>();
            for (int n = 1; ; n++) {
                String base = Stop.BASE + world + ".talk." + n;
                String key = java.util.stream.Stream.of(base + ".local", base + ".local.you", base + ".claude", base + ".claude.off").filter(net.minecraft.locale.Language.getInstance()::has).findFirst().orElse(null);
                if (key == null) return out;
                out.add(new Line(key, key.contains(".claude")));
            }
        }
    }
}
