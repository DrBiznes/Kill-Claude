package com.killclaude.client.dev;

import com.killclaude.KillClaude;
import com.killclaude.KcIds;
import com.killclaude.ai.model.Setup;
import com.killclaude.net.GateActionPayload;
import com.killclaude.net.GatePayload;
import com.killclaude.net.GatePayload.Phase;
import com.killclaude.rooms.content.hub.HubGate;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.world.hub.ClaudeEntity;
import com.killclaude.world.hub.gate.client.GateClient;
import com.killclaude.world.hub.gate.client.GateScreen;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;
import com.killclaude.sound.client.MenuMusic;
import com.killclaude.lobby.client.InviteLink;
import com.killclaude.lobby.client.LobbyClient;
import com.killclaude.lobby.LobbyStage;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.LobbyActionPayload;
import com.killclaude.net.LobbyActionPayload.Action;
import com.killclaude.net.LobbyPayload;
import com.killclaude.world.hub.Hub;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Robot clients go through the invite lobby together ({@code gradlew runLobbyHost} and
 * {@code runLobbyGuest}, docs/LOBBY.md): the host opens it, the guest joins over this machine's network,
 * picks a set, the host presses Play, and then the guest does. The host shows its moves ({@link MovesSeen}). Then the host calls a run at the hub's gate, the guest readies up with the key from
 * the landing, and the gate takes both (docs/HUB.md §8a). There the guest drops out and
 * comes back. A third, {@code runLobbyLate}, may join while the run is on, and watches. Each logs {@code Lobby self-test: PASS} or what went wrong,
 * saves screenshots and closes itself.
 */
public final class LobbySelfTest {
    private LobbySelfTest() {}

    private static final String ROLE = System.getProperty("killclaude.dev.lobbySelfTest", "");
    private static final boolean HOST = ROLE.equals("host");
    private static final String ADDRESS = System.getProperty("killclaude.dev.lobbyAddress", "");
    private static final int TIMEOUT_TICKS = 20 * 900;

    private static List<LobbyPayload.Member> members = List.of();
    private static int seat, shown, alone, empty, called, standing, leaving;
    /** The guest has picked something: its game may remember the wand from last time. */
    private static boolean picking;
    private static boolean left, calledOff, looked;
    private static boolean entered;
    private static int menuTicks, ticks, step, stepTicks;

