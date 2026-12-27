package com.killclaude.client.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.lobby.client.InviteLink;
import com.killclaude.net.KcNetwork;
import com.killclaude.net.LobbyActionPayload;
import com.killclaude.net.LobbyActionPayload.Action;
import com.killclaude.net.LobbyPayload;
import com.killclaude.world.Home;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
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
    private static final int TIMEOUT_TICKS = 20 * 240;

    private static List<LobbyPayload.Member> members = List.of();
    private static boolean opened;
    private static int ticks, step, stepTicks;

    public static void init() {
        if (ROLE.isEmpty()) return;
        Consumer<LobbyPayload> real = KcNetwork.onLobby;
        KcNetwork.onLobby = payload -> {
            real.accept(payload);
            members = payload.members();
        };
        if (HOST) {
            NeoForge.EVENT_BUS.addListener((ScreenEvent.Init.Post event) -> {
                if (opened || !(event.getScreen() instanceof TitleScreen)) return;
                opened = true;
                Minecraft.getInstance().tell(LobbySelfTest::openHome);
            });
        }
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick(Minecraft.getInstance()));
    }

    private static void openHome() {
        Minecraft mc = Minecraft.getInstance();
        Home.setDoor(Home.Door.LOBBY);
        if (mc.getLevelSource().levelExists(Home.SAVE_ID)) {
            mc.createWorldOpenFlows().openWorld(Home.SAVE_ID, () -> mc.setScreen(new TitleScreen()));
            return;
        }
        LevelSettings settings = new LevelSettings("Kill Claude", GameType.ADVENTURE, false, Difficulty.NORMAL, false, new GameRules(),
                WorldDataConfiguration.DEFAULT);
        mc.createWorldOpenFlows().createFreshLevel(Home.SAVE_ID, settings, new WorldOptions(0L, false, false),
                registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(Home.PRESET).value().createWorldDimensions(),
                mc.screen);
    }

    private static void tick(Minecraft mc) {
        mc.options.pauseOnLostFocus = false;
        if (++ticks > TIMEOUT_TICKS) {
            finish(mc, "FAIL: stuck at step " + step + " with " + members);
            return;
        }
        if (mc.player == null || mc.level == null) return;
        stepTicks++;
        boolean inLobby = mc.level.dimension() == KcIds.LOBBY;
        switch (step) {
            case 0 -> {
                if (inLobby && !members.isEmpty() && stepTicks > 100) next(mc, "alone");
            }
            case 1 -> {
                if (HOST) {
                    // A start while the guest is still choosing must be refused.
                    if (members.size() == 2 && !guestReady()) send(new LobbyActionPayload(Action.START));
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
                if (inLobby || stepTicks < 60 || !members.isEmpty()) return;
                if (mc.getCameraEntity() != mc.player) finish(mc, "FAIL: the camera was not given back");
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
