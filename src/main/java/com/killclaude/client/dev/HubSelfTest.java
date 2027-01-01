package com.killclaude.client.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.ai.model.Address;
import com.killclaude.ai.model.Keys;
import com.killclaude.ai.model.PretendServer;
import com.killclaude.ai.model.Setup;
import com.killclaude.client.map.Minimap;
import com.killclaude.client.menu.ClaudeScreen;
import com.killclaude.credits.client.CreditsScreen;
import com.killclaude.items.ItemModule;
import com.killclaude.items.Passive;
import com.killclaude.layout.Layers;
import com.killclaude.layout.Wings;
import com.killclaude.lobby.client.LobbyClient;
import com.killclaude.meta.Branches;
import com.killclaude.meta.Profiles;
import com.killclaude.meta.Worlds;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.meta.unlock.Catalogue;
import com.killclaude.meta.unlock.Deed;
import com.killclaude.meta.unlock.Unlocked;
import com.killclaude.meta.unlock.Unlocks;
import com.killclaude.meta.unlock.Ledger;
import com.killclaude.meta.unlock.client.LedgerScreen;
import com.killclaude.meta.unlock.client.UnlockClient;
import com.killclaude.rooms.content.hub.HubKits;
import com.killclaude.world.hub.kits.KitStall;
import com.killclaude.net.GatePayload;
import com.killclaude.net.StudyPayload;
import com.killclaude.rooms.content.hub.HubKeepers;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.rooms.content.hub.HubLighthouse;
import com.killclaude.rooms.content.hub.HubMuseum;
import com.killclaude.rooms.content.hub.HubRange;
import com.killclaude.rooms.content.hub.HubStorage;
import com.killclaude.rooms.content.hub.HubStudy;
import com.killclaude.rooms.level.Levels;
import com.killclaude.rooms.level.Site;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.Loadouts;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.world.hub.kits.client.KitScreen;
import com.killclaude.world.Home;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.world.hub.ClaudeEntity;
import com.killclaude.world.hub.Hub;
import com.killclaude.world.hub.PracticeDummy;
import com.killclaude.world.hub.RangePayloads;
import com.killclaude.world.hub.TrainingGround;
import com.killclaude.world.hub.loadout.TestLoadout;
import com.killclaude.world.hub.gate.client.GateClient;
import com.killclaude.world.hub.gate.client.GateScreen;
import com.killclaude.world.hub.host.HubClaude;
import com.killclaude.world.hub.keepsakes.Bestiary;
import com.killclaude.world.hub.keepsakes.Examples;
import com.killclaude.world.hub.keepsakes.RunLog;
import com.killclaude.world.hub.opening.Seen;
import com.killclaude.world.hub.opening.Stop;
import com.killclaude.world.hub.opening.client.MessageScreen;
import com.killclaude.world.hub.study.Study;
import com.killclaude.world.hub.study.client.StudyClient;
import java.util.ArrayDeque;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * {@code gradlew runHubSelfTest}: a robot lives through both hubs (docs/HUB.md). It presses Play in a new save, lands in the
 * first hub, walks to the class hall and picks a class, walks to Claude, asks, goes through the gate and into a run, leaves it,
 * comes back to it, throws it away, wins the next (the exam is handed to it), and comes home to the second hub, where it photographs everybody.
 * {@code -Pland=before} or {@code after} instead photographs the places of one version and tries the training ground.
 * {@code -Pland=watch} sits down on the bench for those who only watch, watches a stand-in's run and leaves it by the pause menu.
 * {@code -Pland=opening} has the opening as a new player does. {@code -Pland=won} opens a save that has a win already, also one from an older build.
 * Pictures go to {@code build/selftest/hub/screenshots}; look for {@code [hubTest] PASS}. Delete {@code build/selftest/hub/saves} first ({@code scripts/cloud-client.sh} does).
 */
public final class HubSelfTest {
    private HubSelfTest() {}

    private static final int TIMEOUT = 20 * 240;
    private static final double EYE = 1.62;
    /** Who is counted. Others come and go with the places they belong to. */
    private static final Set<String> RESIDENTS = Set.of("host", "gardener", "baker", "librarian", "stargazer", "blade", "revolver", "wand");

    private record Step(String name, BooleanSupplier until, int settle, Runnable then) {}

    private static final Queue<Step> STEPS = new ArrayDeque<>();
    private static int waited, settled, stuck;
    private static boolean failed, written;
    private static Vec3 last = Vec3.ZERO;

