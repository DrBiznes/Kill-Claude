package com.killclaude.client.dev;

import com.killclaude.KcIds;
import com.killclaude.KillClaude;
import com.killclaude.client.menu.MenuMusic;
import com.killclaude.lobby.client.LobbyClient;
import com.killclaude.run.RunManager;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.world.Home;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.advancements.AdvancementsScreen;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * {@code gradlew runMenuSelfTest}: goes through the main menu as a player would. Makes the save with Play,
 * wins a run in it (the exam is handed to us), quits from the pause menu, checks that the menu's look and music
 * have changed, and opens the save again through Multiplayer. Screenshots go to {@code build/selftest/menu/screenshots}; look for {@code [menuTest] PASS}.
 * Delete {@code build/selftest/menu/saves} first: it tests a first launch.
 */
public final class MenuSelfTest {
    private MenuSelfTest() {}

    private static final int TIMEOUT = 20 * 180;

    private record Step(String name, BooleanSupplier until, int settle, Runnable then) {}

    private static final Queue<Step> STEPS = new ArrayDeque<>();
    private static int waited, settled;
    private static boolean failed;
    private static SoundInstance carried;

    public static void init() {
        if (!Boolean.getBoolean("killclaude.dev.menuSelfTest")) return;
        script();
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> tick());
    }

    private static void script() {
        Minecraft mc = Minecraft.getInstance();
        step("menu", MenuSelfTest::atMenu, 40, () -> {
            shot("menu_before");
            playing(MenuMusic.BEFORE);
        });
        step("join", MenuSelfTest::atMenu, 5, () -> press("killclaude.menu.join"));
        step("join screen", () -> mc.screen != null && !atMenu(), 10, () -> {
            shot("join");
            playing(MenuMusic.BEFORE);
            mc.screen.onClose();
        });
        step("play", MenuSelfTest::atMenu, 5, () -> press("killclaude.menu.play"));
        step("start a run", MenuSelfTest::inWorld, 40, () -> mc.getSingleplayerServer().execute(() -> {
            var server = mc.getSingleplayerServer();
            var problem = RunManager.start(server, server.getPlayerList().getPlayers(), "plateau", 1L, StartingSet.BLADE);
            check(problem == null, "the run did not start: " + problem);
        }));
        step("win it", () -> inWorld() && RunManager.current() != null, 40, () -> mc.getSingleplayerServer().execute(() -> {
            check(!Home.claudeSaved(mc.getSingleplayerServer()), "Claude was saved before the win (delete the old save first)");
            RunManager.current().examWon(RunManager.current().hub());
        }));
        step("back from the run", () -> inWorld() && !RunManager.busy(), 20, () -> {});
        playing("play", Home.Door.HUB);
        step("menu after", MenuSelfTest::atMenu, 80, () -> {
            shot("menu_after");
            playing(MenuMusic.AFTER);
            silence();
        });
        step("the loop", MenuSelfTest::atMenu, 40, () -> {
            playing(MenuMusic.LOOP);
            silence();
        });
        step("the loop again", MenuSelfTest::atMenu, 40, () -> {
            playing(MenuMusic.LOOP);
            carried = MenuMusic.track();
            check(carried != null, "Taswell is chosen but makes no sound");
        });
        step("play again, by multiplayer", MenuSelfTest::atMenu, 20, () -> press("killclaude.menu.multiplayer"));
        playing("multiplayer", Home.Door.LOBBY);
        step("back at the menu", MenuSelfTest::atMenu, 20, () -> {});
    }

    /** Stands in for a song reaching its end. */
    private static void silence() {
        Minecraft.getInstance().getSoundManager().stop(null, SoundSource.MUSIC);
    }

    private static void playing(Music music) {
        check(Minecraft.getInstance().getMusicManager().isPlayingMusic(music), "not playing " + music.getEvent().value().getLocation());
    }

    private static void playing(String name, Home.Door door) {
        Minecraft mc = Minecraft.getInstance();
        step("in the world by " + name, MenuSelfTest::inWorld, 120, () -> {
            check(Home.isHome(mc.getSingleplayerServer()), "the save is not marked as ours");
            check(Home.door() == door, "came in by the wrong door: " + Home.door());
            check(mc.player.level().dimension() != net.minecraft.world.level.Level.OVERWORLD, "left standing in the empty overworld");
            KillClaude.LOGGER.info("[menuTest] by {}: in {}", name, mc.player.level().dimension().location());
            boolean lobby = mc.player.level().dimension().location().equals(KcIds.id("lobby"));
            if (lobby) check(MenuMusic.track() != null && MenuMusic.track() == carried, "the menu's song did not carry on into the lobby");
            else check(MenuMusic.track() == null, "the menu's music plays on in the game");
            shot("world_" + name);
            mc.setScreen(new AdvancementsScreen(mc.player.connection.getAdvancements()));
            check(!(mc.screen instanceof AdvancementsScreen), "Minecraft's advancements opened");
        });
        step("pause", MenuSelfTest::inWorld, 5, () -> {
            // What Escape does, with and without a screen open.
            if (mc.screen != null) mc.screen.onClose();
            else mc.pauseGame(false);
        });
        step("paused", () -> mc.screen instanceof PauseScreen, 10, () -> shot("pause_" + name));
        step("quit to menu", () -> mc.screen instanceof PauseScreen, 5, () -> press("menu.returnToMenu"));
    }

    private static void step(String name, BooleanSupplier until, int settle, Runnable then) {
        STEPS.add(new Step(name, until, settle, then));
    }

    private static boolean atMenu() {
        Minecraft mc = Minecraft.getInstance();
        return mc.level == null && mc.getOverlay() == null && mc.screen instanceof TitleScreen;
    }

    private static boolean inWorld() {
        Minecraft mc = Minecraft.getInstance();
        // The lobby always has a screen of its own open.
        boolean playing = mc.screen == null || LobbyClient.filming() && !(mc.screen instanceof PauseScreen);
        return mc.player != null && playing && mc.hasSingleplayerServer();
    }

    private static void tick() {
        Step step = STEPS.peek();
        if (step == null) return;
        if (!step.until().getAsBoolean()) {
            settled = 0;
            if (++waited > TIMEOUT) {
                check(false, "timed out at '" + step.name() + "', screen " + Minecraft.getInstance().screen);
                finish();
            }
            return;
        }
        if (++settled < step.settle()) return;
        waited = settled = 0;
        STEPS.poll();
        step.then().run();
        if (STEPS.isEmpty()) finish();
    }

    private static void finish() {
        STEPS.clear();
        KillClaude.LOGGER.info("[menuTest] {}", failed ? "FAIL" : "PASS");
        Minecraft.getInstance().stop();
    }

    private static void press(String key) {
        for (GuiEventListener widget : Minecraft.getInstance().screen.children()) {
            if (widget instanceof AbstractButton button && button.getMessage().getContents() instanceof TranslatableContents t && t.getKey().equals(key)) {
                check(button.active, key + " is greyed out");
                button.onPress();
                return;
            }
        }
        check(false, "no button " + key);
    }

    private static void check(boolean ok, String problem) {
        if (ok) return;
        failed = true;
        KillClaude.LOGGER.error("[menuTest] FAIL {}", problem);
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), text -> {});
    }
}
