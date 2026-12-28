package com.killclaude.client.dev;

import com.killclaude.KillClaude;
import net.neoforged.neoforge.network.PacketDistributor;
import com.killclaude.net.LobbyPayload;
import com.killclaude.net.LobbyActionPayload;
import com.killclaude.lobby.client.LobbyClient;
import com.killclaude.meta.Profiles;
import com.killclaude.meta.Worlds;
import com.killclaude.meta.client.MyProfile;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Two real games in one hub ({@code gradlew runProfileHost} and {@code runProfileGuest}, docs/dev/PROFILE.md): the guest earns
 * something at the host's, leaves, opens their own game and still has it. Each logs {@code [profiletest] PASS} or what went
 * wrong, and closes itself.
 */
public final class ProfileSelfTest {
    private ProfileSelfTest() {}

    private static final String ROLE = System.getProperty("killclaude.dev.profileSelfTest", "");
    private static final int PORT = 25592;
    private static final int TIMEOUT_TICKS = 20 * 240;
    private static final String WORLD = "terraces";
    private static final int GUEST_SECONDS = 4321, HOST_SECONDS = 77;

    private static int ticks, step, stepTicks;
    /** What this player had before: the test may run twice in one folder. */
    private static Worlds.World before = Worlds.World.NEW;
    private static volatile String problem = "";
    private static volatile boolean serverDone;

    public static void init() {
        if (!ROLE.isEmpty()) NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick(Minecraft.getInstance()));
    }

    private static void tick(Minecraft mc) {
        if (step < 0) return;
        mc.options.pauseOnLostFocus = false;
        stepTicks++;
        if (!problem.isEmpty()) finish(mc, "FAIL: " + problem);
        else if (++ticks > TIMEOUT_TICKS) finish(mc, "FAIL: stuck at step " + step + ", screen " + mc.screen);
        else if (mc.getOverlay() == null && mc.screen instanceof AccessibilityOnboardingScreen) mc.screen.onClose();
        else if (LobbyClient.waiting() && LobbyClient.go() != LobbyPayload.Go.WAIT && stepTicks % 20 == 0) PacketDistributor.sendToServer(new LobbyActionPayload(LobbyActionPayload.Action.PLAY));
        else if (ROLE.equals("host")) host(mc);
        else guest(mc);
    }

    private static void host(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        switch (step) {
            case 0 -> {
                before = MyProfile.get(Worlds.PART).get(WORLD);
                play(mc);
            }
            case 1 -> {
                if (!inWorld(mc) || server == null || stepTicks < 60) return;
                server.setUsesAuthentication(false);
                KillClaude.LOGGER.info("[profiletest] open to the guest: {}", server.publishServer(GameType.ADVENTURE, false, PORT));
                server.execute(() -> Worlds.played(mc.player.getUUID(), WORLD, HOST_SECONDS));
                next("open");
            }
            case 2 -> {
                // First, because the guest leaves as soon as it has everything.
                if (serverDone) {
                    next("given");
                    return;
                }
                if (server.getPlayerCount() < 2 || stepTicks % 20 != 0) return;
                server.execute(() -> {
                    ServerPlayer guest = guestOn(server);
                    if (serverDone || guest == null || !Profiles.ready(guest)) return;
                    serverDone = true;
                    Worlds.visit(guest.getUUID(), WORLD, UUID.randomUUID());
                    Worlds.beaten(guest.getUUID(), WORLD);
                    Worlds.played(guest.getUUID(), WORLD, GUEST_SECONDS);
                });
            }
            case 3 -> {
                if (server.getPlayerCount() > 1) return;
                Worlds.World now = MyProfile.get(Worlds.PART).get(WORLD);
                boolean ok = now.seconds() == before.seconds() + HOST_SECONDS && now.visits() == before.visits() && now.beaten() == before.beaten();
                finish(mc, ok ? "PASS, the host has only their own" : "FAIL: the host has " + MyProfile.get(Worlds.PART));
            }
            default -> {}
        }
    }

    private static ServerPlayer guestOn(IntegratedServer server) {
        return server.getPlayerList().getPlayers().stream().filter(p -> !server.isSingleplayerOwner(p.getGameProfile())).findFirst().orElse(null);
    }

    private static void guest(Minecraft mc) {
        switch (step) {
            case 0 -> {
                if (mc.player != null) {
                    next("joined");
                } else if (mc.getOverlay() == null && stepTicks % 100 == 0 && (mc.screen instanceof TitleScreen || mc.screen instanceof DisconnectedScreen)) {
                    before = MyProfile.get(Worlds.PART).get(WORLD);
                    String address = "localhost:" + PORT;
                    ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(address), new ServerData("Kill Claude", address, ServerData.Type.OTHER), false, null);
                }
            }
            case 1 -> {
                if (!earned(MyProfile.get(Worlds.PART).get(WORLD))) return;
                mc.level.disconnect();
                mc.disconnect(new GenericMessageScreen(net.minecraft.network.chat.Component.empty()));
                mc.setScreen(new TitleScreen());
                next("earned, and left");
            }
            case 2 -> {
                if (!earned(MyProfile.get(Worlds.PART).get(WORLD))) problem = "in the menu it is " + MyProfile.get(Worlds.PART);
                play(mc);
            }
            case 3 -> {
                IntegratedServer server = mc.getSingleplayerServer();
                if (!inWorld(mc) || server == null || stepTicks < 40 || stepTicks % 20 != 0) return;
                server.execute(() -> {
                    ServerPlayer me = server.getPlayerList().getPlayer(mc.player.getUUID());
                    if (me == null || !Profiles.ready(me)) return;
                    if (earned(Profiles.get(me, Worlds.PART).get(WORLD))) serverDone = true;
                    else problem = "in their own game they have " + Profiles.get(me, Worlds.PART);
                });
                if (serverDone) finish(mc, "PASS, at home the guest has " + MyProfile.get(Worlds.PART).get(WORLD));
            }
            default -> {}
        }
    }

    private static boolean earned(Worlds.World now) {
        return now.visits() == before.visits() + 1 && now.beaten() == before.beaten() + 1 && now.seconds() == before.seconds() + GUEST_SECONDS;
    }

    private static boolean inWorld(Minecraft mc) {
        return mc.player != null && mc.level != null;
    }

    private static void play(Minecraft mc) {
        if (mc.getOverlay() != null || !(mc.screen instanceof TitleScreen) || stepTicks < 40) return;
        for (GuiEventListener widget : mc.screen.children()) {
            if (widget instanceof AbstractButton button && button.getMessage().getContents() instanceof TranslatableContents text
                    && text.getKey().equals("killclaude.menu.play")) {
                next("play");
                button.onPress();
                return;
            }
        }
        problem = "no Play button";
    }

    private static void next(String done) {
        KillClaude.LOGGER.info("[profiletest] {}: {}", ROLE, done);
        step++;
        stepTicks = 0;
    }

    private static void finish(Minecraft mc, String result) {
        KillClaude.LOGGER.info("[profiletest] {}: {}", ROLE, result);
        step = -1;
        mc.stop();
    }
}
