package com.killclaude.world.hub.opening;

import com.killclaude.follower.WalkingClaude;
import net.minecraft.world.InteractionHand;
import com.killclaude.subagent.RanchBook;
import com.killclaude.run.Locator;
import com.killclaude.rooms.content.hub.HubRanch;
import com.killclaude.rooms.content.hub.HubHost;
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
 * The first walk through the hub (the quay, the practice chest, the ranch, the gate), and the first arrival in each world. Whoever runs past is not held up, except
 * that at the practice chest a party waits for each other. At the gate the hub's own way of starting a run takes over. Server thread only.
 */
public final class Opening {
    private Opening() {}

    /** Ticks between the lobby's camera letting go of a player and his first word. In the playground they have his message to read first. */
    private static final int BREATH = 50, READING = 170;
    /** Somebody this near hears him. Nobody within {@link #ALONE}: they have run off. */
    private static final double HEARS = 9, ALONE = 22;
    /** Whoever is this far north of the quay has run past it. */
    private static final double PAST = 14;
    /** With nobody at the chest, how often he calls for them. */
    private static final int CALLS_FIRST = 20 * 8, CALLS_AGAIN = 20 * 30;
    /** How long the chest may stay shut before he goes on, and the breath after it is opened. */
    private static final int SHUT = 20 * 12, OPENED = 20 * 4;
    /** How long a party's practice may take, once everybody is there, before he goes on without whoever hasn't finished. */
    private static final int PATIENCE = 20 * 90;
    /** After first arriving in a world: when he speaks. The title has the first seconds. */
    private static final int FIRST_WORDS = 90;

    /** For robots that test something else: they would find him on the road instead of at the gate. */
    public static final boolean OFF = Boolean.getBoolean("killclaude.dev.noOpening");

    /** Wired by {@code client/OpeningClient}. */
    public static volatile Consumer<MessagePayload> onMessage = payload -> {};

    public static volatile Consumer<GoalPayload> onGoal = payload -> {};

