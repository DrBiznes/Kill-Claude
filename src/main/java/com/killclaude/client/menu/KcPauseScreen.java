package com.killclaude.client.menu;

import com.killclaude.client.hud.HudClient;
import com.killclaude.client.hud.RunPanel;
import com.killclaude.client.hud.Ui;
import com.killclaude.client.map.Minimap;
import com.killclaude.combat.CombatZones;
import com.killclaude.lobby.Lobby;
import com.killclaude.lobby.client.InviteLink;
import com.killclaude.lobby.client.LobbyClient;
import com.killclaude.playground.menu.client.MenuClient;
import com.killclaude.world.Playground;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.social.SocialInteractionsScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.gui.ModListScreen;

/**
 * Our own pause screen (HUD_AND_UI §6): what you can do on the left, how the run stands on the right ({@link RunPanel}). Alone the
 * game stands still behind it, a little darker; with friends it goes on, so nothing hides it.
 */
final class KcPauseScreen extends PauseScreen {
    private static final int WIDTH = 128, PANEL = 206, PAD = 7, HEAD = 25, BUTTON = 20, ROW = 24, SMALL = 15;
    private int left, top, high, y, ruleY;
    private boolean alone, panel;

    KcPauseScreen() {
        super(true);
    }

    @Override
    protected void init() {
        // No super: that is Minecraft's own menu.
        alone = minecraft.hasSingleplayerServer() && !minecraft.getSingleplayerServer().isPublished();
        panel = CombatZones.isCombatZone(minecraft.player) && width >= WIDTH + PANEL / 2 + 24;
        int wide = panelWidth();
        left = panel ? Math.max(6, (width - WIDTH - wide - 60) / 2) : (width - WIDTH) / 2;
        high = Math.min(height - 34, 216);
        top = Math.max(6, (height - high) / 2 - 10);
        y = top + HEAD;
        add(Component.translatable("menu.returnToGame"), true, b -> back());
        if (HudClient.watching()) {
            add(Component.translatable("killclaude.watch.back.menu"), false, b -> {
                minecraft.player.connection.sendCommand("killclaude watch leave");
                back();
            });
        } else {
            add(Component.translatable("killclaude.pack.title"), false, b -> minecraft.setScreen(new InventoryScreen(minecraft.player))).active = !minecraft.player.isSpectator();
        }
        // The playground has no map of its own.
        if (MenuClient.works() && Playground.isPlayground(minecraft.level)) add(Component.translatable("killclaude.playground.menu"), false, b -> MenuClient.ask());
        else add(Component.translatable("killclaude.pause.map"), false, b -> Minimap.open()).active = Minimap.canOpen();
        add(Component.translatable("killclaude.menu.settings"), false, b -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
        if (LobbyClient.canInvite()) {
            boolean open = InviteLink.state() == InviteLink.State.OPEN;
            add(Component.translatable("killclaude.lobby.invite." + (open ? "copy" : "open")), false, LobbyClient::invite);
        }

        y = top + high - PAD - SMALL - 4 - BUTTON;
        ruleY = y - 5;
        Component quit = minecraft.isLocalServer() ? Component.translatable("menu.returnToMenu") : Component.translatable("killclaude.pause.leave");
        add(quit, false, b -> {
            b.active = false;
            minecraft.getReportingContext().draftReportHandled(minecraft, this, this::leave, true);
        });
        int half = (WIDTH - 2 * PAD - 4) / 2, at = left + PAD;
        boolean report = !alone;
        addRenderableWidget(new Choice(at, y, report ? half : 2 * half + 4, SMALL, Component.translatable("fml.menu.mods"), false, b -> minecraft.setScreen(new ModListScreen(this))));
        if (report) addRenderableWidget(new Choice(at + half + 4, y, half, SMALL, Component.translatable("killclaude.pause.players"), false, b -> minecraft.setScreen(new SocialInteractionsScreen(this))));
    }

    private int panelWidth() {
        return Math.min(PANEL, width - WIDTH - 24);
    }

    private Button add(Component text, boolean first, Button.OnPress press) {
        Button button = addRenderableWidget(new Choice(left + PAD, y, WIDTH - 2 * PAD, BUTTON, text, first, press));
        y += ROW;
        return button;
    }

    private void back() {
        minecraft.setScreen(null);
        minecraft.mouseHandler.grabMouse();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (alone) g.fill(0, 0, width, height, 0x66000000);
        Ui.panel(g, left, top, WIDTH, high, Ui.EDGE);
        Ui.star(g, left + PAD, top + 7, 3, Ui.CLAY);
        g.drawString(font, Component.translatable(alone ? "killclaude.pause.paused" : "killclaude.pause.goes_on"), left + PAD + 11, top + 7, Ui.IVORY, false);
        g.fill(left + PAD, top + 18, left + WIDTH - PAD, top + 19, Ui.SLATE_3);
        g.fill(left + PAD, ruleY, left + WIDTH - PAD, ruleY + 1, Ui.SLATE_3);
        int free = Lobby.MAX_PARTY - RunPanel.party();
        if (InviteLink.state() == InviteLink.State.OPEN && free > 0) {
            Component text = Component.translatable(free == 1 ? "killclaude.pause.place" : "killclaude.pause.places", free);
            // Between the two parts where there is room, otherwise the invitation says enough.
            if (ruleY - 12 >= top + HEAD + 5 * ROW) g.drawString(font, text, left + (WIDTH - font.width(text)) / 2, ruleY - 11, Ui.OAT_DARK, false);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        // Last, because it can have a tooltip.
        if (panel) RunPanel.render(g, width - left - panelWidth(), top, panelWidth(), high, mouseX, mouseY);
    }

    private void leave() {
        boolean local = minecraft.isLocalServer();
        minecraft.level.disconnect();
        if (local) minecraft.disconnect(new GenericMessageScreen(Component.translatable("menu.savingLevel")));
        else minecraft.disconnect();
        minecraft.setScreen(new MainMenuScreen());
    }

    /** A button in the dark: only its edge, and filled when it is the one to press. */
    private static final class Choice extends Button {
        private final boolean first;

        Choice(int x, int y, int width, int height, Component text, boolean first, OnPress press) {
            super(x, y, width, height, text, press, DEFAULT_NARRATION);
            this.first = first;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            boolean lit = active && isHoveredOrFocused();
            int edge = !active ? Ui.SLATE_3 : lit ? Ui.IVORY : Ui.CLAY;
            g.fill(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1, first && active ? Ui.CLAY : lit ? Ui.SLATE_3 : Ui.SLATE);
            Ui.edge(g, getX(), getY(), width, height, edge);
            var font = net.minecraft.client.Minecraft.getInstance().font;
            String text = Ui.fit(font, getMessage().getString(), width - 6);
            g.drawString(font, text, getX() + (width - font.width(text)) / 2, getY() + (height - 8) / 2, active ? Ui.IVORY : Ui.PLATE, false);
        }
    }
}
