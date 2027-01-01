package com.killclaude.client.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.playground.menu.PressPayload;
import com.killclaude.playground.menu.client.MenuRobot;
import com.killclaude.run.RunManager;
import com.killclaude.watch.Watchers;
import com.killclaude.world.Playground;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Two real games in one playground ({@code gradlew runPlaygroundHost} and {@code runPlaygroundGuest}, docs/LOBBY.md §5). The host invites from
 * the pause menu. Then a switch the guest presses changes in the host's open menu, a gun goes only to who asked for it, a run takes both along and
 * back, and a guest who only watches can leave without ending it. Each logs {@code [partytest] PASS} or what went wrong, and closes itself.
 */
public final class PlaygroundPartyTest {
    private PlaygroundPartyTest() {}

    private static final String ROLE = System.getProperty("killclaude.dev.playgroundParty", "");
    private static final String ADDRESS = "localhost:" + System.getProperty("killclaude.dev.lobbyPort", "25593");
    private static final int TIMEOUT_TICKS = 20 * 400, SETTLE = 60;
    private static final String SWITCH = "player/safe", RUN = "terraces/run";

    private static int ticks, step, settled;
    private static boolean done;

    public static void init() {
        if (!ROLE.isEmpty() && !RanchPartyTest.ON) NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick(Minecraft.getInstance()));
    }

    private static void tick(Minecraft mc) {
        if (done) return;
        mc.options.pauseOnLostFocus = false;
        if (++ticks > TIMEOUT_TICKS) finish(mc, "FAIL: stuck at step " + step + ", screen " + mc.screen + ", in " + (mc.level == null ? "no world" : mc.level.dimension().location()));
        else if (mc.getOverlay() == null && mc.screen instanceof AccessibilityOnboardingScreen) mc.screen.onClose();
        else if (ROLE.equals("host")) host(mc);
        else guest(mc);
    }

    // ---- The host -------------------------------------------------------------------------------

    private static void host(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        switch (step) {
            case 0 -> when(mc, "asks for friends", () -> inPlayground(mc), () -> {
                mc.setScreen(new PauseScreen(true));
                if (!click(mc, "killclaude.lobby.invite.open")) finish(mc, "FAIL: no button to invite friends in the pause menu");
                else if (!server.isPublished()) finish(mc, "FAIL: the playground isn't open to friends");
            });
            case 1 -> when(mc, "opens the menu beside the guest", () -> inPlayground(mc) && mc.level.players().size() == 2, () -> press(PressPayload.OPEN));
            case 2 -> when(mc, "sees the switch the guest pressed", () -> MenuRobot.shown(SWITCH).equals("on"), () -> {
                shot(mc, "switch");
                if (!mc.player.hasPermissions(4)) finish(mc, "FAIL: the host isn't op");
                if (holdsGun(mc)) finish(mc, "FAIL: the guest's gun came to the host");
                mc.setScreen(null);
            });
            case 3 -> when(mc, "is in the run the guest started", () -> inRun(mc) && RunManager.current() != null && RunManager.current().party().size() == 2, () -> shot(mc, "run"));
            case 4 -> when(mc, "is back with the guest, who will watch", () -> inPlayground(mc) && !RunManager.busy() && friend(mc) != null && Watchers.chose(friend(mc).getUUID()), () -> press(RUN));
            case 5 -> when(mc, "plays on after the guest has left", () -> inRun(mc) && friend(mc) != null && Playground.isPlayground(friend(mc).level()) && GunKit.hasGun(friend(mc)), () -> {
                if (RunManager.current() == null || !RunManager.current().has(server.getPlayerList().getPlayer(mc.player.getUUID()))) finish(mc, "FAIL: the guest ended the host's run");
                press(PressPayload.BACK);
            });
            case 6 -> when(mc, "is back, and no run is on", () -> inPlayground(mc) && !RunManager.busy(), () -> finish(mc, "PASS"));
            default -> {}
        }
    }

    private static ServerPlayer friend(Minecraft mc) {
        return mc.getSingleplayerServer().getPlayerList().getPlayers().stream().filter(p -> !p.getUUID().equals(mc.player.getUUID())).findFirst().orElse(null);
    }

    // ---- The guest ------------------------------------------------------------------------------

    private static void guest(Minecraft mc) {
        switch (step) {
            case 0 -> {
                if (mc.player != null) next("joined");
                else if (mc.getOverlay() == null && ticks % 100 == 0 && (mc.screen instanceof TitleScreen || mc.screen instanceof DisconnectedScreen)) {
                    ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(ADDRESS), new ServerData("Kill Claude", ADDRESS, ServerData.Type.OTHER), false, null);
                }
            }
            case 1 -> when(mc, "is in the playground", () -> inPlayground(mc) && mc.level.players().size() == 2, () -> {
                if (!mc.player.isCreative()) finish(mc, "FAIL: not in creative at first");
                // As the inventory key does.
                mc.setScreen(new InventoryScreen(mc.player));
                if (!(mc.screen instanceof CreativeModeInventoryScreen)) finish(mc, "FAIL: the inventory key opened " + mc.screen);
                mc.setScreen(null);
                press(PressPayload.OPEN);
            });
            // Later than the host, who should see it change.
            case 2 -> when(mc, "has the menu", () -> MenuRobot.shown(SWITCH).equals("off"), () -> {
                shot(mc, "menu");
                press(PressPayload.GIVE + "minecraft:bookshelf");
                press("guns/" + gun(0));
                press(SWITCH);
            });
            case 3 -> when(mc, "has a gun and the switch", () -> holdsGun(mc) && MenuRobot.shown(SWITCH).equals("on"), () -> {
                if (!mc.player.getInventory().contains(new ItemStack(Items.BOOKSHELF))) finish(mc, "FAIL: no bookshelves from Minecraft's items");
                if (!mc.player.hasPermissions(4)) finish(mc, "FAIL: the guest isn't op");
                mc.player.connection.sendCommand("give @s minecraft:emerald");
            });
            case 4 -> when(mc, "used a command, and starts a run for both", () -> mc.player.getInventory().contains(new ItemStack(Items.EMERALD)), () -> press(RUN));
            case 5 -> when(mc, "is in the run", () -> inRun(mc) && !mc.player.isSpectator(), () -> {});
            // Not before the host has seen both in it.
            case 6 -> {
                if (++settled > 200) {
                    next("goes back");
                    press(PressPayload.BACK);
                }
            }
            case 7 -> when(mc, "is back", () -> inPlayground(mc), () -> {
                if (!mc.player.isCreative()) finish(mc, "FAIL: not in creative again after the run");
                press("watching/choose");
            });
            case 8 -> when(mc, "watches the host's run", () -> inRun(mc) && mc.player.isSpectator(), () -> {
                shot(mc, "watching");
                press("guns/" + gun(1));
            });
            case 9 -> when(mc, "has left it, with another gun", () -> inPlayground(mc) && !mc.player.isSpectator() && holdsGun(mc), () -> {});
            // The host needs the guest there a little longer.
            case 10 -> {
                if (++settled > 200) finish(mc, "PASS");
            }
            default -> {}
        }
    }

    private static String gun(int number) {
        return WeaponLoot.all().stream().filter(e -> e.kind() == WeaponLoot.Kind.GUN && e.tier().ordinal() <= 1).skip(number).findFirst().orElseThrow().id();
    }

    // ---- Both -----------------------------------------------------------------------------------

    private static boolean inPlayground(Minecraft mc) {
        return mc.player != null && mc.level != null && Playground.isPlayground(mc.level);
    }

    private static boolean inRun(Minecraft mc) {
        return mc.player != null && mc.level != null && mc.level.dimension() == KcIds.RUN;
    }

    private static boolean holdsGun(Minecraft mc) {
        return GunKit.isGun(mc.player.getMainHandItem());
    }

    private static void press(String key) {
        PacketDistributor.sendToServer(new PressPayload(key));
    }

    private static boolean click(Minecraft mc, String key) {
        for (GuiEventListener widget : List.copyOf(mc.screen.children())) {
            if (widget instanceof AbstractButton button && button.getMessage().getContents() instanceof TranslatableContents text && text.getKey().equals(key)) {
                button.onPress();
                return true;
            }
        }
        return false;
    }

    /** Once it has been so for a while. */
    private static void when(Minecraft mc, String what, BooleanSupplier so, Runnable then) {
        settled = so.getAsBoolean() ? settled + 1 : 0;
        if (settled < SETTLE) return;
        next(what);
        then.run();
    }

    private static void next(String what) {
        KillClaude.LOGGER.info("[partytest] ok {}: {}", ROLE, what);
        settled = 0;
        step++;
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "party_" + ROLE + "_" + name + ".png", mc.getMainRenderTarget(), message -> {});
    }

    private static void finish(Minecraft mc, String result) {
        if (done) return;
        done = true;
        KillClaude.LOGGER.info("[partytest] {} {}", ROLE, result);
        mc.stop();
    }
}
