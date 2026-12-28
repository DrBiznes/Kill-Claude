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
 * Two robot clients go through the invite lobby together ({@code gradlew runLobbyHost} and
 * {@code runLobbyGuest}, docs/LOBBY.md): the host opens it, the guest joins over this machine's network,
 * picks a set and readies up, and the host starts. Then the host calls a run at the hub's gate, the guest readies up with the key from
 * the landing, and the gate takes both (docs/HUB.md §8a). Each logs {@code Lobby self-test: PASS} or what went wrong,
 * saves screenshots and closes itself.
 */
public final class LobbySelfTest {
    private LobbySelfTest() {}

    private static final String ROLE = System.getProperty("killclaude.dev.lobbySelfTest", "");
    private static final boolean HOST = ROLE.equals("host");
    private static final String ADDRESS = System.getProperty("killclaude.dev.lobbyAddress", "");
    private static final int TIMEOUT_TICKS = 20 * 900;

    private static List<LobbyPayload.Member> members = List.of();
    private static int called, standing, leaving;
    private static boolean left, calledOff;
    private static boolean entered;
    private static int menuTicks, ticks, step, stepTicks, earlyStarts;

    public static void init() {
        if (ROLE.isEmpty()) return;
        Consumer<LobbyPayload> real = KcNetwork.onLobby;
        KcNetwork.onLobby = payload -> {
            real.accept(payload);
            members = payload.members();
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
                    // A start while the guest is still choosing must be refused. Only at first: a late one could arrive just after they are ready.
                    if (members.size() == 2 && !guestReady() && earlyStarts++ < 5) send(new LobbyActionPayload(Action.START));
                    if (members.size() == 2 && guestReady() && stepTicks > 60) next(mc, "ready");
                } else if (members.size() == 2 && stepTicks > 60) {
                    send(new LobbyActionPayload(Action.CHOOSE, "wand"));
                    next(mc, "arrived");
                }
            }
            case 2 -> {
                if (stepTicks < 60) return;
                if (HOST) {
                    if (!members.get(1).set().equals("wand")) finish(mc, "FAIL: the guest's set is " + members.get(1).set());
                    else send(new LobbyActionPayload(Action.START));
                } else {
                    // Not a host, so this must do nothing.
                    send(new LobbyActionPayload(Action.START));
                    send(new LobbyActionPayload(Action.READY));
                }
                next(mc, "chosen");
            }
            case 3 -> {
                if (inLobby || LobbyClient.filming() || stepTicks < 60 || !members.isEmpty()) return;
                if (!Hub.isHub(mc.level) || Math.abs(mc.player.getZ() - LobbyStage.spot(0, 1).z) > 0.1 || Math.abs(Mth.wrapDegrees(mc.player.getYRot() - LobbyStage.GO_YAW)) > 1)
                    finish(mc, "FAIL: not where they waited, facing the hub: " + mc.player.position() + ", yaw " + mc.player.getYRot());
                else if (mc.getCameraEntity() != mc.player) finish(mc, "FAIL: the camera was not given back");
                else if (MenuMusic.track() != null) finish(mc, "FAIL: the menu music plays on after the lobby");
                else next(mc, "released");
            }
            case 4 -> {
                if (HOST) atTheGate(mc);
                else fromTheLanding(mc);
            }
            case 5 -> {
                // The guest leaves first, so it isn't thrown out by the host closing.
                if (stepTicks > (HOST ? 200 : 100)) finish(mc, "PASS, invite state " + InviteLink.state() + " " + InviteLink.address());
            }
            default -> {}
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

    private static boolean guestReady() {
        return members.stream().anyMatch(member -> !member.host() && member.ready());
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
