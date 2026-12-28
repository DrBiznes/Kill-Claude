package com.killclaude.playground.menu;

import com.killclaude.KillClaude;
import com.killclaude.net.KcNetwork;
import com.killclaude.playground.BoardLayout.Board;
import com.killclaude.playground.BoardLayout.PlacedButton;
import com.killclaude.playground.PlaygroundBuilder;
import com.killclaude.playground.StationButton;
import com.killclaude.playground.lab.Hands;
import com.killclaude.run.RunManager;
import com.killclaude.watch.Watchers;
import com.killclaude.world.Playground;
import com.killclaude.world.hub.Hub;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.jetbrains.annotations.Nullable;

/** The server's half of the menu: which page belongs to where somebody is, what is on the pages, and what a press does. */
public final class PlaygroundMenu {
    private PlaygroundMenu() {}

    /** Client-side hooks, wired by {@code menu/client/MenuClient}. */
    public static volatile Consumer<MenuPayload> onMenu = payload -> {};
    public static volatile Consumer<PressedPayload> onPressed = payload -> {};
    public static volatile Consumer<StatesPayload> onStates = payload -> {};
    public static volatile Consumer<PlacePayload> onPlace = payload -> {};

    /** Settled this long in the playground before a press from outside goes on, in ticks. */
    private static final int SETTLED = 20;
    /** The hub's land may still be going up when somebody leaves it, and takes them a little later. */
    private static final int GIVE_UP = 600;

    /** What a player pressed in a run or in the hub, which waits until they are back. */
    private static final class Waiting {
        final String key;
        int settled, waited;

        Waiting(String key) {
            this.key = key;
        }
    }

    private static final Map<UUID, Waiting> WAITING = new HashMap<>();
    private static final Map<UUID, PlacePayload> PLACES = new HashMap<>();
    private static final Map<UUID, StatesPayload> STATES = new HashMap<>();

    public static void register(IEventBus gameBus) {
        gameBus.addListener(PlaygroundMenu::tick);
        gameBus.addListener((PlayerEvent.PlayerLoggedOutEvent event) -> forget(event.getEntity().getUUID()));
        gameBus.addListener((ServerStoppedEvent event) -> {
            WAITING.clear();
            PLACES.clear();
            STATES.clear();
        });
    }