    public static void init() {
        if (ROLE.isEmpty()) return;
        Consumer<LobbyPayload> real = KcNetwork.onLobby;
        KcNetwork.onLobby = payload -> {
            real.accept(payload);
            members = payload.members();
            picking |= members.size() == 2 && members.get(1).set().equals("revolver");
        };
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick(Minecraft.getInstance()));
    }

    /** The way a player gets there: Multiplayer for the host, Join a friend and the address for the guest. */
    private static void throughMenu(Minecraft mc) {
        if (mc.getOverlay() != null || ++menuTicks % 20 != 0) return;
        if (mc.screen instanceof AccessibilityOnboardingScreen) {
            mc.screen.onClose();  // a fresh game folder's welcome screen
        } else if (HOST) {
            if (mc.screen instanceof TitleScreen && press(mc, "killclaude.menu.multiplayer")) entered = true;
        } else if (mc.screen instanceof TitleScreen) {
            press(mc, "killclaude.menu.join");
        } else if (mc.screen != null) {
            for (GuiEventListener widget : mc.screen.children()) {
                if (!(widget instanceof EditBox box)) continue;
                box.setValue(ADDRESS);
                entered = press(mc, "killclaude.menu.join.go");
                return;
            }
        }
    }

    private static boolean press(Minecraft mc, String key) {
        for (GuiEventListener widget : List.copyOf(mc.screen.children())) {
            if (widget instanceof AbstractButton button && button.active
                    && button.getMessage().getContents() instanceof TranslatableContents text && text.getKey().equals(key)) {
                button.onPress();
                return true;
            }
        }
        return false;
    }

    private static void tick(Minecraft mc) {
        mc.options.pauseOnLostFocus = false;
        if (++ticks > TIMEOUT_TICKS) {
            finish(mc, "FAIL: stuck at step " + step + " with " + members);
            return;
        }
        if (!entered) throughMenu(mc);
        if (mc.player == null || mc.level == null) return;
        stepTicks++;
        if (ROLE.equals("late")) {
            late(mc);
            return;
        }
        if (step == 3 && stepTicks < 60 && stepTicks % 6 == 0) Screenshot.grab(mc.gameDirectory, "lobby_" + ROLE + "_flight_" + stepTicks / 6 + ".png", mc.getMainRenderTarget(), message -> {});
        boolean inLobby = LobbyClient.waiting();
        switch (step) {
            case 0 -> {
                if (!inLobby || members.isEmpty() || stepTicks <= 100) return;
                // A robot is through the menu before its song begins, and then the next one is seconds away.
                if (MenuMusic.track() == null && stepTicks < 400) return;
                if (MenuMusic.track() == null) finish(mc, "FAIL: no menu music in the lobby");
                else next(mc, "alone");
            }
            case 1 -> {
                if (HOST) {
                    if (picking && members.size() == 2 && members.get(1).set().equals("wand") && stepTicks > 60) next(mc, "chosen");
                } else if (stepTicks == 20) {
                    send(new LobbyActionPayload(Action.CHOOSE, "revolver"));
                } else if (seat == 0 && members.size() == 2 && stepTicks > 30) {
                    // Sits out, and the row is the host's alone.
                    send(new LobbyActionPayload(Action.WATCH, mc.player.getUUID()));
                    seat = 1;
                } else if (seat == 1 && members.size() == 1 && inLobby) {
                    Screenshot.grab(mc.gameDirectory, "lobby_guest_watching.png", mc.getMainRenderTarget(), message -> {});
                    send(new LobbyActionPayload(Action.SIT, mc.player.getUUID()));
                    seat = 2;
                } else if (seat == 2 && members.size() == 2 && stepTicks > 80) {
                    send(new LobbyActionPayload(Action.CHOOSE, "wand"));
                    // Before the host has gone, so this must do nothing.
                    send(new LobbyActionPayload(Action.PLAY));
                    next(mc, "arrived");
                }
            }
            case 2 -> {
                if (!inLobby) finish(mc, "FAIL: let go before the host");
                if (HOST ? stepTicks < 60 : members.size() != 1 || ++alone < 60) return;
                if (!press(mc, "killclaude.lobby.button.play")) finish(mc, "FAIL: no Play");
                next(mc, "play");
            }
            case 3 -> {
                if (inLobby || LobbyClient.filming() || stepTicks < 60 || !members.isEmpty()) return;
                if (!Hub.isHub(mc.level) || Math.abs(mc.player.getZ() - LobbyStage.spot(LobbyStage.ALONE).z) > 0.1 || Math.abs(Mth.wrapDegrees(mc.player.getYRot() - LobbyStage.GO_YAW)) > 1)
                    finish(mc, "FAIL: not where they waited, facing the hub: " + mc.player.position() + ", yaw " + mc.player.getYRot());
                else if (mc.getCameraEntity() != mc.player) finish(mc, "FAIL: the camera was not given back");
                else if (MenuMusic.track() != null) finish(mc, "FAIL: the menu music plays on after the lobby");
                else next(mc, "released");
            }
            case 4 -> {
                if (HOST && shown < MovesSeen.LENGTH) {
                    MovesSeen.show(mc, ++shown);
                    stepTicks = 0;
                } else if (HOST) atTheGate(mc);
                else fromTheLanding(mc);
            }
            case 5 -> {
                if (HOST) {
                    // Until the others have done what they came for and left. A third game takes a while to start.
                    empty = mc.getSingleplayerServer().getPlayerCount() > 1 ? 0 : empty + 1;
                    if (stepTicks > 1600 && empty > 300) finish(mc, "PASS, invite state " + InviteLink.state() + " " + InviteLink.address());
                } else if (stepTicks > 100) {
                    // Loses the connection, and joins again.
                    next(mc, "dropping out");
                    entered = false;
                    mc.level.disconnect();
                    mc.disconnect(new TitleScreen());
                }
            }
            case 6 -> {
                if (inLobby) finish(mc, "FAIL: has to pick again on the way back into the run");
                if (mc.level.dimension() == KcIds.RUN && !mc.player.isSpectator() && stepTicks > 60) finish(mc, "PASS");
            }
            default -> {}
        }
    }

    /** Comes while the others are in a run: picks what to play next, and watches until then. */
    private static void late(Minecraft mc) {
        if (step == 0 && LobbyClient.waiting() && mc.screen != null && stepTicks > 100) {
            send(new LobbyActionPayload(Action.CHOOSE, "revolver"));
            next(mc, "late");
        } else if (step == 1 && stepTicks == 20) {
            if (!press(mc, "killclaude.lobby.button.watch")) finish(mc, "FAIL: no button to watch the run");
            next(mc, "watch");
        } else if (step == 2 && mc.level.dimension() == KcIds.RUN && mc.player.isSpectator() && stepTicks > 100) {
            next(mc, "watching");
            finish(mc, "PASS");
        }
    }

    /** Asks Claude, picks hot, says yes, and sees that nobody leaves before the guest is ready. */
    private static void atTheGate(Minecraft mc) {
        GatePayload gate = GateClient.now();
        if (stepTicks == 1) {
            Setup.get().asked = true;
            MinecraftServer server = mc.getSingleplayerServer();
            server.execute(() -> {
                Vec3 at = HubLayout.LAND.world(HubGate.HOST).add(-3, 0, 3);
                server.getPlayerList().getPlayer(mc.player.getUUID()).teleportTo(at.x, at.y, at.z);
            });
        }
        if (stepTicks >= 100 && stepTicks % 40 == 0 && gate.phase() == Phase.QUIET && !(mc.screen instanceof GateScreen) && called == 0) {
            for (var entity : mc.level.entitiesForRendering()) {
                if (entity instanceof ClaudeEntity claude && claude.skin().equals("host")) mc.gameMode.interact(mc.player, claude, InteractionHand.MAIN_HAND);
            }
        }
        if (mc.screen instanceof GateScreen && called == 0 && stepTicks % 40 == 20) {
            if (gate.members().size() != 2) finish(mc, "FAIL: the start screen shows " + gate.members());
            else if (!gate.temperature().equals("hot")) press(mc, "killclaude.temperature.hot");
            else {
                shot(mc, "gate_screen");
                if (!press(mc, "killclaude.gate.button.yes")) press(mc, "killclaude.gate.button.start");
            }
        }
        together(mc, gate);
    }

    /** Stays where it is, and presses the key two seconds after the run stands. */
    private static void fromTheLanding(Minecraft mc) {
        GatePayload gate = GateClient.now();
        if (gate.phase() == Phase.QUIET && called == 0 && !left) MovesSeen.watch(mc);
        if (gate.phase() == Phase.CALLED && called == 1 && !looked) {
            looked = true;
            String missing = MovesSeen.missing();
            if (missing != null) finish(mc, "FAIL: " + missing);
        }
        if (gate.phase() == Phase.CALLED && called == 5) GateClient.send(new GateActionPayload(GateActionPayload.Action.GO_NOW));
        if (standing == 60) net.minecraft.client.KeyMapping.click(GateClient.READY.getKey());
        together(mc, gate);
    }

    private static void together(Minecraft mc, GatePayload gate) {
        if (gate.phase() == Phase.CALLED) {
            called++;
            if (gate.built() >= 100) standing++;
            if (called == 60) shot(mc, "gate_building");
            if (standing == 40) shot(mc, "gate_waiting");
            // Changes its mind once with the world half built, and then asks again: nothing of the first may be left.
            if (HOST && !calledOff && gate.built() > 30) {
                calledOff = true;
                GateClient.send(new GateActionPayload(GateActionPayload.Action.CALL_OFF));
            }
        } else if (gate.phase() == Phase.QUIET && called > 0 && !left && mc.level.dimension() != KcIds.RUN) {
            called = standing = 0;
        }
        if (gate.phase() == Phase.LEAVING) {
            if (!left && standing < 50) finish(mc, "FAIL: the gate left before the guest was ready");
            left = true;
            if (++leaving % 12 == 0) shot(mc, "gate_leaving_" + leaving / 12);
        }
        if (mc.level.dimension() != KcIds.RUN || mc.screen != null || !left) return;
        if (!mc.player.getInventory().contains(StartingSet.byId(HOST ? "blade" : "wand").startingItems().getFirst())) finish(mc, "FAIL: in the run with " + mc.player.getInventory().items);
        else next(mc, "in the run");
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "lobby_" + ROLE + "_" + name + ".png", mc.getMainRenderTarget(), message -> {});
    }

    private static void send(LobbyActionPayload payload) {
        PacketDistributor.sendToServer(payload);
    }

    private static void next(Minecraft mc, String shot) {
        Screenshot.grab(mc.gameDirectory, "lobby_" + ROLE + "_" + step + "_" + shot + ".png", mc.getMainRenderTarget(), message -> {});
        KillClaude.LOGGER.info("Lobby self-test: {} done, {}", shot, members);
        step++;
        stepTicks = 0;
    }

    private static void finish(Minecraft mc, String result) {
        if (step < 0) return;
        KillClaude.LOGGER.info("Lobby self-test: {}", result);
        step = -1;
        ticks = Integer.MIN_VALUE;
        mc.stop();
    }
}
