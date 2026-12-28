package com.killclaude.client.menu;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.social.SocialInteractionsScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.gui.ModListScreen;

/** Minecraft's pause menu without advancements, statistics, feedback links and Open to LAN. */
final class KcPauseScreen extends PauseScreen {
    private static final int WIDTH = 204, ROW = 24;
    private int y;

    KcPauseScreen() {
        super(true);
    }

    @Override
    protected void init() {
        // No super: that is Minecraft's own menu.
        y = height / 4 + 8;
        addRenderableWidget(new StringWidget(0, y - 20, width, 9, title, font));
        add(Component.translatable("menu.returnToGame"), b -> {
            minecraft.setScreen(null);
            minecraft.mouseHandler.grabMouse();
        });
        if (com.killclaude.client.hud.HudClient.watching()) {
            add(Component.translatable("killclaude.watch.back.menu"), b -> {
                minecraft.player.connection.sendCommand("killclaude watch leave");
                minecraft.setScreen(null);
                minecraft.mouseHandler.grabMouse();
            });
        }
        add(Component.translatable("killclaude.menu.settings"), b -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
        if (!minecraft.isLocalServer() || minecraft.getSingleplayerServer().isPublished()) {
            add(Component.translatable("menu.playerReporting"), b -> minecraft.setScreen(new SocialInteractionsScreen(this)));
        }
        add(Component.translatable("fml.menu.mods"), b -> minecraft.setScreen(new ModListScreen(this)));
        add(minecraft.isLocalServer() ? Component.translatable("menu.returnToMenu") : CommonComponents.GUI_DISCONNECT, b -> {
            b.active = false;
            minecraft.getReportingContext().draftReportHandled(minecraft, this, this::leave, true);
        });
    }

    private void add(Component text, Button.OnPress press) {
        addRenderableWidget(Button.builder(text, press).bounds((width - WIDTH) / 2, y, WIDTH, 20).build());
        y += ROW;
    }

    private void leave() {
        boolean local = minecraft.isLocalServer();
        minecraft.level.disconnect();
        if (local) minecraft.disconnect(new GenericMessageScreen(Component.translatable("menu.savingLevel")));
        else minecraft.disconnect();
        minecraft.setScreen(new MainMenuScreen());
    }
}
