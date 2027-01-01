package com.killclaude.world.hub.gate;

import com.killclaude.lobby.Lobby;
import com.killclaude.net.GateActionPayload;
import com.killclaude.net.GatePayload;
import com.killclaude.net.GatePayload.Phase;
import com.killclaude.net.KcNetwork;
import com.killclaude.run.RunManager;
import com.killclaude.run.RunModifier;
import com.killclaude.run.Temperature;
import com.killclaude.run.kits.Loadouts;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.watch.Watchers;
import com.killclaude.world.hub.Hub;
import com.killclaude.world.hub.loadout.TestLoadout;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;

/**
 * A run is called at the gate (docs/HUB.md §8a). Whoever hosts asks Claude and starts it; the levels are built while everybody is still
 * in the hub; friends say they are ready from wherever they are; and then the gate takes the whole party. Server thread only.
 */
public final class GateCall {
    private GateCall() {}

    /** From the gate reaching for the party to them being gone. Long enough for the client's film ({@code GateFilm}); its picture closes a little earlier ({@code client/Veil}). */
    public static final int LEAVE_TICKS = 76;
    /** The translation key of the ready key, for the lines that name it. */
    public static final String READY_KEY = "key.killclaude.ready";
    private static final long IDLE_MILLIS = 60_000;

    /** Looks like a sheet with a world on it. Real paper would unlock recipes, with a toast. */
    private static final Item CARD = Items.GLOBE_BANNER_PATTERN;

    private static Phase phase = Phase.QUIET;
    /** Whoever called the run. */
    private static @Nullable UUID caller;
    private static boolean goesOn, goNow;
    /** By the clock too: a server that fell behind while building catches up in fast ticks, and nobody would see the light close. */
    private static long leftAt;
    /** When the party was asked. */
    private static long calledAt;
    private static int since;
    private static final Set<UUID> READY = new HashSet<>();
    /** Who was part of this call at any time, so that a lost connection doesn't cost anybody their place. */
    private static final Set<UUID> CALLED = new LinkedHashSet<>();
    /** Who has the start screen open, and what it says about the run that was left. */
    private static final Map<UUID, GatePayload.Left> VIEWING = new HashMap<>();
    private static final Map<UUID, GatePayload> SENT = new HashMap<>();
    /** Friends that aren't there, for trying it out alone: name to the tick of the call they are ready at. */
    private static final Map<String, Integer> PRETEND = new HashMap<>();

