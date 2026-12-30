package com.killclaude.setup.client;

import com.killclaude.KillClaude;
import com.killclaude.setup.FirstSetup;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * When the first-time setup is shown (docs/HUD_AND_UI.md §6e): once per game folder, where the main menu would open for the first time, and
 * where Minecraft would ask about its narrator, which nobody sees in this game. {@link #DONE} remembers that it was gone through. A robot
 * never gets it.
 */
public final class SetupClient {
    private SetupClient() {}

    private static final String DONE = "killclaude-setup.txt";
    private static final String ROBOTS = "killclaude.dev.", ASKED_FOR = "killclaude.dev.setup";
    /** One gui pixel for this many of the window's, at the size we recommend. Minecraft's own "auto" takes 240, which is a third bigger. */
    private static final int WINDOW_PER_GUI = 360;

    private static Boolean due;
    private static int waiting = -1;

    public static void init() {
        NeoForge.EVENT_BUS.addListener(SetupClient::onOpening);
        NeoForge.EVENT_BUS.addListener(SetupClient::onOptions);
        FirstSetup.onShow = payload -> waiting = payload.page();
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            Minecraft mc = Minecraft.getInstance();
            if (waiting < 0 || mc.screen != null || mc.getOverlay() != null) return;
            mc.setScreen(new SetupScreen(null, false, waiting));
            waiting = -1;
        });
    }

    /** Runs before {@code client/menu/Menus} or after it: either way a title screen, ours or Minecraft's, is on its way. */
    private static void onOpening(ScreenEvent.Opening event) {
        Screen next = event.getNewScreen();
        if (!(next instanceof TitleScreen) && !(next instanceof AccessibilityOnboardingScreen)) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.onboardAccessibility) {
            // Never Minecraft's question, in a robot's folder either.
            mc.options.onboardAccessibility = false;
            mc.options.save();
        }
        if (due()) {
            // "Auto" is what Minecraft starts with. A size somebody chose stays.
            if (mc.options.guiScale().get() == 0) scale(recommended());
            event.setNewScreen(new SetupScreen(null, true, 0));
        } else if (next instanceof AccessibilityOnboardingScreen) {
            // Ours, said here: a screen put in an event's place is not asked about again, so client/menu/Menus would never see a plain one.
            event.setNewScreen(new com.killclaude.client.menu.MainMenuScreen());
        }
    }

    /** In Minecraft's options: the way to go through it again, beside the camera's. */
    private static void onOptions(ScreenEvent.Init.Post event) {
        if (event.getScreen().getClass() != OptionsScreen.class) return;
        event.addListener(Button.builder(Component.translatable("killclaude.setup.open"), b -> Minecraft.getInstance().setScreen(new SetupScreen(event.getScreen(), false, 0)))
                .bounds(88, 6, 78, 20).build());
    }

    private static boolean due() {
        if (due == null) due = Boolean.getBoolean(ASKED_FOR) || !robot() && !Files.exists(file());
        return due;
    }

    /** Any of our robots and dev worlds: they have a script to follow, and nobody to answer. */
    private static boolean robot() {
        for (String name : System.getProperties().stringPropertyNames()) {
            if (name.startsWith(ROBOTS) && !name.equals("killclaude.dev.fullscreen") && !name.equals("killclaude.dev.home")) return true;
        }
        return false;
    }

    private static Path file() {
        return FMLPaths.CONFIGDIR.get().resolve(DONE);
    }

    /** It was gone through to the end. */
    static void done() {
        due = false;
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), "Kill Claude's first-time setup was done in this folder. Delete this file to see it again, or open it from the options.\n");
        } catch (IOException e) {
            KillClaude.LOGGER.error("Can't write {}: the setup will be shown again next time", file(), e);
        }
    }

    /** The biggest size this window has room for, which is what Minecraft's "auto" gives. */
    static int biggest() {
        Minecraft mc = Minecraft.getInstance();
        return Math.max(1, mc.getWindow().calculateScale(0, mc.isEnforceUnicode()));
    }

    /** 3 on a 1080p screen, 2 on a small one, 4 at 1440p: a HUD that leaves the middle of the screen free, and text that is still easy to read. */
    static int recommended() {
        int biggest = biggest();
        return Mth.clamp(Math.round(Minecraft.getInstance().getWindow().getHeight() / (float) WINDOW_PER_GUI), Math.min(2, biggest), biggest);
    }

    /** What the game is drawn at now; never "auto". */
    static int scale() {
        int chosen = Minecraft.getInstance().options.guiScale().get();
        return chosen == 0 ? biggest() : Math.min(chosen, biggest());
    }

    static void scale(int to) {
        Minecraft mc = Minecraft.getInstance();
        mc.options.guiScale().set(Mth.clamp(to, 1, biggest()));
        mc.resizeDisplay();
    }
}