    public static void payloads(PayloadRegistrar registrar) {
        registrar.playToClient(MenuPayload.TYPE, MenuPayload.CODEC, (payload, ctx) -> onMenu.accept(payload));
        registrar.playToClient(PressedPayload.TYPE, PressedPayload.CODEC, (payload, ctx) -> onPressed.accept(payload));
        registrar.playToClient(StatesPayload.TYPE, StatesPayload.CODEC, (payload, ctx) -> onStates.accept(payload));
        registrar.playToClient(PlacePayload.TYPE, PlacePayload.CODEC, (payload, ctx) -> onPlace.accept(payload));
        registrar.playToServer(PressPayload.TYPE, PressPayload.CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer player) pressed(player, payload.key());
        });
    }

    private static void forget(UUID player) {
        WAITING.remove(player);
        PLACES.remove(player);
        STATES.remove(player);
    }

    /** Only in the playground and its own save: nobody gets at this in the game. */
    private static boolean allowed(ServerPlayer player) {
        return Playground.isPlayground(player.level()) || Playground.owns(player.server);
    }

    private static void tick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 10 == 0) keepUp(event.getServer());
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            Waiting waiting = WAITING.get(player.getUUID());
            if (waiting != null) goOn(player, waiting);
            if (event.getServer().getTickCount() % 10 != 0) continue;
            Board here = allowed(player) ? here(player) : null;
            PlacePayload now = new PlacePayload(allowed(player), here == null ? "" : here.plot() != null || !Playground.isPlayground(player.level()) ? name(here.station().title()) : here.station().district().title);
            if (!now.equals(PLACES.put(player.getUUID(), now))) KcNetwork.sendToPlayer(player, now);
        }
    }

    /** What the switches are set to, for everybody who has the menu. Only when one has changed, whoever or whatever changed it. */
    private static void keepUp(MinecraftServer server) {
        List<ServerPlayer> players = server.getPlayerList().getPlayers().stream().filter(PlaygroundMenu::allowed).toList();
        if (players.isEmpty()) return;
        StatesPayload now = new StatesPayload(states());
        for (ServerPlayer player : players) if (!now.equals(STATES.put(player.getUUID(), now))) KcNetwork.sendToPlayer(player, now);
    }

    // ---- What is where --------------------------------------------------------------------------

    /** The page for where a player is: the place in the playground, the world of their run, or the hub. */
    public static @Nullable Board here(ServerPlayer player) {
        if (Playground.isPlayground(player.level())) return PlaygroundBuilder.layout().at(player.position());
        if (Hub.isHub(player.level())) return page("hub");
        return RunManager.current() == null ? null : page(RunManager.current().hub().site.id);
    }

    private static @Nullable Board page(String id) {
        return PlaygroundBuilder.layout().boards().stream().filter(b -> b.station().id().equals(id)).findFirst().orElse(null);
    }

    public static @Nullable PlacedButton find(String key) {
        return PlaygroundBuilder.placedButtons().stream().filter(b -> b.key().equals(key)).findFirst().orElse(null);
    }

    private static final Set<String> SHORT = Set.of("hud"), SMALL = Set.of("a", "of", "on", "the", "for");

    /** A title is in capitals over its gate, and like a name in the menu. */
    static String name(String title) {
        StringBuilder out = new StringBuilder();
        for (String word : title.toLowerCase(Locale.ROOT).split(" ")) {
            boolean first = out.isEmpty() || out.charAt(out.length() - 1) == ':';
            if (!out.isEmpty()) out.append(' ');
            if (SHORT.contains(word)) out.append(word.toUpperCase(Locale.ROOT));
            else if (word.isEmpty() || SMALL.contains(word) && !first) out.append(word);
            else out.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return out.toString();
    }

    private static void open(ServerPlayer player) {
        Board here = here(player);
        List<MenuPayload.Page> pages = PlaygroundBuilder.layout().boards().stream().map(PlaygroundMenu::page).toList();
        KcNetwork.sendToPlayer(player, new MenuPayload(here == null ? "" : here.station().id(), !Playground.isPlayground(player.level()), pages));
    }

    private static MenuPayload.Page page(Board board) {
        var station = board.station();
        List<MenuPayload.Button> buttons = board.buttons().stream().map(PlacedButton::button).map(b -> new MenuPayload.Button(b.id(), b.label(), b.subNow(), b.state() != null,
                b.icon() == null ? ItemStack.EMPTY : b.icon().get())).toList();
        return new MenuPayload.Page(station.id(), name(station.title()), station.district().title, new ItemStack(station.colour()), station.columns(), PlaygroundBuilder.hasPlace(board), buttons);
    }

    private static Map<String, String> states() {
        Map<String, String> states = new HashMap<>();
        for (PlacedButton placed : PlaygroundBuilder.placedButtons()) if (placed.button().state() != null) states.put(placed.key(), placed.button().subNow());
        return states;
    }

    // ---- Pressing -------------------------------------------------------------------------------

    private static void pressed(ServerPlayer player, String key) {
        if (!allowed(player) || !player.isAlive()) return;
        if (key.equals(PressPayload.OPEN)) {
            open(player);
        } else if (Playground.isPlayground(player.level()) && !RunManager.takes(player)) {
            Vec3 at = player.position();
            Result result = press(player, key);
            boolean moved = !Playground.isPlayground(player.level()) || RunManager.takes(player) || player.position().distanceTo(at) > 2;
            KcNetwork.sendToPlayer(player, new PressedPayload(moved, result.success, result.says));
            tellOthers(player, key);
        } else {
            WAITING.put(player.getUUID(), new Waiting(key));
            // Ends it for the whole party, and all come back. Whoever only watches leaves the others to it.
            if (RunManager.takes(player)) {
                others(player).filter(RunManager::takes).forEach(p -> p.sendSystemMessage(Component.translatable("killclaude.playground.menu.took_back", player.getDisplayName())));
                RunManager.quit();
            } else if (!Watchers.leave(player) && RunManager.held() && others(player).noneMatch(p -> Hub.isHub(p.level()))) {
                RunManager.quit();
            }
            KcNetwork.sendToPlayer(player, new PressedPayload(true, true, Component.empty()));
        }
    }

    private static Stream<ServerPlayer> others(ServerPlayer player) {
        return player.server.getPlayerList().getPlayers().stream().filter(p -> p != player);
    }

    /** Most switches are set for everybody, so nobody should wonder why their fight is suddenly another one. */
    private static void tellOthers(ServerPlayer player, String key) {
        PlacedButton placed = find(key);
        if (placed == null || placed.button().state() == null) return;
        Component text = Component.translatable("killclaude.playground.menu.switched", player.getDisplayName(), placed.button().label(), placed.button().subNow());
        others(player).filter(PlaygroundMenu::allowed).forEach(p -> p.displayClientMessage(text, true));
    }

    /** Brings them back first, then does what they pressed. */
    private static void goOn(ServerPlayer player, Waiting waiting) {
        boolean back = Playground.isPlayground(player.level()) && !RunManager.takes(player);
        waiting.settled = back ? waiting.settled + 1 : 0;
        if (!back && !RunManager.takes(player) && waiting.waited % 20 == 0 && player.isAlive()) Playground.enter(player);
        if (waiting.settled < SETTLED && ++waiting.waited < GIVE_UP) return;
        WAITING.remove(player.getUUID());
        if (back) press(player, waiting.key);
    }

    private static Result press(ServerPlayer player, String key) {
        if (key.startsWith(PressPayload.BACK)) return new Result(true, Component.empty());
        if (key.startsWith(PressPayload.GO)) {
            PlaygroundBuilder.toBoard(player, key.substring(PressPayload.GO.length()));
            return new Result(true, Component.empty());
        }
        if (key.startsWith(PressPayload.GIVE)) {
            ResourceLocation id = ResourceLocation.tryParse(key.substring(PressPayload.GIVE.length()));
            Item item = id == null ? Items.AIR : BuiltInRegistries.ITEM.get(id);
            Hands.give(player, new ItemStack(item, item.getDefaultMaxStackSize()));
            return new Result(true, Component.empty());
        }
        return run(player, key);
    }

    /** @param says what its command answered */
    public record Result(boolean success, Component says) {}

    /** Does what a button does, for a player who is in the playground. */
    public static Result run(ServerPlayer player, String key) {
        PlacedButton placed = find(key);
        if (placed == null) return new Result(false, Component.translatable("killclaude.playground.error.no_button", key));
        StationButton button = placed.button();
        if (button.action() != null) {
            try {
                button.action().accept(player);
                return new Result(true, Component.empty());
            } catch (RuntimeException e) {
                // One broken button must not take the world down.
                KillClaude.LOGGER.error("The playground's button {} failed", key, e);
                return new Result(false, Component.translatable("killclaude.playground.error.button_failed", button.label()));
            }
        }
        Component[] says = {Component.empty()};
        boolean[] success = {false};
        CommandSource ear = new CommandSource() {
            @Override
            public void sendSystemMessage(Component message) {
                says[0] = message;
            }

            @Override
            public boolean acceptsSuccess() {
                return true;
            }

            @Override
            public boolean acceptsFailure() {
                return true;
            }

            @Override
            public boolean shouldInformAdmins() {
                return false;
            }
        };
        CommandSourceStack source = new CommandSourceStack(ear, player.position(), player.getRotationVector(), player.serverLevel(), 4, player.getGameProfile().getName(),
                player.getDisplayName(), player.server, player).withCallback((ok, result) -> success[0] = ok && result > 0);
        player.server.getCommands().performPrefixedCommand(source, button.command().replace("@p", "@s"));
        return new Result(success[0], says[0]);
    }
}