    private static @Nullable Walk walk;
    /** What each player's screen was last told to do next. */
    private static final Map<UUID, Errand> TOLD = new HashMap<>();
    /** The talk at the gate: the next line, or -1 while nobody is being told, and how long until it. */
    private static int gateLine = -1, gateQuiet;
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
            event.registrar("1").playToClient(NextPayload.TYPE, NextPayload.CODEC, (payload, ctx) -> onNext.accept(payload));
        });
        RunEvents.listen(Opening::told);
        FirstTimes.init();
        Locator.OWN.add(Opening::mark);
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
            TOLD.remove(event.getEntity().getUUID());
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
            TOLD.clear();
            gateLine = -1;
            welcome = null;
            Practice.clear();
            FirstTimes.clear();
        });
    }

    public static volatile Consumer<NextPayload> onNext = payload -> {};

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
        RanchBook.again(player);
        Practice.stop(player);
        FREE.put(player.getUUID(), READING - BREATH);
        SHOWN.add(player.getUUID());
    }

    public static boolean atQuay(ServerPlayer player) {
        return due(player) && !seen(player).briefed() && (walk == null || !walk.walking);
    }

    // ---- The walk -------------------------------------------------------------------------------

    /** Still has the walk before them, and is in the hub it belongs to. */
    private static boolean due(ServerPlayer player) {
        if (player.level().dimension() != HubLayout.LAND.dimension(false) || !player.isAlive() || player.isSpectator()) return false;
        if ((OFF || !Home.isHome(player.server)) && !SHOWN.contains(player.getUUID())) return false;
        return Profiles.ready(player) && !Lobby.waiting(player) && !seen(player).walked();
    }

    private static Seen seen(ServerPlayer player) {
        return Profiles.get(player, Seen.PART);
    }

    private static void tick(MinecraftServer server) {
        arrivals(server);
        ServerLevel hub = server.getLevel(HubLayout.LAND.dimension(false));
        if (server.getTickCount() % 10 == 5) server.getPlayerList().getPlayers().forEach(Opening::tell);
        if (hub == null) return;
        List<ServerPlayer> due = hub.players().stream().filter(Opening::due).toList();
        FREE.keySet().removeIf(id -> due.stream().noneMatch(p -> p.getUUID().equals(id)));
        due.forEach(p -> FREE.merge(p.getUUID(), 1, Integer::sum));
        List<ServerPlayer> fresh = due.stream().filter(p -> !seen(p).briefed()).toList();
        atTheGate(due.stream().filter(p -> seen(p).briefed()).toList());
        if (walk != null) {
            if (fresh.isEmpty() || RunManager.busy() || !walk.tick(hub, fresh)) {
                Mailman.release(hub);
                HubClaude.stopLeading(hub);
                walk = null;
            }
            return;
        }
        if (RunManager.busy() || server.getTickCount() % 10 != 0) return;
        // Friends come in one at a time. For one who comes late he doesn't leave the others at the gate; they get the walk in a game of their own.
        if (hub.players().stream().anyMatch(p -> !Lobby.waiting(p) && !due.contains(p))) return;
        // A party starts together: nobody still picking, and everybody on their feet long enough.
        if (hub.players().stream().anyMatch(Lobby::waiting)) return;
        if (!fresh.stream().allMatch(p -> FREE.get(p.getUUID()) >= (SHOWN.contains(p.getUUID()) ? READING : BREATH))) return;
        if (fresh.stream().noneMatch(p -> near(p, HubLayout.LAND.world(HubLayout.LAND.row()), ALONE))) return;
        if (Hub.ready(false)) walk = new Walk(hub, fresh.stream().allMatch(p -> seen(p).met()));
    }

    private static boolean near(ServerPlayer player, Vec3 at, double blocks) {
        return player.position().distanceToSqr(at) < blocks * blocks;
    }

    /** On the ground there, in the world. */
    static Vec3 place(Stop stop) {
        Site site = Levels.get(HubLayout.LAND.id(false)).join();
        BlockPos feet = site.standNear(stop.at());
        return site.world(feet == null || stop == Stop.GATE ? stop.at() : Vec3.atBottomCenterOf(feet));
    }

    /** Whether he is sending them on, so that nothing else of his comes in between. */
    static boolean sendingOff() {
        return walk != null && walk.sendOff >= 0;
    }

    /** Somebody rang the bell while he waits at the chest: he says where he is instead of coming. */
    public static void rang(ServerPlayer player) {
        if (walk == null || !due(player) || seen(player).briefed()) return;
        player.sendSystemMessage(Says.chat(Component.translatable(Stop.BASE + "wait.bell"), false));
    }

    // ---- What to do next ------------------------------------------------------------------------

    private static Errand errand(ServerPlayer player) {
        if (!due(player)) return Errand.NONE;
        if (!seen(player).briefed()) return walk == null ? Errand.NONE : Errand.CLAUDE;
        // Opening the rancher's book is talking to them; their own first visit takes it from there (docs/RANCH.md §8).
        return RanchBook.has(Profiles.get(player, RanchBook.LESSON), RanchBook.Step.BOOK) ? Errand.GATE : Errand.RANCH;
    }

    private static void tell(ServerPlayer player) {
        Errand now = errand(player);
        if (TOLD.getOrDefault(player.getUUID(), Errand.NONE) == now) return;
        TOLD.put(player.getUUID(), now);
        KcNetwork.sendToPlayer(player, new NextPayload(now.ordinal()));
    }

    /** Where the errand is, for the bar and the maps. */
    private static Locator.@Nullable Mark mark(ServerPlayer player) {
        Errand errand = errand(player);
        if (errand == Errand.NONE || player.level().dimension() != HubLayout.LAND.dimension(false)) return null;
        var claude = HubClaude.near(player, 400);
        Vec3 at = switch (errand) {
            case CLAUDE -> claude != null ? claude.position() : place(Stop.CHEST);
            case RANCH -> Vec3.atBottomCenterOf(HubLayout.LAND.world(HubRanch.BOOK));
            default -> Vec3.atBottomCenterOf(HubLayout.LAND.world(HubHost.BELL));
        };
        return Locator.Mark.goal(errand == Errand.GATE ? Locator.Kind.BELL : Locator.Kind.TASK, player.level().dimension(), at,
                Component.translatable(errand.key() + ".mark"), 0xFFFFFF);
    }

    // ---- At the gate ----------------------------------------------------------------------------

    /** A click on him or the bell, at the gate. @return true if they hear the plan first, and his start screen waits for the next one */
    public static boolean planFirst(ServerPlayer player) {
        if (!due(player) || !seen(player).briefed() || !HubClaude.atGate(player, ALONE)) return false;
        if (gateLine < 0) {
            gateLine = 0;
            gateQuiet = 0;
        }
        return true;
    }

    private static void atTheGate(List<ServerPlayer> due) {
        if (gateLine < 0) {
            for (ServerPlayer player : due) if (HubClaude.atGate(player, HEARS) && planFirst(player)) return;
            return;
        }
        List<ServerPlayer> listeners = due.stream().filter(p -> HubClaude.atGate(p, ALONE)).toList();
        // Gone again: from the top the next time.
        if (listeners.isEmpty()) {
            gateLine = -1;
            return;
        }
        if (gateQuiet-- > 0) return;
        List<String> lines = Stop.GATE.lines();
        HostEntity claude = HubClaude.near(listeners.getFirst(), ALONE);
        if (claude == null) return;
        String key = lines.get(gateLine++);
        Component said = Component.translatable(key);
        gateQuiet = Talk.say(claude, said);
        claude.lookAt(listeners.getFirst());
        for (ServerPlayer player : listeners) {
            player.sendSystemMessage(Says.chat(said, false));
            if (key.equals(Stop.BASE + "gate.2")) showGoal(player);
        }
        if (gateLine < lines.size()) return;
        gateLine = -1;
        // Whoever is still looking at the tulips has had it too: a party has one Claude.
        due.forEach(p -> {
            Practice.stop(p);
            Profiles.change(p, Seen.PART, Seen::withWalked);
            SHOWN.remove(p.getUUID());
        });
    }

    // ---- The chest ------------------------------------------------------------------------------

    /**
     * The quay, the walk up the road, and the chest. He goes there whether or not anybody comes, and waits there until everybody
     * on the walk has. Somebody on their own is then sent on, chest opened or not; a party when each of them has done the practice,
     * or after {@link #PATIENCE}.
     */
    private static final class Walk {
        private int line, quiet, waited;
        private boolean walking, arrived, ranOff, offered, opened, solo;
        /** Who has done every step of the practice, and how long since everybody got there and it was offered. */
        private final Set<UUID> finished = new HashSet<>();
        private int patience;
        /** The next line of the send-off, or -1 before it. */
        private int sendOff = -1;
        private List<String> quay = Stop.QUAY.lines();

        Walk(ServerLevel hub, boolean met) {
            // Who has had the quay already only has the chest left.
            walking = met;
            if (!met) Mailman.hold(hub, HubLayout.LAND.world(Stop.MAILMAN));
            HubClaude.lead(hub, place(Stop.QUAY), List.of(place(Stop.CHEST)), i -> arrived = true, () -> walking);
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

        /** @return false once they have been sent on */
        boolean tick(ServerLevel hub, List<ServerPlayer> due) {
            if (arrived) return atTheChest(hub, due);
            if (walking) return true;
            ServerPlayer last = due.stream().max(Comparator.comparingDouble(ServerPlayer::getZ)).orElseThrow();
            ServerPlayer listener = due.stream().filter(p -> HubClaude.near(p, 16) != null).findFirst().orElse(null);
            // Once they have all gone past, nobody wants to hear about it.
            if (line == 0 && last.getZ() < place(Stop.QUAY).z - PAST || listener == null && line > 0) {
                setOff(hub);
                return true;
            }
            if (quiet > 0) {
                quiet--;
                return true;
            }
            if (listener == null) return true;
            HostEntity claude = HubClaude.near(listener, 16);
            if (claude == null) return true;
            if (line >= quay.size()) {
                setOff(hub);
                return true;
            }
            ResidentEntity mail = Mailman.body(hub);
            ResidentEntity captain = People.find(hub, "greeter", claude.position());
            if (!solo && (mail == null || captain == null) && !quay.get(line).endsWith(".you")) {
                solo = true;
                quay = List.of(Stop.BASE + "quay.alone.1", quay.get(7), quay.get(8));
                line = 0;
            }
            String key = quay.get(line++);
            TalkingClaude speaker = key.endsWith(".mailman") ? mail : key.endsWith(".greeter") ? captain : claude;
            Component said = Component.translatable(key);
            quiet = Talk.say(speaker, said);
            claude.lookAt(listener);
            if (mail != null) mail.face(claude.getEyePosition(), quiet);
            if (captain != null) captain.face(claude.getEyePosition(), quiet);
            Component chat = speaker == claude ? Says.chat(said, false)
                    : Component.translatable("killclaude.claude.says", speaker.getName().copy().withColor(0xE8D5A8), said);
            for (ServerPlayer player : due) {
                // The whole party reads it, near enough to hear or not.
                player.sendSystemMessage(chat);
                if (HubClaude.near(player, 16) == null) continue;
                if (mail != null) mail.metAtQuay(player);
                if (captain != null) captain.metAtQuay(player);
                if (!seen(player).met()) Profiles.change(player, Seen.PART, Seen::withMet);
            }
            return true;
        }

        private void setOff(ServerLevel hub) {
            Mailman.release(hub);
            quiet = 0;
            walking = true;
        }

        private boolean atTheChest(ServerLevel hub, List<ServerPlayer> due) {
            if (quiet > 0) {
                quiet--;
                return true;
            }
            if (sendOff >= 0) return sendOff(due);
            List<ServerPlayer> here = due.stream().filter(p -> HubClaude.near(p, HEARS) != null).toList();
            if (!offered) {
                List<ServerPlayer> missing = due.stream().filter(p -> !here.contains(p)).toList();
                if (!missing.isEmpty()) {
                    nag(missing);
                    return true;
                }
                // A friend still in the lobby is on the way.
                if (hub.players().stream().anyMatch(Lobby::waiting)) return true;
                if (ranOff) {
                    ranOff = false;
                    quiet = say(here.getFirst(), due, Stop.BASE + "wait.found");
                    return true;
                }
                offered = true;
                waited = 0;
                here.forEach(Practice::begin);
                return true;
            }
            due.stream().filter(Practice::finished).forEach(p -> finished.add(p.getUUID()));
            if (due.size() > 1) return partyAtTheChest(hub, due, here);
            waited++;
            if (!opened && due.stream().anyMatch(Practice::opened)) {
                opened = true;
                waited = 0;
            }
            if (waited >= (opened ? OPENED : SHUT)) sendOff = 0;
            return true;
        }

        private boolean partyAtTheChest(ServerLevel hub, List<ServerPlayer> due, List<ServerPlayer> here) {
            // Who comes late, or wandered off and back before finishing, gets the practice too.
            here.stream().filter(p -> !finished.contains(p.getUUID())).forEach(Practice::begin);
            boolean all = due.stream().allMatch(p -> finished.contains(p.getUUID())) && hub.players().stream().noneMatch(Lobby::waiting);
            // A breath after the last one, for his word to them.
            waited = all ? waited + 1 : 0;
            if (waited >= OPENED || ++patience >= PATIENCE) sendOff = 0;
            return true;
        }

        /** Somebody is somewhere else: he tells them, now and then, across the whole hub. */
        private void nag(List<ServerPlayer> missing) {
            if (missing.stream().anyMatch(p -> HubClaude.near(p, ALONE) != null)) {
                waited = 0;
                return;
            }
            // A few steps behind is not running off: only whoever he has had to call for hears about it.
            if (++waited % CALLS_AGAIN != CALLS_FIRST) return;
            ranOff = true;
            Component said = Component.translatable(Stop.BASE + "wait." + (waited / CALLS_AGAIN % 3 + 1));
            missing.forEach(p -> p.sendSystemMessage(Says.chat(said, false)));
        }

        private boolean sendOff(List<ServerPlayer> due) {
            List<String> lines = Stop.lines("send");
            if (sendOff >= lines.size()) {
                due.forEach(p -> Profiles.change(p, Seen.PART, Seen::withBriefed));
                return false;
            }
            // The first two are about the ranch, the others about the gate. He punches that way.
            BlockPos there = sendOff < 2 ? BlockPos.containing(HubRanch.MIDDLE) : HubHost.BELL;
            quiet = say(due.getFirst(), due, lines.get(sendOff++));
            HostEntity claude = HubClaude.near(due.getFirst(), 200);
            if (claude != null) {
                Vec3 at = Vec3.atCenterOf(HubLayout.LAND.world(there));
                float yaw = (float) Math.toDegrees(Math.atan2(claude.getX() - at.x, at.z - claude.getZ()));
                claude.setYRot(yaw);
                claude.setYBodyRot(yaw);
                claude.face(new Vec3(at.x, claude.getEyeY(), at.z), quiet);
                claude.swing(InteractionHand.MAIN_HAND, true);
            }
            return true;
        }

        /** @return how long the line takes */
        private static int say(ServerPlayer beside, List<ServerPlayer> due, String key) {
            Component said = Component.translatable(key);
            HostEntity claude = HubClaude.near(beside, 200);
            due.forEach(p -> p.sendSystemMessage(Says.chat(said, false)));
            if (claude == null) return Talk.takes(said);
            claude.lookAt(beside);
            return Talk.say(claude, said);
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