    public static void init() {
        if (!Boolean.getBoolean("killclaude.dev.hubSelfTest")) return;
        Minecraft.getInstance().options.pauseOnLostFocus = false;
        MusicCheck.init();
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            // Not while the game loads: the levels it asks for use our own blocks.
            if (!written) write();
            tick();
        });
    }

    private static void write() {
        written = true;
        String land = System.getProperty("killclaude.dev.hubLand", "");
        if (land.isEmpty()) script();
        else if (land.equals("study")) study();
        else if (land.equals("unlocks")) unlocks();
        else if (land.equals("keepsakes")) keepsakes();
        else if (land.equals("keepers")) keepers();
        else if (land.equals("watch")) watch();
        else if (land.equals("won")) won();
        else if (land.startsWith("opening")) opening(land.endsWith("_ahead"));
        else land(land.equals("after"));
    }

    private static void throughTheLobby() {
        step("start", LobbyClient::canGo, 40, () -> press("killclaude.lobby.button.play"));
        // The way in (docs/CAMERA.md §4).
        // Not while the screen is still up: the film begins when the party has gone on.
        step("the way in", () -> !LobbyClient.waiting() && LobbyClient.filming(), 0, () -> shot("way_in_0"));
        for (int i = 1; i <= 9; i++) {
            int number = i;
            step("the way in " + i, () -> true, 5, () -> shot("way_in_" + number));
        }
        step("on my own feet", () -> inWorld() && !LobbyClient.waiting() && !LobbyClient.filming(), 5, () -> {});
    }

    private static void script() {
        Minecraft mc = Minecraft.getInstance();
        step("play", () -> mc.level == null && mc.getOverlay() == null && mc.screen instanceof TitleScreen, 40, () -> {
            Setup.get().asked = Setup.get().on = false;
            press("killclaude.menu.play");
        });
        throughTheLobby();
        step("the first hub", HubSelfTest::inWorld, 200, () -> {
            check(mc.player.level().dimension() == HubLayout.LAND.dimension(false), "a new save starts in " + mc.player.level().dimension().location());
        });
        HubLayout at = HubLayout.LAND;
        overTheMiddle(at);
        people(at.dimension(false), 6);
        server("back to the landing", player -> {
            player.setGameMode(GameType.ADVENTURE);
            check(Home.toHub(player), "could not go back to the arrival");
        });
        step("there", () -> inWorld() && mc.player.position().distanceTo(at.world(at.row())) < 3, 40, () -> {});
        StartingSet pick = StartingSet.values()[2];
        toKits(at);
        takeKit(pick, "walk_kits");
        server("the class is mine", player -> {
            check(Loadouts.hasChosen(player) && Loadouts.get(player) == pick, "the teacher did not give me " + pick.id());
            check(player.getInventory().contains(pick.startingItems().get(0)), "my hands are empty after picking " + pick.id());
            check(player.getFoodData().getFoodLevel() == 20 && player.getFoodData().getExhaustionLevel() == 0, "sprinting through the hub makes hungry");
        });
        step("picked", HubSelfTest::inWorld, 10, () -> shot("walk_class"));
        fromKits(at);
        along(at, 0.5, -31, 0.5, -54, 0.5, -70, 0.5, -84, 3.5, -87);
        java.util.UUID[] run = new java.util.UUID[1];
        startRun("walk_gate");
        step("in a run", () -> inWorld() && RunManager.current() != null && mc.player.level().dimension() == KcIds.RUN, 60, () -> shot("walk_run"));
        server("still that class", player -> {
            check(player.getInventory().contains(pick.startingItems().get(0)), "the run did not start with " + pick.id());
            check(player.getInventory().countItem(net.minecraft.world.item.Items.BREAD) == StartingSet.BREAD, "no bread for the run");
            check(!Home.claudeSaved(player.server), "Claude was saved before the win");
            // Something that is worth keeping.
            run[0] = RunManager.current().id();
            RunManager.current().hub().facts().mark("test", "been");
            RunManager.leave();
        });
        step("left it", () -> inWorld() && !RunManager.busy() && mc.player.level().dimension() == HubLayout.LAND.dimension(false), 60, () -> {});
        server("to the host again", player -> {
            check(RunManager.left(player.server) != null, "nothing was kept");
            toHost(player, at);
        });
        step("there", HubSelfTest::inWorld, 60, () -> {});
        askForRun("walk_gate_left");
        step("go on", () -> true, 1, () -> press("killclaude.gate.button.go_on"));
        step("in the same run", () -> inWorld() && RunManager.current() != null && mc.player.level().dimension() == KcIds.RUN, 60, () -> {});
        server("the same one", player -> {
            check(RunManager.current().id().equals(run[0]) && RunManager.current().hub().facts().has("test", "been"), "the gate led to another run");
            check(player.getInventory().contains(pick.startingItems().get(0)), "the pack did not come back");
            RunManager.leave();
        });
        step("left it again", () -> inWorld() && !RunManager.busy() && mc.player.level().dimension() == HubLayout.LAND.dimension(false), 60, () -> {});
        server("to the host once more", player -> toHost(player, at));
        step("there", HubSelfTest::inWorld, 60, () -> {});
        askForRun("walk_start_over");
        for (String button : List.of("start_over", "not_yet", "start_over", "yes")) step(button, () -> true, 5, () -> press("killclaude.gate.button." + button));
        step("in a new run", () -> inWorld() && RunManager.current() != null && mc.player.level().dimension() == KcIds.RUN, 60,
                () -> check(!RunManager.current().id().equals(run[0]), "the run is still the old one after starting over"));
        // The way home after losing: the first hub again.
        server("lose it", player -> RunManager.quit());
        step("home without a win", () -> inWorld() && !RunManager.busy(), 100, () -> check(mc.player.level().dimension() == HubLayout.LAND.dimension(false),
                "leaving a run led to " + mc.player.level().dimension().location()));
        server("another run", player -> check(RunManager.start(player.server, player.server.getPlayerList().getPlayers(), null, null, null) == null, "the second run did not start"));
        // It is put down in the background, so that a win does not wait for it.
        step("the second hub stands", () -> Hub.ready(true), 1, () -> {});
        step("win it", () -> inWorld() && RunManager.current() != null, 60,
                () -> mc.getSingleplayerServer().execute(() -> {
                    RunManager.current().examWon(RunManager.current().hub());
                    RunManager.current().goOn();
                }));
        // Only winning the last layer beats the game.
        for (int layer = 2; layer <= Layers.ROUTE.size(); layer++) {
            int next = layer;
            step("win layer " + layer, () -> inWorld() && RunManager.current() != null && RunManager.current().layer() == next && mc.player.level().dimension() == KcIds.RUN, 100,
                    () -> mc.getSingleplayerServer().execute(() -> {
                    RunManager.current().examWon(RunManager.current().hub());
                    RunManager.current().goOn();
                }));
        }
        for (com.killclaude.layout.Layer stage : Layers.ENDING) {
            step("through " + stage.id(), () -> inWorld() && RunManager.current() != null && RunManager.current().world() == stage && mc.player.level().dimension() == KcIds.RUN, 100,
                    () -> mc.getSingleplayerServer().execute(() -> RunManager.current().finishStage(40)));
        }
        // How the run went opens over the second hub, and the credits wait behind it.
        step("how it went", () -> mc.player != null && !RunManager.busy() && mc.player.level().dimension() == HubLayout.LAND.dimension(true) && mc.screen instanceof com.killclaude.client.hud.ResultsScreen, 45, () -> {
            shot("results");
            mc.screen.onClose();
        });
        step("the second hub", () -> mc.player != null && !(mc.screen instanceof com.killclaude.client.hud.ResultsScreen), 10, () -> shot("welcome"));
        step("the credits", () -> mc.screen instanceof CreditsScreen, 5, () -> mc.screen.onClose());
        overTheMiddle(at);
        people(at.dimension(true), 8);
        portraits(at);
    }

    /**
     * A save that already has a win ({@code -Pland=won}), also one from an older build: it opens in the second hub, everybody is
     * there, and on foot the class hall and the gate lead into a run. Put the save in {@code build/selftest/hub/saves} first.
     */
    private static void won() {
        Minecraft mc = Minecraft.getInstance();
        HubLayout at = HubLayout.LAND;
        step("play", () -> mc.level == null && mc.getOverlay() == null && mc.screen instanceof TitleScreen, 40, () -> {
            Setup.get().asked = Setup.get().on = false;
            press("killclaude.menu.play");
        });
        step("start", LobbyClient::canGo, 40, () -> press("killclaude.lobby.button.play"));
        step("on my own feet", () -> inWorld() && !LobbyClient.waiting() && !LobbyClient.filming(), 5, () -> {});
        step("the second hub", HubSelfTest::inWorld, 200, () -> {
            check(mc.player.level().dimension() == at.dimension(true), "a save with a win opens in " + mc.player.level().dimension().location());
            check(mc.player.position().distanceTo(at.world(at.row())) < 6, "it opens at " + mc.player.position());
            shot("won_arrive");
        });
        server("the win counts", player -> check(Home.claudeSaved(player.server), "the save has forgotten its win"));
        overTheMiddle(at);
        people(at.dimension(true), 8);
        server("back to the landing", player -> {
            player.setGameMode(GameType.ADVENTURE);
            check(Home.toHub(player), "could not go back to the arrival");
        });
        step("there", () -> inWorld() && mc.player.position().distanceTo(at.world(at.row())) < 3, 40, () -> {});
        StartingSet pick = StartingSet.values()[2];
        toKits(at);
        takeKit(pick, null);
        server("the class is mine", player -> check(Loadouts.get(player) == pick, "the teacher did not give me " + pick.id()));
        fromKits(at);
        along(at, 0.5, -31, 0.5, -54, 0.5, -70, 0.5, -84, 3.5, -87);
        startRun("won_gate");
        step("in a run", () -> inWorld() && RunManager.current() != null && mc.player.level().dimension() == KcIds.RUN, 60, () -> {});
    }

    private static void practice() {
        Minecraft mc = Minecraft.getInstance();
        var pos = com.killclaude.world.hub.opening.Practice.POS;
        var stand = Vec3.atBottomCenterOf(pos).add(0, EYE, 4);
        var loot = Vec3.atBottomCenterOf(pos).add(com.killclaude.rooms.chest.ChestKind.SMALL.rests(net.minecraft.core.Direction.SOUTH, 0, 1));
        step("the practice chest appears", () -> com.killclaude.world.hub.opening.client.PracticeCard.done() == 0, 10, () -> shot("practice_start"));
        server("look at the practice chest", player -> aim(player, stand, pos.getCenter()));
        step("open the practice chest", HubSelfTest::inWorld, 10, HubSelfTest::click);
        step("chest opened", () -> com.killclaude.world.hub.opening.client.PracticeCard.done() == 1, 65, () -> {});
        server("look at the practice item", player -> aim(player, stand, loot));
        step("hold the read key", HubSelfTest::inWorld, 10, () -> mc.options.keyShift.setDown(true));
        step("item read", () -> com.killclaude.world.hub.opening.client.PracticeCard.done() == 3, 6, () -> {
            shot("practice_read");
            mc.options.keyShift.setDown(false);
            click();
        });
        step("both items taken", () -> com.killclaude.world.hub.opening.client.PracticeCard.done() == 7, 8,
                () -> net.minecraft.client.KeyMapping.click(mc.options.keyInventory.getKey()));
        step("the items stack", () -> com.killclaude.world.hub.opening.client.PracticeCard.done() == 15, 10, () -> {
            shot("practice_stack");
            mc.screen.onClose();
        });
    }

    /** His message, Claude at the landing, the chest up the road, the ranch, the gate, and what he says in the first world. */
    private static void opening(boolean ahead) {
        Minecraft mc = Minecraft.getInstance();
        HubLayout at = HubLayout.LAND;
        List<String> heard = new java.util.ArrayList<>();
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientChatReceivedEvent event) -> {
            if (event.getMessage().getContents() instanceof TranslatableContents said && said.getArgs().length > 0
                    && said.getArgs()[said.getArgs().length - 1] instanceof net.minecraft.network.chat.Component line && line.getContents() instanceof TranslatableContents t && t.getKey().startsWith(Stop.BASE)) {
                heard.add(t.getKey());
                check(event.getMessage().getString().contains(line.getString()), "the chat shows " + event.getMessage().getString());
                KillClaude.LOGGER.info("[hubTest] he says {}", event.getMessage().getString());
            }
        });
        step("play", () -> mc.level == null && mc.getOverlay() == null && mc.screen instanceof TitleScreen, 40, () -> {
            Setup.get().asked = Setup.get().on = false;
            check(MyProfile.get(Seen.PART).equals(Seen.NONE), "this player has met him before: start with an empty profile");
            press("killclaude.menu.play");
        });
        step("his message, being written", () -> mc.screen instanceof MessageScreen, 60, () -> shot("opening_message_half"));
        step("his message", () -> mc.screen instanceof MessageScreen, 160, () -> {
            shot("opening_message");
            press("killclaude.opening.message.go");
        });
        throughTheLobby();
        step("the quay begins", () -> heard.contains("killclaude.opening.quay.1.mailman"), 12, () -> shot("opening_mailman"));
        errand("opening_next_claude", "claude");
        if (ahead) {
            // Past the chest and most of the way to the gate, before he gets there.
            along(at, 0.5, 73, 0.5, 60, 0.5, 44, 0.5, 26, 0.5, 13.5, 0.5, -8, 0.5, -31, 0.5, -54);
            step("he calls for them from the chest", () -> heard.contains("killclaude.opening.wait.1"), 90, () -> shot("opening_ahead"));
            along(at, 0.5, -31, 0.5, -8, 0.5, 1);
            step("he has a word about it", () -> heard.contains("killclaude.opening.wait.found"), 30, () -> shot("opening_miffed"));
            step("he sends them on, chest shut", () -> heard.contains("killclaude.opening.send.4"), 90, () -> shot("opening_sent"));
        } else {
            step("the captain speaks", () -> heard.contains("killclaude.opening.quay.5.greeter"), 15, () -> shot("opening_captain"));
            step("Claude asks them to walk", () -> heard.contains("killclaude.opening.quay.9.claude.you"), 15, () -> shot("opening_direction"));
            along(at, 0.5, 73, 0.5, 60, 0.5, 44, 0.5, 26, 0.5, 13.5, 0.5, 2);
            step("he offers the chest", () -> heard.contains("killclaude.opening.chest.1"), 60, () -> shot("opening_chest"));
            practice();
            step("he sends them on", () -> heard.contains("killclaude.opening.send.4"), 60, () -> shot("opening_sent"));
        }
        errand("opening_next_ranch", "ranch");
        server("to the ranch hand", player -> {
            Vec3 book = Vec3.atBottomCenterOf(at.world(com.killclaude.rooms.content.hub.HubRanch.BOOK));
            aim(player, book.add(0, EYE, 3), book.add(0, 1, 0));
        });
        step("beside the ranch hand", HubSelfTest::inWorld, 40, () -> shot("opening_ranch"));
        server("their book", com.killclaude.subagent.RanchBook::open);
        step("the book is open", () -> mc.screen != null, 10, () -> mc.screen.onClose());
        errand("opening_next_gate", "gate");
        server("to the gate", player -> toHost(player, at));
        step("the goal card", com.killclaude.world.hub.opening.client.GoalCard::showing, 5, () -> {
            shot("opening_goal");
            scale(1);
        });
        step("the goal card at GUI scale 1", com.killclaude.world.hub.opening.client.GoalCard::showing, 5, () -> {
            shot("opening_goal_scale_1");
            scale(0);
        });
        step("the gate", () -> heard.contains("killclaude.opening.gate.4"), 20, () -> shot("opening_gate"));
        step("that was it", () -> MyProfile.get(Seen.PART).walked(), 40, () -> {});
        startRun("opening_start");
        // Porch stops him. Without her he says it alone.
        step("somebody stops him", () -> heard.contains("killclaude.opening.terraces.talk.1.local") || heard.contains("killclaude.opening.terraces.1"), 5, () -> shot("opening_porch"));
        server("he has come along", player -> {
            check(player.getInventory().countItem(ItemModule.item(Passive.LOW_LATENCY)) == 0, "the practice item came into the run");
            var claude = com.killclaude.follower.WalkingClaude.of(RunManager.current());
            check(claude != null && claude.body() != null, "he isn't there to hear it");
            if (claude != null && claude.body() != null) aim(player, player.getEyePosition(), claude.body().getEyePosition());
        });
        step("he says it to me", () -> heard.contains("killclaude.opening.terraces.talk.4.claude") || heard.contains("killclaude.opening.terraces.2"), 15, () -> shot("opening_along"));
        step("in the first world", () -> MyProfile.get(Seen.PART).arrived("terraces"), 5, () -> {
            check(heard.stream().anyMatch(key -> key.startsWith("killclaude.opening.terraces.")), "nothing was said in the first world");
            check(heard.size() == java.util.Set.copyOf(heard).size(), "he said something twice: " + heard);
            shot("opening_terraces");
        });
    }

    /** The line under the minimap says what to do next. */
    private static void errand(String picture, String which) {
        step("told what is next: " + which, () -> {
            var next = com.killclaude.client.hud.HudState.errand();
            return next != null && next.getContents() instanceof TranslatableContents t && t.getKey().equals(Stop.BASE + "next." + which);
        }, 20, () -> shot(picture));
    }

    private static void over(Item item) {
        for (Slot slot : ((InventoryScreen) Minecraft.getInstance().screen).getMenu().slots) if (slot.getItem().is(item)) point(slot.x + 8, slot.y + 8);
    }

    /** What the window reports when the mouse moves. Without a display to focus, moving the real one tells nobody. */
    private static double mouseX, mouseY;

    private static void point(double x, double y) {
        Minecraft mc = Minecraft.getInstance();
        mouseX = x;
        mouseY = y;
        try {
            var moved = net.minecraft.client.MouseHandler.class.getDeclaredMethod("onMove", long.class, double.class, double.class);
            moved.setAccessible(true);
            moved.invoke(mc.mouseHandler, mc.getWindow().getWindow(), x * mc.getWindow().getGuiScale(), y * mc.getWindow().getGuiScale());
        } catch (ReflectiveOperationException e) {
            check(false, "could not move the mouse: " + e);
        }
    }

    private static void click(int button) {
        var screen = Minecraft.getInstance().screen;
        screen.mouseClicked(mouseX, mouseY, button);
        screen.mouseReleased(mouseX, mouseY, button);
    }

    /** From where everybody's ground is awake. People only turn up where a player is near. */
    private static void overTheMiddle(HubLayout at) {
        server("over the middle", player -> {
            player.setGameMode(GameType.SPECTATOR);
            Vec3 middle = at.world(new Vec3(0, 160, -10));
            player.teleportTo(middle.x, middle.y, middle.z);
        });
    }

    private static void toKits(HubLayout at) {
        // The bays are in the gatehouse's west wing and look south. Up to the counter of the last one, the wand's: a teacher is clicked from three blocks.
        Vec3 wand = HubKits.teacher(2);
        along(at, wand.x + 4.5, wand.z + 11, wand.x, wand.z + 6, wand.x, wand.z + 3);
    }

    /** From the bays through the gatehouse's passage and down the path to the crossing before the yard. */
    private static void fromKits(HubLayout at) {
        Vec3 wand = HubKits.teacher(2);
        along(at, wand.x, wand.z + 7, 0.5, wand.z + 7, 0.5, 64, 1, 44, 0.5, 28, 0.5, -8);
    }

    /** Clicks the kit's teacher, and takes the kit from the screen that comes up. */
    private static void takeKit(StartingSet pick, String picture) {
        talk(pick.id());
        step("the kits", () -> Minecraft.getInstance().screen instanceof KitScreen, 20, () -> {
            if (picture != null) shot(picture);
            ((KitScreen) Minecraft.getInstance().screen).take(pick);
        });
        step("taken", () -> Minecraft.getInstance().screen instanceof KitScreen open && open.mine() == pick, 20, () -> Minecraft.getInstance().screen.onClose());
    }

    private static void toHost(ServerPlayer player, HubLayout at) {
        double y = at.world(Levels.get(at.id(false)).join().labels.get("host")).y;
        player.teleportTo(player.serverLevel(), 3.5, y, -87, Set.of(), 180, 0);
    }

    private static void askForRun(String picture) {
        talk("host");
        step("the first gate prompt", () -> {
            var screen = Minecraft.getInstance().screen;
            return screen instanceof GateScreen || screen != null && screen.getTitle().equals(net.minecraft.network.chat.Component.translatable("killclaude.study.offer.title"));
        }, 5, () -> {
            if (!(Minecraft.getInstance().screen instanceof GateScreen)) press("killclaude.study.offer.no");
        });
        step("the start screen", () -> Minecraft.getInstance().screen instanceof GateScreen, 15, () -> {
            if (picture.equals("opening_start")) check(!com.killclaude.world.hub.opening.client.GoalCard.showing(), "the goal card covered the start screen");
            shot(picture + "_screen");
        });
    }

    /** Start, "Are you sure?", and then the gate does the rest. Pictures of each part of it. */
    private static void startRun(String picture) {
        Minecraft mc = Minecraft.getInstance();
        askForRun(picture);
        // A modifier's socket (docs/MODIFIERS.md §2): on, a picture of it, and off again.
        String greed = com.killclaude.run.RunModifier.GREED.id();
        step("greed on", () -> true, 2, () -> GateClient.send(new com.killclaude.net.GateActionPayload(com.killclaude.net.GateActionPayload.Action.MODIFIER, greed)));
        step("its socket is lit", () -> GateClient.now().modifiers().contains(greed), 10, () -> {
            shot(picture + "_greed");
            GateClient.send(new com.killclaude.net.GateActionPayload(com.killclaude.net.GateActionPayload.Action.MODIFIER, greed));
        });
        step("greed off", () -> !GateClient.now().modifiers().contains(greed), 2, () -> {});
        step("start", () -> true, 1, () -> press("killclaude.gate.button.start"));
        step("sure", () -> true, 5, () -> {
            shot(picture + "_sure");
            press("killclaude.gate.button.yes");
            mc.player.setYRot(180);
            mc.player.setXRot(-20);
        });
        step("the gate lights up", () -> GateClient.now().phase() != GatePayload.Phase.QUIET, 30, () -> shot(picture + "_lit"));
        step("the gate takes me", () -> GateClient.now().phase() == GatePayload.Phase.LEAVING, 6, () -> {});
        // The film into the gate (docs/CAMERA.md §4).
        for (int i = 1; i <= 9; i++) {
            int number = i;
            step("into the gate " + i, () -> true, 6, () -> shot(picture + "_film_" + number));
        }
        step("the other side", () -> mc.level != null && mc.level.dimension() == KcIds.RUN, 1, () -> {});
        step("through", HubSelfTest::inWorld, 3, () -> shot(picture + "_through"));
        step("open", HubSelfTest::inWorld, 12, () -> shot(picture + "_opening"));
    }

    /**
     * One version on purpose ({@code -Pland=before} or {@code after}): arrive, photograph its places, pick a class, borrow a
     * weapon and lose it again by leaving, hit a dummy, and start a run at the gate. All on foot.
     */
    private static void land(boolean after) {
        Minecraft mc = Minecraft.getInstance();
        HubLayout at = HubLayout.LAND;
        ResourceKey<Level> dimension = at.dimension(after);
        step("play", () -> mc.level == null && mc.getOverlay() == null && mc.screen instanceof TitleScreen, 40, () -> {
            // The test's own folder may remember an earlier robot.
            Setup.get().asked = Setup.get().on = false;
            press("killclaude.menu.play");
        });
        throughTheLobby();
        step("the game's hub", HubSelfTest::inWorld, 100, () -> {});
        server("off to the land", player -> Hub.toLand(player, after));
        step("the land", () -> inWorld() && mc.player.level().dimension() == dimension, 100, () -> shot("arrive"));
        Site site = Levels.get(at.id(after)).join();
        server("tour", player -> player.setGameMode(GameType.SPECTATOR));
        step("hide the hud", HubSelfTest::inWorld, 1, () -> mc.options.hideGui = true);
        for (Site.Camera camera : site.cameras) {
            if (java.util.Arrays.stream(System.getProperty("killclaude.dev.hubShots").split(",")).anyMatch(camera.name()::startsWith)) picture("land_" + camera.name(), site, camera.eye(), camera.look());
        }
        // Every second branch, so that the picture shows wool and empty pegs.
        List<String> branches = Wings.all().stream().map(Wings.Wing::id).toList();
        server("finish some branches", player -> {
            for (int i = 0; i < branches.size(); i += 2) Branches.finish(player.getUUID(), branches.get(i));
        });
        step("the workshop knows", () -> inWorld() && MyProfile.get(Branches.PART).has(branches.getFirst()), 5, () -> {});
        Site.Camera monument = site.cameras.stream().filter(c -> c.name().equals("shop_in")).findFirst().orElseThrow();
        picture("land_wool", site, monument.eye(), monument.look());
        harbourStars(at, site);
        server("count the dummies", player -> {
            Vec3 middle = at.world(HubRange.MIDDLE);
            player.teleportTo(middle.x, middle.y, middle.z);
        });
        step("awake", HubSelfTest::inWorld, 60, () -> {});
        server("all there", player -> {
            int n = player.serverLevel().getEntitiesOfClass(PracticeDummy.class, player.getBoundingBox().inflate(24)).size();
            check(n == at.dummies().size(), n + " practice dummies");
        });
        step("show the hud", HubSelfTest::inWorld, 1, () -> mc.options.hideGui = false);
        server("on foot", player -> {
            player.setGameMode(GameType.ADVENTURE);
            Hub.toLand(player, after);
        });
        travel(site, "lighthouse");
        travel(site, "gate");
        server("back to the landing", player -> {
            Hub.toLand(player, after);
        });
        step("there", () -> inWorld() && mc.player.position().distanceTo(site.world(site.arrivals.get("in").pos())) < 4, 40, () -> {});
        StartingSet pick = StartingSet.values()[2];
        toKits(at);
        takeKit(pick, null);
        server("the class is mine", player -> check(Loadouts.get(player) == pick && player.getInventory().contains(pick.startingItems().get(0)), "the teacher did not give me " + pick.id()));
        fromKits(at);
        along(at, 44.5, -8, 60, -7, 71, -8, 73, -17.5, 78, -17.5);
        // The practice range: ask its Claude for a weapon and two copies of a passive, carry them out of the range, and lose them at the gate.
        walk(TrainingGround.before());
        step("at the counter", HubSelfTest::inWorld, 25, () -> {
            mc.player.setYRot(90);
            mc.player.setXRot(5);
        });
        step("seen", HubSelfTest::inWorld, 10, () -> shot("range_counter"));
        step("look at him", HubSelfTest::inWorld, 10, () -> {
            // Where the walk ends is not to the hair, and the mouse button needs him under the crosshair.
            for (var entity : mc.level.entitiesForRendering()) if (entity instanceof ClaudeEntity claude && claude.skin().startsWith(TrainingGround.KEEPER)) {
                Vec3 d = claude.position().add(0, 1.2, 0).subtract(mc.player.getEyePosition());
                mc.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
                mc.player.setXRot((float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
            }
        });
        step("ask him", HubSelfTest::inWorld, 5, () -> {
            ClaudeEntity keeper = null;
            for (var entity : mc.level.entitiesForRendering()) if (entity instanceof ClaudeEntity claude && claude.skin().startsWith(TrainingGround.KEEPER)) keeper = claude;
            check(keeper != null, "nobody keeps the range");
            check(mc.crosshairPickEntity == keeper, "the crosshair is not on the range's Claude but on " + mc.crosshairPickEntity);
            // The mouse button itself: the hand holds a weapon here, and weapons take clicks for themselves.
            click();
        });
        step("his screen", () -> mc.screen instanceof com.killclaude.client.hubscreen.HubScreen, 15, () -> shot("range_screen_weapons"));
        String weapon = WeaponLoot.all().getFirst().id(), passive = com.killclaude.items.Passive.values()[0].id;
        step("take", () -> mc.screen instanceof com.killclaude.client.hubscreen.HubScreen, 5, () -> {
            net.neoforged.neoforge.network.PacketDistributor.sendToServer(new RangePayloads.Do(RangePayloads.Action.WEAPON, weapon));
            for (int i = 0; i < 2; i++) net.neoforged.neoforge.network.PacketDistributor.sendToServer(new RangePayloads.Do(RangePayloads.Action.MORE, passive));
            // The second tab, by its place on the screen.
            mc.screen.mouseClicked((mc.screen.width - 400) / 2 + 8 + 64 + 10, Math.max(2, (mc.screen.height - 212) / 2) + 38 + 5, 0);
        });
        step("taken", () -> mc.screen instanceof com.killclaude.client.hubscreen.HubScreen, 15, () -> shot("range_screen_items"));
        step("the dummies", () -> mc.screen instanceof com.killclaude.client.hubscreen.HubScreen, 5, () -> mc.screen.mouseClicked((mc.screen.width - 400) / 2 + 8 + 3 * 64 + 10, Math.max(2, (mc.screen.height - 212) / 2) + 38 + 5, 0));
        step("seen", () -> mc.screen instanceof com.killclaude.client.hubscreen.HubScreen, 10, () -> {
            shot("range_screen_dummies");
            mc.screen.onClose();
        });
        server("it is mine to try", player -> check(TestLoadout.count(player, weapon) == 1 && TestLoadout.count(player, passive) == 2, "his screen did not hand out a weapon and two copies"));
        step("in hand", HubSelfTest::inWorld, 15, () -> shot("range_in_hand"));
        along(at, 78, -17.5, 73, -17.5, 71, -8, 40, -7.5);
        server("it came along", player -> check(TestLoadout.count(player, weapon) == 1, "what was taken at the range did not leave it with me"));
        along(at, 0.5, -8, 0.5, -31, 0.5, -54, 0.5, -70, 0.5, -84, 3.5, -87);
        startRun("walk_gate");
        step("in a run", () -> inWorld() && RunManager.current() != null && mc.player.level().dimension() == KcIds.RUN, 60, () -> shot("walk_run"));
        server("with that class", player -> check(player.getInventory().contains(pick.startingItems().get(0)), "the run did not start with " + pick.id()));
        server("and nothing from the range", player -> check(!TestLoadout.holds(player), "the test loadout came into the run"));
    }

    /** The star on the quay, pressed with the mouse as a player does, and the bay's answer. */
    private static void harbourStars(HubLayout at, Site site) {
        Minecraft mc = Minecraft.getInstance();
        // Level coordinates, as HubLanding puts it.
        Vec3 lamp = at.world(new Vec3(10.5, 116.5, 92.5));
        server("by the harbour star", player -> {
            player.setGameMode(GameType.ADVENTURE);
            Vec3 feet = at.world(new Vec3(10.5, 115, 89.5));
            player.teleportTo(player.serverLevel(), feet.x, feet.y, feet.z, Set.of(), 0, 20);
        });
        step("beside it", () -> inWorld() && mc.player.position().distanceTo(lamp) < 4, 40, () -> {
            Vec3 d = lamp.add(0, -0.25, 0).subtract(mc.player.getEyePosition());
            mc.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
            mc.player.setXRot((float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
        });
        step("at it", HubSelfTest::inWorld, 20, () -> {
            shot("star_quiet");
            click();
        });
        step("it calls", HubSelfTest::inWorld, 12, () -> shot("star_flare"));
        server("the server heard it", player -> check(com.killclaude.harbour.HarbourStar.pressed(player.getUUID()), "pressing the harbour star did nothing"));
        server("watching", player -> player.setGameMode(GameType.SPECTATOR));
        step("quiet again", HubSelfTest::inWorld, 100, () -> {});
    }

    /** The interface at another size; 0 is the size the window picks. */
    private static void scale(int to) {
        Minecraft.getInstance().options.guiScale().set(to);
        Minecraft.getInstance().resizeDisplay();
    }

    /** The great hall ({@code -Pland=unlocks}) before anything is unlocked, with one item earned by doing what it asks, and with everything. */
    private static void unlocks() {
        Minecraft mc = Minecraft.getInstance();
        HubLayout at = HubLayout.LAND;
        Site site = Levels.get(at.id(true)).join();
        step("play", () -> mc.level == null && mc.getOverlay() == null && mc.screen instanceof TitleScreen, 40, () -> press("killclaude.menu.play"));
        throughTheLobby();
        step("awake", HubSelfTest::inWorld, 100, () -> {});
        server("to the hall", player -> {
            Profiles.change(player, Unlocked.PART, old -> Unlocked.NONE);
            player.setGameMode(GameType.SPECTATOR);
            player.getInventory().clearContent();
            Hub.toLand(player, true);
        });
        step("there", () -> inWorld() && mc.player.position().distanceTo(at.world(at.row())) < 3, 60, () -> check(MyProfile.get(Unlocked.PART).equals(Unlocked.NONE), "something is unlocked"));
        for (Site.Camera camera : site.cameras) if (camera.name().startsWith("hall_")) picture("cam_" + camera.name(), site, camera.eye(), camera.look());
        hanging("cherry_pick", "unlock_hidden");
        hanging("long_context", "unlock_gun");
        hanging("headroom", "unlock_starter");
        server("golden chests", player -> {
            Deed.AIR_KILLS.done(player.getUUID(), 11);
            Deed.GOLDEN_CHESTS.done(player.getUUID(), 3);
        });
        step("told", HubSelfTest::inWorld, 25, () -> {
            check(MyProfile.get(Unlocked.PART).has("cherry_pick") && !MyProfile.get(Unlocked.PART).has("air_gapped"), "earned " + MyProfile.get(Unlocked.PART));
            shot("unlock_toast");
        });
        // The list of achievements with one earned and one half done, and the way to it.
        step("list", HubSelfTest::inWorld, 5, () -> UnlockClient.showAchievements(null));
        step("listed", () -> mc.screen != null && mc.screen.getTitle().getContents() instanceof TranslatableContents title && title.getKey().equals("killclaude.achievement.title"), 10, () -> {
            shot("achievements");
            mc.screen.onClose();
            mc.pauseGame(false);
        });
        step("paused", () -> mc.screen instanceof PauseScreen, 10, () -> {
            shot("achievements_pause");
            press("killclaude.achievement.title");
        });
        step("from the pause menu", () -> mc.screen != null && !(mc.screen instanceof PauseScreen), 10, () -> {
            mc.screen.mouseScrolled(0, 0, 0, -40);
            shot("achievements_end");
            mc.screen.onClose();
            check(mc.screen instanceof PauseScreen, "the list did not lead back to the pause menu");
            mc.setScreen(null);
        });
        step("chat", HubSelfTest::inWorld, 5, () -> mc.setScreen(new net.minecraft.client.gui.screens.ChatScreen("")));
        step("chat open", () -> mc.screen != null, 10, () -> {
            shot("achievements_chat");
            mc.setScreen(null);
        });
        hanging("air_gapped", "unlock_half");
        hanging("cherry_pick", "unlock_earned");
        // The storekeeper's ledger: a page of items, and something that is not mine yet.
        server("to the desk", player -> {
            Vec3 desk = at.world(HubStorage.DESK);
            aim(player, desk.add(-2.5, EYE, -1), desk.add(0, 1.5, 0));
            check(Ledger.open(player), "the storekeeper keeps the ledger shut");
        });
        step("ledger", () -> mc.screen instanceof LedgerScreen, 20, () -> shot("ledger"));
        step("a gray one", () -> mc.screen instanceof LedgerScreen, 5, () -> {
            ((LedgerScreen) mc.screen).turn(LedgerScreen.Page.RARE_ITEMS);
            ((LedgerScreen) mc.screen).pick(false);
        });
        step("ledger gray", () -> mc.screen instanceof LedgerScreen, 5, () -> {
            shot("ledger_todo");
            scale(1);
        });
        // The ledger and a card on the wall are read at every size of the interface.
        step("ledger small", () -> mc.screen instanceof LedgerScreen, 5, () -> {
            shot("ledger_scale_1");
            scale(4);
        });
        step("ledger large", () -> mc.screen instanceof LedgerScreen, 5, () -> {
            shot("ledger_scale_4");
            scale(0);
            mc.screen.onClose();
        });
        // The kit teachers' screen, and taking a kit from it.
        server("to the kits", player -> {
            Vec3 stalls = at.world(HubKits.MIDDLE);
            aim(player, stalls.add(HubKits.TOWARDS.scale(3)).add(0, EYE, 0), stalls.add(HubKits.TOWARDS.scale(-4)).add(0, 1.5, 0));
            KitStall.open(player, StartingSet.BLADE);
        });
        step("kits", () -> mc.screen instanceof KitScreen, 20, () -> {
            shot("kits_screen");
            ((KitScreen) mc.screen).take(StartingSet.WAND);
        });
        step("kit taken", () -> mc.screen instanceof KitScreen open && open.mine() == StartingSet.WAND, 20, () -> {
            shot("kits_taken");
            mc.screen.onClose();
        });
        step("stalls", HubSelfTest::inWorld, 10, () -> shot("kits_stalls"));
        server("everything", player -> Profiles.change(player, Unlocked.PART, old -> old.and(Unlocks.all().keySet())));
        for (Site.Camera camera : site.cameras) if (camera.name().startsWith("hall_") && !camera.name().endsWith("t")) picture("all_" + camera.name(), site, camera.eye(), camera.look());
    }

    /** The museum, the log and the Keepers ({@code -Pland=keepsakes}): for a new player, a few runs in, and with everything. */
    private static void keepsakes() {
        Minecraft mc = Minecraft.getInstance();
        HubLayout at = HubLayout.LAND;
        Site site = Levels.get(at.id(true)).join();
        step("play", () -> mc.level == null && mc.getOverlay() == null && mc.screen instanceof TitleScreen, 40, () -> press("killclaude.menu.play"));
        throughTheLobby();
        step("awake", HubSelfTest::inWorld, 100, () -> {});
        server("to the land", player -> {
            // The profile outlives the save, also an earlier robot's.
            Profiles.change(player, Bestiary.PART, old -> Bestiary.NONE);
            Profiles.change(player, RunLog.PART, old -> RunLog.NONE);
            Profiles.change(player, Unlocked.PART, old -> Unlocked.NONE);
            Profiles.change(player, Worlds.PART, old -> Worlds.NONE);
            player.setGameMode(GameType.SPECTATOR);
            Hub.toLand(player, true);
        });
        step("there", () -> inWorld() && mc.player.level().dimension() == at.dimension(true), 60, () -> check(MyProfile.get(Bestiary.PART).kinds().isEmpty(), "somebody was met already"));
        // Arriving puts everybody on their feet.
        server("fly", player -> player.setGameMode(GameType.SPECTATOR));
        inside(site, "new_", "mus_west", "keep_in");
        server("a few runs", Examples::some);
        step("they know", () -> inWorld() && MyProfile.get(RunLog.PART).total() == 4, 5, () -> {});
        inside(site, "some_", "mus_west", "mus_gallery", "lh_in", "lh_hall", "keep_in");
        HubMuseum.Case first = HubMuseum.CASES.get(3);
        look("look_case", Vec3.atCenterOf(first.feet()), Vec3.atLowerCornerOf(first.faces().getNormal()), 2.6);
        server("everything", Examples::fill);
        step("all of it", () -> inWorld() && MyProfile.get(RunLog.PART).total() == 27, 5, () -> {});
        inside(site, "all_", "mus_front", "mus_in", "mus_west", "mus_east", "mus_up", "mus_gallery", "mus_north", "lh_in", "lh_hall", "keep_in", "keep_under");
        HubMuseum.Case boss = HubMuseum.GALLERY.get(12);
        look("look_boss", Vec3.atCenterOf(boss.feet()), Vec3.atLowerCornerOf(boss.faces().getNormal()), 1.4);
        // The curator's screen, as a click on him opens it.
        server("to the curator", player -> {
            player.setGameMode(GameType.ADVENTURE);
            Vec3 desk = Vec3.atBottomCenterOf(at.world(HubMuseum.DESK));
            aim(player, desk.add(-2, 0, 0), desk.add(0, EYE, 0));
            check(com.killclaude.world.hub.keepsakes.Curator.open(player), "the curator has nothing to show");
        });
        step("the bestiary", () -> mc.screen instanceof com.killclaude.world.hub.keepsakes.client.BestiaryScreen, 15, () -> shot("screen_met"));
        step("its bosses", () -> mc.screen instanceof com.killclaude.world.hub.keepsakes.client.BestiaryScreen, 15, () -> {
            ((com.killclaude.world.hub.keepsakes.client.BestiaryScreen) mc.screen).page(true);
        });
        step("its bosses seen", () -> mc.screen != null, 15, () -> {
            shot("screen_bosses");
            mc.screen.onClose();
        });
        server("fly again", player -> player.setGameMode(GameType.SPECTATOR));
        // The keeper's screen, as a click on him opens it.
        server("to the keeper", player -> {
            player.setGameMode(GameType.ADVENTURE);
            Vec3 log = Vec3.atCenterOf(at.world(HubLighthouse.LOG));
            aim(player, log.add(1.6, EYE - 0.5, 0), log);
            check(com.killclaude.world.hub.keepsakes.KeeperLog.open(player), "the keeper has nothing to show");
        });
        step("the log", () -> mc.screen instanceof com.killclaude.world.hub.keepsakes.client.LogScreen, 15, () -> shot("screen_log"));
        step("close it", () -> true, 1, () -> mc.setScreen(null));
        server("fly on", player -> player.setGameMode(GameType.SPECTATOR));
        inside(site, "home_", "keep_top");
        Vec3 keeper = Vec3.atBottomCenterOf(HubKeepers.SPOTS.getFirst()), in = Vec3.atBottomCenterOf(HubKeepers.MIDDLE).subtract(keeper).normalize();
        look("look_keeper", keeper.add(0, 1, 0), in, 2.6);
        step("he talks", HubSelfTest::inWorld, 40, () -> shot("keeper_talks"));
    }

    /** The Keepers' corner alone ({@code -Pland=keepers}): empty, with the first Keeper, and with all of them, who then talk. */
    private static void keepers() {
        Minecraft mc = Minecraft.getInstance();
        HubLayout at = HubLayout.LAND;
        Site site = Levels.get(at.id(true)).join();
        step("play", () -> mc.level == null && mc.getOverlay() == null && mc.screen instanceof TitleScreen, 40, () -> press("killclaude.menu.play"));
        throughTheLobby();
        step("awake", HubSelfTest::inWorld, 100, () -> {});
        server("to the land", player -> {
            Profiles.change(player, Bestiary.PART, old -> Bestiary.NONE);
            Profiles.change(player, RunLog.PART, old -> RunLog.NONE);
            Profiles.change(player, Worlds.PART, old -> Worlds.NONE);
            Profiles.change(player, com.killclaude.meta.Branches.PART, old -> com.killclaude.meta.Branches.NONE);
            player.setGameMode(GameType.SPECTATOR);
            Hub.toLand(player, true);
        });
        step("there", () -> inWorld() && mc.player.level().dimension() == at.dimension(true), 60, () -> {});
        server("fly", player -> player.setGameMode(GameType.SPECTATOR));
        inside(site, "new_", "keep_out", "keep_in");
        server("a few runs", Examples::some);
        step("they know", () -> inWorld() && MyProfile.get(Worlds.PART).hasBeaten(Layers.ROUTE.getFirst().getFirst()), 5, () -> {});
        inside(site, "some_", "keep_in", "keep_north");
        server("everything", Examples::fill);
        step("all of it", () -> inWorld() && Layers.ALL.stream().allMatch(layer -> MyProfile.get(Worlds.PART).hasBeaten(layer.id())), 5, () -> {});
        inside(site, "all_", "keep_out", "keep_in", "keep_north", "keep_south", "keep_top");
        check(HubKeepers.BAYS.size() == 5, "five bays");
        for (int bay : new int[] {0, 3, 4}) {
            HubKeepers.Bay b = HubKeepers.BAYS.get(bay);
            look("keeper_" + b.world(), b.point(2.5, 1, 2.5), b.point(2.5, 1, 6).subtract(b.point(2.5, 1, 2.5)), 2.6);
            for (int n = 1; n <= 3; n++) {
                int shot = n;
                step("they talk", HubSelfTest::inWorld, n == 1 ? 60 : 165, () -> shot("keeper_" + b.world() + "_" + shot));
            }
        }
    }

    private static void watch() {
        Minecraft mc = Minecraft.getInstance();
        HubLayout at = HubLayout.LAND;
        java.util.UUID[] me = new java.util.UUID[1];
        step("play", () -> mc.level == null && mc.getOverlay() == null && mc.screen instanceof TitleScreen, 40, () -> press("killclaude.menu.play"));
        throughTheLobby();
        Vec3 front = at.world(new Vec3(7.5, com.killclaude.rooms.content.hub.HubGate.BENCH.minY(), -86.5));
        var seat = at.world(new net.minecraft.core.BlockPos(7, com.killclaude.rooms.content.hub.HubGate.BENCH.minY(), -84));
        server("to the bench", player -> {
            me[0] = player.getUUID();
            player.teleportTo(player.serverLevel(), front.x + 5, front.y + 2, front.z - 3, Set.of(), 60, 20);
        });
        step("see it", HubSelfTest::inWorld, 60, () -> aimAt(seat));
        step("the bench", HubSelfTest::inWorld, 10, () -> shot("watch_bench"));
        for (boolean wants : new boolean[] {true, false, true}) {
            server("in front of it", player -> player.teleportTo(player.serverLevel(), front.x, front.y, front.z, Set.of(), 0, 20));
            step("aim", HubSelfTest::inWorld, 10, () -> aimAt(seat));
            step("sit down", HubSelfTest::inWorld, 5, HubSelfTest::click);
            step("sat", HubSelfTest::inWorld, 20, () -> check(com.killclaude.watch.Watchers.chose(me[0]) == wants, "a click with " + mc.player.getMainHandItem() + " in hand: watching is not " + wants));
        }
        step("said", HubSelfTest::inWorld, 5, () -> shot("watch_chosen"));
        server("somebody plays", player -> {
            Component problem = com.killclaude.dev.StandIn.play(player);
            check(problem == null, "the stand-in can't play: " + problem);
        });
        step("watching", () -> inWorld() && mc.player.level().dimension() == KcIds.RUN && mc.player.isSpectator(), 80, () -> shot("watch_run"));
        step("a while later", HubSelfTest::inWorld, 300, () -> shot("watch_later"));
        step("menu", HubSelfTest::inWorld, 5, () -> mc.pauseGame(false));
        step("back", () -> mc.screen != null, 10, () -> {
            shot("watch_menu");
            press("killclaude.watch.back.menu");
        });
        step("home", () -> inWorld() && at.dimension(false) == mc.player.level().dimension() && !RunManager.busy(), 60, () -> {
            check(!mc.player.isSpectator() && !mc.player.getInventory().isEmpty(), "came home as a spectator or with nothing");
            check(mc.getSingleplayerServer().getPlayerCount() == 1, "the stand-in is still here");
        });
    }

    private static void inside(Site site, String prefix, String... cameras) {
        for (Site.Camera camera : site.cameras) if (List.of(cameras).contains(camera.name())) picture(prefix + camera.name(), site, camera.eye(), camera.look());
    }

    /** From {@code far} in front of a spot of the land's plan, with the card it shows. */
    private static void look(String name, Vec3 spot, Vec3 out, double far) {
        Vec3 target = HubLayout.LAND.world(spot);
        server("go to " + name, player -> aim(player, target.add(out.normalize().scale(far)), target));
        step(name, () -> inWorld() && Minecraft.getInstance().levelRenderer.hasRenderedAllSections(), 25, () -> shot(name));
    }

    /** Stands before an item of the collection and looks at it. */
    private static void hanging(String item, String name) {
        // The items are only there once the game has loaded, so all of this waits.
        server("go to " + name, player -> {
            Catalogue.Shown shown = Catalogue.byId(item);
            HubStorage.Slot slot = HubStorage.Aisle.values()[shown.section().ordinal()].slots(Catalogue.of(shown.section()).size()).get(Catalogue.of(shown.section()).indexOf(shown));
            Vec3 spot = HubLayout.LAND.world(slot.at());
            Vec3 out = Vec3.atLowerCornerOf(slot.face().faces().getNormal()).scale(3);
            aim(player, spot.add(out).with(net.minecraft.core.Direction.Axis.Y, HubLayout.LAND.world(HubStorage.MIDDLE).y + EYE), spot);
        });
        step(name, () -> inWorld() && Minecraft.getInstance().levelRenderer.hasRenderedAllSections(), 30, () -> shot(name));
    }

    /**
     * Claude's study ({@code -Pland=study}): his offer at the gate, the way there, every console by a real click with a weapon in hand, the
     * page in the options in between, the graphs with made-up usage, and the bell with the pretend server. Nothing here costs money.
     */
    private static void study() {
        Minecraft mc = Minecraft.getInstance();
        HubLayout at = HubLayout.LAND;
        Setup setup = Setup.get();
        step("play", () -> mc.level == null && mc.getOverlay() == null && mc.screen instanceof TitleScreen, 40, () -> {
            setup.asked = setup.on = false;
            setup.provider = Setup.Provider.ANTHROPIC;
            setup.choice = Setup.Choice.NORMAL;
            setup.capRun = 1;
            setup.capMonth = 10;
            Keys.set(Address.ANTHROPIC, "");
            press("killclaude.menu.play");
        });
        throughTheLobby();
        step("the game's hub", HubSelfTest::inWorld, 100, () -> {});
        server("off to the finished land", player -> Hub.toLand(player, true));
        // The game's hub has a study too. Going down that one first would mean being fetched out of it, in the middle of something, once the other stands.
        step("the finished land", () -> inWorld() && mc.player.level().dimension() == at.dimension(true), 20, () -> {});
        server("down to the study", player -> Study.expect(player, true));
        step("in the study", () -> inWorld() && near(HubStudy.ARRIVE, 1.5) && StudyClient.shown() != null && mc.levelRenderer.hasRenderedAllSections(), 60, () -> {
            check(!StudyClient.shown().awake() && StudyClient.shown().example(), "it shows " + StudyClient.shown());
            shot("study_asleep");
        });
        use(HubStudy.Control.SWITCH, "study_no_key", () -> check(setup.on && StudyClient.shown().on() && !StudyClient.shown().awake(), "the lever: " + StudyClient.shown()));
        step("the lever is down", HubSelfTest::inWorld, 1, () -> check(mc.level.getBlockState(at.world(HubStudy.Control.SWITCH.at)).getValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED), "the lever didn't move"));
        aimAt(HubStudy.Control.KEY.at);
        step("use the lock", HubSelfTest::inWorld, 15, HubSelfTest::click);
        step("the page", () -> mc.screen instanceof ClaudeScreen, 10, () -> {
            shot("study_page");
            // As if typed there. The page and the room have one memory.
            Keys.set(Address.ANTHROPIC, PretendServer.KEY);
            cycle("killclaude.claude.choice");
            mc.screen.onClose();
        });
        step("the key is in", () -> inWorld() && StudyClient.shown().awake(), 20, () -> {
            check(setup.choice == Setup.Choice.BETTER && StudyClient.shown().choice() == 2, "the page says " + setup.choice + ", the room " + StudyClient.shown().choice());
            check(!StudyClient.shown().toString().contains("MARKED") && !StudyClient.shown().toString().contains("6789"), "the key was sent");
            shot("study_key");
        });
        use(HubStudy.Control.MODEL, "study_model", () -> check(setup.choice == Setup.Choice.CHEAP, "the model is " + setup.choice));
        use(HubStudy.Control.PROVIDER, "study_provider", () -> check(setup.provider == Setup.Provider.OPENAI_STYLE && StudyClient.shown().other(), "the provider is " + setup.provider));
        use(HubStudy.Control.PROVIDER, "study_provider_back", () -> check(setup.provider == Setup.Provider.ANTHROPIC, "the provider is " + setup.provider));
        use(HubStudy.Control.CAP_RUN, "study_cap_run", () -> check(setup.capRun == 2, "a run may cost " + setup.capRun));
        step("sneak", HubSelfTest::inWorld, 1, () -> mc.options.keyShift.setDown(true));
        use(HubStudy.Control.CAP_MONTH, "study_cap_month", () -> check(setup.capMonth == 5, "a month may cost " + setup.capMonth));
        step("stand up", HubSelfTest::inWorld, 1, () -> mc.options.keyShift.setDown(false));
        use(HubStudy.Control.BELL, "study_bell", () -> {});
        server("look at him", player -> aim(player, at.world(HubStudy.ARRIVE).add(0, EYE, 0), at.world(HubStudy.TABLE).getCenter().add(0, 2.6, 0)));
        step("he answers", () -> inWorld() && StudyClient.shown().bell() == StudyPayload.Bell.ANSWERED, 30, () -> shot("study_answer"));
        for (String name : List.of("days", "runs", "words")) {
            server("look at " + name, player -> aim(player, at.world(HubStudy.TABLE).getCenter().add(4.2, 1.6, 0.6), at.world(HubStudy.TABLE).getCenter().add(0, 1.7, 0)));
            step("see " + name, HubSelfTest::inWorld, 40, () -> shot("study_" + name));
            aimAt(HubStudy.TABLE);
            step("turn the page", HubSelfTest::inWorld, 10, HubSelfTest::click);
        }
        server("not made up", player -> Study.expect(player, false));
        step("nothing used yet", () -> inWorld() && !StudyClient.shown().example(), 30, () -> shot("study_empty"));
        server("a round with nothing", player -> player.setGameMode(GameType.SPECTATOR));
        Site site = Levels.get(at.id(true)).join();
        for (Site.Camera camera : site.cameras) if (camera.name().startsWith("study_")) picture("cam_" + camera.name(), site, camera.eye(), camera.look());
        server("down again", player -> {
            player.setGameMode(GameType.ADVENTURE);
            Study.go(player);
            Keys.set(Address.ANTHROPIC, "");
            setup.on = false;
        });
        use(HubStudy.Control.BACK, null, () -> {});
        step("at the gate", () -> inWorld() && mc.player.position().distanceTo(at.world(at.gateMiddle())) < 20, 60, () -> shot("study_gate"));
        server("up to him", player -> {
            Vec3 host = at.world(site.labels.get("host"));
            aim(player, host.add(0, EYE, 2.2), host.add(0, 1.5, 0));
        });
        step("somebody there", HubSelfTest::inWorld, 60, () -> {});
        talk("host");
        step("the offer", () -> mc.screen != null, 15, () -> {
            shot("study_offer");
            press("killclaude.study.offer.go");
        });
        step("back in the study", () -> inWorld() && near(HubStudy.ARRIVE, 1.5), 20, () -> check(setup.asked, "he would ask again"));
        use(HubStudy.Control.BACK, null, () -> {});
        server("to him again", player -> {
            Vec3 host = at.world(site.labels.get("host"));
            aim(player, host.add(0, EYE, 2.2), host.add(0, 1.5, 0));
        });
        step("he is there", HubSelfTest::inWorld, 60, () -> {});
        talk("host");
        step("no second offer", () -> true, 20, () -> check(mc.screen instanceof GateScreen, "he asked twice, or not for a run: " + mc.screen));
    }

    private static boolean near(Vec3 spot, double far) {
        return Minecraft.getInstance().player.position().distanceTo(HubLayout.LAND.world(spot)) < far;
    }

    /** Walks up to a console, looks at it and presses the mouse button. */
    private static void use(HubStudy.Control control, String picture, Runnable then) {
        aimAt(control.at);
        step("use " + control, HubSelfTest::inWorld, 15, HubSelfTest::click);
        step(control + " used", HubSelfTest::inWorld, 15, () -> {
            then.run();
            if (picture != null) shot(picture);
        });
    }

    private static void aimAt(net.minecraft.core.BlockPos block) {
        server("before " + block, player -> {
            Vec3 what = HubLayout.LAND.world(block).getCenter().add(0, block.equals(HubStudy.TABLE) ? 0.3 : -0.6, 0), middle = HubLayout.LAND.world(HubStudy.TABLE).getCenter();
            Vec3 in = block.equals(HubStudy.TABLE) ? new Vec3(1, 0, 0) : middle.subtract(what).multiply(1, 0, 1).normalize();
            Vec3 stand = new Vec3(what.x, middle.y - 0.5 + EYE, what.z).add(in.scale(block.equals(HubStudy.TABLE) ? 3.6 : 2.9));
            aim(player, stand, what);
        });
    }

    /** The mouse button itself, so that whatever listens to it gets its chance. */
    private static void click() {
        net.minecraft.client.KeyMapping.click(Minecraft.getInstance().options.keyUse.getKey());
    }

    private static void cycle(String key) {
        for (GuiEventListener widget : Minecraft.getInstance().screen.children()) {
            if (widget instanceof net.minecraft.client.gui.components.CycleButton<?> button && button.getMessage().getString().startsWith(net.minecraft.client.resources.language.I18n.get(key) + ":")) {
                button.onPress();
                return;
            }
        }
        check(false, "no button " + key);
    }

    /** From spot to spot, x and z in level coordinates. */
    private static void along(HubLayout at, double... xz) {
        for (int i = 0; i < xz.length; i += 2) walk(at.world(new Vec3(xz[i], 0, xz[i + 1])));
    }

    /** Everybody who lives there after the win. */
    private static void portraits(HubLayout at) {
        Levels.get(at.id(true)).join().labels.forEach((role, spot) -> {
            Vec3 look = switch (role) {
                case "baker", "librarian" -> new Vec3(1.5, 1.8, -3.5);
                case "stargazer" -> new Vec3(3.5, 1.8, 1.5);
                case "host", "gardener", "fisher" -> new Vec3(1, 1.8, 3.5);
                default -> null;
            };
            if (look == null) return;
            // They only turn up where somebody is near.
            server("go near " + role, player -> aim(player, at.world(spot).add(look), at.world(spot)));
            step("near", HubSelfTest::inWorld, 60, () -> {});
            portrait("who_" + role, role, look);
        });
    }

    /** Of somebody, wherever they have walked to. */
    private static void portrait(String name, String role, Vec3 from) {
        Minecraft mc = Minecraft.getInstance();
        server("find " + role, player -> {
            for (var entity : player.serverLevel().getAllEntities()) {
                if (entity instanceof ClaudeEntity claude && claude.role().equals(role)) aim(player, claude.position().add(from), claude.position().add(0, 1.1, 0));
            }
        });
        step(name, () -> inWorld() && mc.levelRenderer.hasRenderedAllSections(), 30, () -> shot(name));
    }

    private static void aim(ServerPlayer player, Vec3 from, Vec3 at) {
        Vec3 d = at.subtract(from);
        player.teleportTo(player.serverLevel(), from.x, from.y - EYE, from.z, Set.of(),
                (float) Math.toDegrees(Math.atan2(-d.x, d.z)), (float) -Math.toDegrees(Math.atan2(d.y, d.horizontalDistance())));
    }

    private static void picture(String name, Site site, Vec3 eye, Vec3 at) {
        server("go to " + name, player -> aim(player, site.world(eye), site.world(at)));
        step(name, () -> inWorld() && Minecraft.getInstance().levelRenderer.hasRenderedAllSections(), 50, () -> shot(name));
    }

    /** Everybody who should live here turns up. They come once the ground around them is awake, which takes a slow machine a while. */
    private static void people(ResourceKey<Level> dimension, int expected) {
        Minecraft mc = Minecraft.getInstance();
        step(expected + " people in " + dimension.location(), () -> {
            if (!inWorld() || mc.player.level().dimension() != dimension) return false;
            int[] n = {0};
            mc.getSingleplayerServer().submit(() -> {
                for (var entity : mc.getSingleplayerServer().getLevel(dimension).getAllEntities()) if (entity instanceof ClaudeEntity claude && RESIDENTS.contains(claude.role())) n[0]++;
            }).join();
            return n[0] == expected;
        }, 20, () -> {});
    }

    private static void talk(String role) {
        Minecraft mc = Minecraft.getInstance();
        boolean[] rang = new boolean[1];
        // He may be anywhere. When he comes for the bell, that is as good as a click.
        if (role.equals("host")) {
            step("is he there", HubSelfTest::inWorld, 10, () -> rang[0] = !reaches(role));
            server("the bell", player -> {
                if (rang[0]) HubClaude.ring(player);
            });
            // His first words may come with a screen.
            step("he is", () -> !rang[0] || reaches(role), 30, () -> {});
        }
        step("talk to " + role, () -> rang[0] || inWorld(), 10, () -> {
            if (rang[0]) return;
            ClaudeEntity claude = find(role);
            check(claude != null, "nobody called " + role);
            if (claude == null) return;
            check(reaches(role), "too far from " + role + ": " + mc.player.position());
            mc.gameMode.interact(mc.player, claude, InteractionHand.MAIN_HAND);
        });
    }

    private static ClaudeEntity find(String role) {
        for (var entity : Minecraft.getInstance().level.entitiesForRendering()) if (entity instanceof ClaudeEntity claude && claude.skin().equals(role)) return claude;
        return null;
    }

    private static boolean reaches(String role) {
        ClaudeEntity claude = find(role);
        return claude != null && Minecraft.getInstance().player.canInteractWithEntity(claude, 0);
    }

    private static void walk(Vec3 to) {
        walkUntil(to, () -> to.subtract(Minecraft.getInstance().player.position()).horizontalDistance() < 0.7);
    }

    /** With the real movement keys, jumping when something is in the way. */
    private static void walkUntil(Vec3 to, BooleanSupplier there) {
        Minecraft mc = Minecraft.getInstance();
        step("walk to " + to, () -> {
            if (there.getAsBoolean()) return true;
            if (!inWorld()) return false;
            LocalPlayer player = mc.player;
            Vec3 d = to.subtract(player.position());
            player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
            player.setXRot(0);
            mc.options.keyUp.setDown(true);
            mc.options.keySprint.setDown(true);
            mc.options.keyJump.setDown(player.horizontalCollision);
            stuck = player.position().distanceToSqr(last) < 1e-4 ? stuck + 1 : 0;
            last = player.position();
            if (stuck == 100) check(false, "stuck at " + last + " on the way to " + to);
            return false;
        }, 1, () -> {
            mc.options.keyUp.setDown(false);
            mc.options.keySprint.setDown(false);
            mc.options.keyJump.setDown(false);
            stuck = 0;
        });
    }

    /** M, and a click on one of the places on the map. */
    private static void travel(Site site, String id) {
        Minecraft mc = Minecraft.getInstance();
        int place = site.places.stream().map(Site.Place::id).toList().indexOf(id);
        step("open the map", HubSelfTest::inWorld, 5, () -> net.minecraft.client.KeyMapping.click(dev.diorama.DioramaClient.OPEN_MAP.getKey()));
        step("the map", () -> mc.screen != null, 40, () -> Minimap.point(place));
        step("point at " + id, () -> mc.screen != null, 10, () -> shot("map_" + id));
        step("click " + id, () -> mc.screen != null, 5, () -> check(Minimap.click(place), id + " can't be clicked on the map"));
        step("at " + id, HubSelfTest::inWorld, 40, () -> {
            double off = site.world(site.places.get(place).way()).distanceTo(mc.player.position());
            check(off < 6, "a click on " + id + " led " + off + " blocks from it");
            shot("travel_" + id);
        });
    }

    private static void server(String name, Consumer<ServerPlayer> what) {
        Minecraft mc = Minecraft.getInstance();
        step(name, HubSelfTest::inWorld, 5, () -> mc.getSingleplayerServer().execute(() -> what.accept(mc.getSingleplayerServer().getPlayerList().getPlayers().getFirst())));
    }

    private static void step(String name, BooleanSupplier until, int settle, Runnable then) {
        STEPS.add(new Step(name, until, settle, then));
    }

    private static boolean inWorld() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.screen == null && mc.hasSingleplayerServer();
    }

    private static void tick() {
        Step step = STEPS.peek();
        if (step == null) return;
        if (!step.until().getAsBoolean()) {
            settled = 0;
            if (++waited > TIMEOUT) {
                check(false, "timed out at '" + step.name() + "', at " + last + ", screen " + Minecraft.getInstance().screen);
                finish();
            }
            return;
        }
        if (++settled < step.settle()) return;
        waited = settled = 0;
        STEPS.poll();
        KillClaude.LOGGER.info("[hubTest] {}", step.name());
        step.then().run();
        if (STEPS.isEmpty()) finish();
    }

    private static void finish() {
        STEPS.clear();
        KillClaude.LOGGER.info("[hubTest] {}", failed ? "FAIL" : "PASS");
        Minecraft.getInstance().stop();
    }

    private static void press(String key) {
        for (GuiEventListener widget : Minecraft.getInstance().screen.children()) {
            if (widget instanceof AbstractButton button && button.getMessage().getContents() instanceof TranslatableContents t && t.getKey().equals(key)) {
                button.onPress();
                return;
            }
        }
        check(false, "no button " + key);
    }

    private static void check(boolean ok, String problem) {
        if (ok) return;
        failed = true;
        KillClaude.LOGGER.error("[hubTest] FAIL {}", problem);
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), text -> {});
    }
}
