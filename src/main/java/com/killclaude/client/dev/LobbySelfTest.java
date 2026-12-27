package com.killclaude.client.dev;

import com.killclaude.KillClaude;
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
 * picks a set and readies up, and the host starts. Each logs {@code Lobby self-test: PASS} or what went wrong,
 * saves screenshots and closes itself.
 */
public final class LobbySelfTest {
    private LobbySelfTest() {}

    private static final String ROLE = System.getProperty("killclaude.dev.lobbySelfTest", "");
    private static final boolean HOST = ROLE.equals("host");
    private static final String ADDRESS = System.getProperty("killclaude.dev.lobbyAddress", "");
    private static final int TIMEOUT_TICKS = 20 * 180;

    private static List<LobbyPayload.Member> members = List.of();
    private static String temperature = "";
    private static boolean entered;
    private static int menuTicks, ticks, step, stepTicks, earlyStarts;

    public static void init() {
        if (ROLE.isEmpty()) return;
        Consumer<LobbyPayload> real = KcNetwork.onLobby;
        KcNetwork.onLobby = payload -> {
            real.accept(payload);
            members = payload.members();
            if (!payload.temperature().isEmpty()) temperature = payload.temperature();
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
                    if (members.size() == 2 && !temperature.equals("hot") && stepTicks % 20 == 0) send(new LobbyActionPayload(Action.TEMPERATURE, "hot"));
                    if (members.size() == 2 && guestReady() && stepTicks > 60) next(mc, "ready");
                } else if (members.size() == 2 && stepTicks > 60) {
                    send(new LobbyActionPayload(Action.CHOOSE, "wand"));
                    // The host's choice, so this must do nothing.
                    send(new LobbyActionPayload(Action.TEMPERATURE, "cool"));
                    next(mc, "arrived");
                }
            }
            case 2 -> {
                if (stepTicks < 60) return;
                if (!temperature.equals("hot")) {
                    finish(mc, "FAIL: the host picked hot and it is " + temperature);
                    return;
                }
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
                // The guest leaves first, so it isn't thrown out by the host closing.
                if (stepTicks > (HOST ? 200 : 40)) finish(mc, "PASS, invite state " + InviteLink.state() + " " + InviteLink.address());
            }
            default -> {}
        }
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
