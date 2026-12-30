package com.killclaude.client.dev;

import com.killclaude.KillClaude;
import com.killclaude.camera.client.CameraClient;
import com.killclaude.dev.FilmRobot;
import com.killclaude.dev.RunSelfTest;
import com.killclaude.items.worn.Worn;
import com.killclaude.world.Playground;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The two clients behind {@code gradlew runRunSelfTest -Pguest} and {@code runRunGuest}: the first opens its world on this
 * machine without Mojang's login check, the second joins it, comes back whenever it is thrown out, and closes itself once
 * nobody answers. {@link RunSelfTest} moves both.
 */
public final class PartyRobot {
    private PartyRobot() {}

    private static final int PORT = 25591;
    private static final boolean GUEST = Boolean.getBoolean("killclaude.dev.runGuest");
    private static final int RETRY_TICKS = 100;
    private static final int GIVE_UP = 4;

    private static boolean open;
    private static boolean wasIn;
    private static int waited, failed;

    public static void init() {
        if (GUEST || RunSelfTest.GUEST) NeoForge.EVENT_BUS.addListener(PartyRobot::asked);
        if (GUEST) {
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> join(Minecraft.getInstance()));
        } else if (RunSelfTest.GUEST) {
            NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> host(Minecraft.getInstance()));
            RunSelfTest.wornOnScreen = id -> {
                var level = Minecraft.getInstance().level;
                var player = level == null ? null : level.getPlayerByUUID(id);
                return player == null ? java.util.List.of() : Worn.of(player);
            };
        }
    }

    /** {@link FilmRobot} wants the jump key pressed, or to know what stands on this screen. */
    private static void asked(ClientChatReceivedEvent.System event) {
        String what = event.getMessage().getString();
        Minecraft mc = Minecraft.getInstance();
        if (what.equals(FilmRobot.JUMP)) {
            KeyMapping.click(mc.options.keyJump.getKey());
        } else if (what.startsWith(FilmRobot.LOOK) && mc.getConnection() != null) {
            String hint = CameraClient.skipHint();
            mc.getConnection().sendChat(FilmRobot.SEES + (hint == null ? FilmRobot.NO_FILM : hint));
            Screenshot.grab(mc.gameDirectory, what.substring(FilmRobot.LOOK.length()) + ".png", mc.getMainRenderTarget(), saved -> {});
        } else {
            return;
        }
        event.setCanceled(true);
    }

    private static void host(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        if (open || server == null || mc.player == null || !Playground.isPlayground(mc.player.level())) return;
        open = true;
        server.setUsesAuthentication(false);
        KillClaude.LOGGER.info("[runtest] open to the guest: {}", server.publishServer(GameType.ADVENTURE, false, PORT));
    }

    private static void join(Minecraft mc) {
        mc.options.pauseOnLostFocus = false;
        if (mc.player != null) {
            wasIn = true;
            failed = 0;
            waited = 0;
            return;
        }
        if (mc.getOverlay() != null || ++waited < RETRY_TICKS) return;
        waited = 0;
        if (mc.screen instanceof AccessibilityOnboardingScreen) {
            mc.screen.onClose();
        } else if (mc.screen instanceof TitleScreen || mc.screen instanceof DisconnectedScreen) {
            if (wasIn && ++failed > GIVE_UP) {
                mc.stop();
                return;
            }
            String address = "localhost:" + PORT;
            ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(address), new ServerData("Kill Claude", address, ServerData.Type.OTHER), false, null);
        }
    }
}