    public static void init(IEventBus bus) {
        KcNetwork.onGateAction = GateCall::act;
        bus.addListener((ServerTickEvent.Post event) -> tick(event.getServer()));
        bus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> {
            VIEWING.remove(event.getEntity().getUUID());
            SENT.remove(event.getEntity().getUUID());
            READY.remove(event.getEntity().getUUID());
        });
        bus.addListener((ServerStoppedEvent event) -> {
            quiet();
            VIEWING.clear();
            SENT.clear();
            PRETEND.clear();
        });
        // Behind the line in the chat, and for whoever would rather type.
        bus.addListener((RegisterCommandsEvent event) -> event.getDispatcher().register(Commands.literal("killclaude").then(Commands.literal("ready").executes(ctx -> {
            ready(ctx.getSource().getPlayerOrException(), true);
            return 1;
        }))));
    }

    private static void quiet() {
        phase = Phase.QUIET;
        caller = null;
        goesOn = goNow = false;
        READY.clear();
        CALLED.clear();
    }

    /** From the moment a run is called until the party has gone. */
    public static boolean on() {
        return phase != Phase.QUIET;
    }

    /** Whose game it is. On a dedicated server that is everybody, until one of them has called. */
    private static boolean leads(ServerPlayer player) {
        if (on()) return player.getUUID().equals(caller);
        return player.server.isDedicatedServer() || player.server.isSingleplayerOwner(player.getGameProfile());
    }

    /** Who goes. Nobody who only watches, but also who is still picking on the landing: they would be left behind. */
    private static List<ServerPlayer> party(MinecraftServer server) {
        return Watchers.playing(Hub.guests(server));
    }

    // ---- What players do --------------------------------------------------------------------------

    /** Claude was asked: his start screen. */
    public static void show(ServerPlayer player) {
        RunManager.Left left = RunManager.left(player.server);
        VIEWING.put(player.getUUID(), left == null ? null : new GatePayload.Left(left.world().id(), left.wools(), left.minutes()));
        // Also when nothing has changed since they last closed it.
        SENT.remove(player.getUUID());
        sync(player.server);
    }

    /** Whether the start screen is up for them. */
    public static boolean asked(ServerPlayer player) {
        return VIEWING.containsKey(player.getUUID());
    }

    private static void act(GateActionPayload payload, ServerPlayer player) {
        if (!Hub.isHub(player.level())) return;
        MinecraftServer server = player.server;
        boolean asked = asked(player);
        switch (payload.action()) {
            case CLOSED -> {
                VIEWING.remove(player.getUUID());
                GatePayload sent = SENT.get(player.getUUID());
                // They know: their own screen said so.
                if (sent != null) SENT.put(player.getUUID(), new GatePayload(sent.phase(), false, sent.members(), sent.temperature(), sent.modifiers(), sent.left(), sent.goesOn(), sent.built()));
            }
            case CHOOSE -> {
                StartingSet set = StartingSet.byId(payload.what());
                if (set != null && asked && phase != Phase.LEAVING && !Watchers.chose(player.getUUID())) Loadouts.choose(player, set);
            }
            case TEMPERATURE -> {
                if (asked && leads(player) && !goesOn && phase != Phase.LEAVING) Temperature.choose(server, Temperature.byId(payload.what()));
            }
            case MODIFIER -> {
                RunModifier modifier = RunModifier.byId(payload.what());
                if (modifier != null && asked && leads(player) && !goesOn && phase != Phase.LEAVING) RunModifier.toggle(server, modifier);
            }
            case START, GO_ON -> {
                if (asked && !on() && leads(player)) call(player, payload.action() == GateActionPayload.Action.GO_ON);
            }
            case WATCH -> {
                // Whoever called the run goes with it.
                if (asked && (!on() || !player.getUUID().equals(caller) && phase == Phase.CALLED)) Watchers.choose(player, true);
            }
            case PLAY -> {
                if (asked && phase != Phase.LEAVING) Watchers.choose(player, false);
            }
            case READY -> ready(player, true);
            case NOT_READY -> ready(player, false);
            case GO_NOW -> {
                if (phase == Phase.CALLED && leads(player)) goNow = true;
            }
            case CALL_OFF -> {
                if (phase == Phase.CALLED && leads(player)) callOff(server, Component.translatable("killclaude.gate.off"));
            }
        }
        sync(server);
    }

    private static void call(ServerPlayer player, boolean left) {
        MinecraftServer server = player.server;
        if (Watchers.chose(player.getUUID())) {
            Hub.hostSays(List.of(player), Component.translatable("killclaude.gate.watching"));
            return;
        }
        Component problem = RunManager.hold(server, left);
        if (problem != null) {
            player.sendSystemMessage(problem);
            return;
        }
        quiet();
        phase = Phase.CALLED;
        calledAt = Util.getMillis();
        caller = player.getUUID();
        goesOn = left;
        since = server.getTickCount();
        giveCard(player);
        Hub.hostSays(Hub.guests(server), Component.translatable(left ? "killclaude.gate.goes_on" : Hub.line(player.level(), "3")));
        for (ServerPlayer friend : party(server)) {
            if (friend == player) continue;
            Component button = Component.translatable("killclaude.gate.chat.button").withStyle(style -> style.withColor(ChatFormatting.GREEN).withBold(true)
                    .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/killclaude ready")));
            friend.sendSystemMessage(Component.translatable("killclaude.gate.chat", player.getDisplayName(), Component.keybind(READY_KEY), button));
        }
    }

    private static void ready(ServerPlayer player, boolean ready) {
        if (phase != Phase.CALLED || !party(player.server).contains(player)) return;
        if (ready) READY.add(player.getUUID());
        else READY.remove(player.getUUID());
        sync(player.server);
    }

    private static void callOff(MinecraftServer server, Component why) {
        RunManager.callOff();
        party(server).forEach(p -> p.sendSystemMessage(why));
        Hub.guests(server).forEach(GateCall::takeCard);
        quiet();
    }

    // ---- Ticking ----------------------------------------------------------------------------------

    private static void tick(MinecraftServer server) {
        if (on()) {
            List<ServerPlayer> party = party(server);
            party.forEach(p -> CALLED.add(p.getUUID()));
            int ticks = server.getTickCount() - since;
            if (!RunManager.held()) callOff(server, Component.translatable("killclaude.run.error.build"));
            else if (party.stream().noneMatch(p -> p.getUUID().equals(caller))) callOff(server, Component.translatable("killclaude.gate.off"));
            else if (phase == Phase.CALLED && RunManager.heldStands() && (goNow || party.stream().allMatch(GateCall::settled) && PRETEND.values().stream().allMatch(at -> ticks >= at))) {
                phase = Phase.LEAVING;
                since = server.getTickCount();
                leftAt = Util.getMillis();
                // Whoever is still picking gets their own eyes back, to see it.
                party.forEach(Lobby::go);
            } else if (phase == Phase.LEAVING && ticks >= LEAVE_TICKS && Util.getMillis() - leftAt >= LEAVE_TICKS * 50L) go(server, party);
        }
        if (server.getTickCount() % 2 == 0) sync(server);
    }

    /** Ready, or not touching anything for a minute since they were asked: then they are not waited for, and come along (docs/PLAYING_TOGETHER.md). */
    private static boolean settled(ServerPlayer player) {
        return player.getUUID().equals(caller) || READY.contains(player.getUUID()) || Util.getMillis() - Math.max(calledAt, player.getLastActionTime()) > IDLE_MILLIS;
    }

    private static void go(MinecraftServer server, List<ServerPlayer> party) {
        for (ServerPlayer player : party) {
            takeCard(player);
            // What was taken at the range stays in the hub: a run starts with the kit and nothing else.
            TestLoadout.clear(player);
        }
        Set<UUID> all = new LinkedHashSet<>();
        party.forEach(p -> all.add(p.getUUID()));
        // Those here who aren't in the party any more chose that.
        CALLED.stream().filter(id -> server.getPlayerList().getPlayer(id) == null).forEach(all::add);
        VIEWING.clear();
        quiet();
        RunManager.release(server, all);
    }

    // ---- What players see -------------------------------------------------------------------------

    private static void sync(MinecraftServer server) {
        List<ServerPlayer> here = Hub.guests(server);
        List<GatePayload.Member> members = !on() && VIEWING.isEmpty() ? List.of() : members(server);
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            UUID id = player.getUUID();
            boolean open = VIEWING.containsKey(id) && here.contains(player);
            if (!open) VIEWING.remove(id);
            GatePayload now = !here.contains(player) || !on() && !open ? GatePayload.NONE
                    : new GatePayload(phase, open, members, Temperature.next(server).id(), RunModifier.ids(RunModifier.next(server)), open ? VIEWING.get(id) : null, goesOn, (int) (RunManager.heldProgress() * 100));
            if (!now.equals(SENT.getOrDefault(id, GatePayload.NONE))) KcNetwork.sendToPlayer(player, now);
            SENT.put(id, now);
        }
    }

    private static List<GatePayload.Member> members(MinecraftServer server) {
        List<GatePayload.Member> members = new ArrayList<>();
        for (ServerPlayer player : party(server)) {
            boolean host = leads(player);
            members.add(host ? 0 : members.size(), new GatePayload.Member(player.getUUID(), player.getGameProfile().getName(), Loadouts.get(player).id(), host, on() && settled(player)));
        }
        int ticks = server.getTickCount() - since, i = 0;
        StartingSet[] sets = StartingSet.values();
        for (var friend : new java.util.TreeMap<>(PRETEND).entrySet()) {
            members.add(new GatePayload.Member(new UUID(7, i), friend.getKey(), sets[++i % sets.length].id(), false, phase == Phase.LEAVING || on() && (goNow || ticks >= friend.getValue())));
        }
        return members;
    }

    /** For the playground: friends who aren't there, to see the party's side of it alone. None takes them away again. */
    public static void pretend(Collection<String> names) {
        PRETEND.clear();
        int at = 0;
        for (String name : names) PRETEND.put(name, at += 160);
    }

    // ---- The card ---------------------------------------------------------------------------------

    /** The request, off the wall: what somebody asked Claude to build, and where you are going. */
    private static void giveCard(ServerPlayer player) {
        ItemStack card = new ItemStack(CARD);
        card.set(DataComponents.ITEM_NAME, Component.translatable("killclaude.hub.card.item"));
        card.set(DataComponents.LORE, new ItemLore(List.of(Component.translatable("killclaude.hub.card.item.lore").withStyle(ChatFormatting.GRAY))));
        card.set(DataComponents.HIDE_ADDITIONAL_TOOLTIP, Unit.INSTANCE);
        card.set(DataComponents.MAX_STACK_SIZE, 1);
        takeCard(player);
        player.getInventory().add(card);
    }

    private static void takeCard(ServerPlayer player) {
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) if (inv.getItem(i).is(CARD)) inv.setItem(i, ItemStack.EMPTY);
    }
}
