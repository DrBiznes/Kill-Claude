package com.killclaude.client.menu;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.HudClient;
import com.killclaude.client.hud.RunPanel;
import com.killclaude.client.hud.Ui;
import com.killclaude.client.map.Minimap;
import com.killclaude.combat.CombatZones;
import com.killclaude.lobby.Lobby;
import com.killclaude.lobby.client.InviteLink;
import com.killclaude.lobby.client.LobbyClient;
import com.killclaude.meta.unlock.client.UnlockClient;
import com.killclaude.playground.menu.client.MenuClient;
import com.killclaude.voice.client.Voice;
import com.killclaude.voice.client.VoiceClient;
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
 * Our own pause screen (HUD_AND_UI §6): what you can do on the left, as a small floor plan like the main menu's ({@link FloorPlan}), how the
 * run stands on the right ({@link RunPanel}). Alone the game stands still behind it, a little darker; with friends it goes on, so nothing hides it.
 */
final class KcPauseScreen extends PauseScreen {
    private static final int WIDTH = 132, PANEL = 206, PAD = 6, FOOT = 26, ROOMS = WIDTH - 2 * PAD, HALF = ROOMS / 2;
    private int left, top, high;
    private boolean alone, panel;
    private FloorPlan plan;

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
        boolean invite = LobbyClient.canInvite();
        // Three high rows of rooms and up to three low ones share what the sheet has.
        boolean voice = Voice.installed() && !alone;
        int lows = (invite || !alone ? 3 : 2) + (voice ? 1 : 0), low = (high - FOOT) * 3 / (12 + 3 * lows), tall = (high - FOOT - low * lows) / 3;
        int x = left + PAD, y = top + 4;
        plan = new FloorPlan(x + 60, y + tall - 16);

        room("back", x, y, ROOMS, tall, Component.translatable("menu.returnToGame"), "player", b -> back());
        y += tall;
        if (HudClient.watching()) {
            room("hub", x, y, HALF, tall, Component.translatable("killclaude.watch.back.menu"), "door", b -> {
                minecraft.player.connection.sendCommand("killclaude watch leave");
                back();
            });
        } else {
            room("items", x, y, HALF, tall, Component.translatable("killclaude.pack.title"), "star", b -> minecraft.setScreen(new InventoryScreen(minecraft.player))).active = !minecraft.player.isSpectator();
        }
        room("map", x + HALF, y, HALF, tall, Component.translatable("killclaude.pause.map"), "target", b -> Minimap.open()).active = Minimap.canOpen();
        y += tall;
        room("settings", x, y, HALF, tall, Component.translatable("killclaude.menu.settings"), "gear", b -> minecraft.setScreen(new OptionsScreen(this, minecraft.options)));
        room("mods", x + HALF, y, HALF, tall, Component.translatable("fml.menu.mods"), "mods", b -> minecraft.setScreen(new ModListScreen(this)));
        y += tall;
        room("achievements", x, y, ROOMS, low, Component.translatable("killclaude.achievement.title"), "medal", b -> UnlockClient.showAchievements(this)).iconRight().tip(UnlockClient.achievementCount());
        y += low;
        int players = alone ? 0 : invite ? 48 : ROOMS;
        if (invite) {
            boolean open = InviteLink.state() == InviteLink.State.OPEN;
            FloorPlan.Room room = room("invite", x, y, ROOMS - players, low, Component.translatable("killclaude.lobby.invite." + (open ? "copy" : "open")), "mail", LobbyClient::invite).iconRight();
            int free = Lobby.MAX_PEOPLE - minecraft.player.connection.getOnlinePlayers().size();
            if (open && free > 0) room.tip(Component.translatable(free == 1 ? "killclaude.pause.place" : "killclaude.pause.places", free));
        }
        if (players > 0) room("players", x + ROOMS - players, y, players, low, Component.translatable("killclaude.pause.players"), "party", b -> minecraft.setScreen(new SocialInteractionsScreen(this))).iconRight();
        if (invite || !alone) y += low;
        if (voice) {
            room("voice", x, y, ROOMS, low, Component.translatable("killclaude.voice.pause"), "party", b -> VoiceClient.open(this)).iconRight();
            y += low;
        }
        Component quit = minecraft.isLocalServer() ? Component.translatable("menu.returnToMenu") : Component.translatable("killclaude.pause.leave");
        room("quit", x, y, ROOMS, low, quit, "door", b -> {
            b.active = false;
            minecraft.getReportingContext().draftReportHandled(minecraft, this, this::leave, true);
        }).iconRight();
    }

    private FloorPlan.Room room(String id, int x, int y, int w, int h, Component text, String icon, Button.OnPress press) {
        return addRenderableWidget(plan.add(new FloorPlan.Room(id, x, y, w, h, text, icon, press)));
    }

    private int panelWidth() {
        return Math.min(PANEL, width - WIDTH - 24);
    }

    private void back() {
        minecraft.setScreen(null);
        minecraft.mouseHandler.grabMouse();
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        if (alone) g.fill(0, 0, width, height, 0x66000000);
        FloorPlan.sheet(g, left, top, WIDTH, high);
        Ui.star(g, left + PAD + 2, top + high - 15, 3, Ui.CLAY);
        g.drawString(font, Fonts.small(Component.translatable(alone ? "killclaude.pause.paused" : "killclaude.pause.goes_on")), left + PAD + 13, top + high - 16, FloorPlan.LINE, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        plan.head(g);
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
}
