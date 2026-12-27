package com.killclaude.lobby.client;

import com.killclaude.client.hud.Ui;
import com.killclaude.lobby.LobbyStage;
import com.killclaude.net.LobbyActionPayload;
import com.killclaude.net.LobbyActionPayload.Action;
import com.killclaude.net.LobbyPayload;
import com.killclaude.run.Temperature;
import com.killclaude.run.kits.StartingSet;
import java.util.List;
import java.util.UUID;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Over the lobby's camera: a card under each player, the starting items, and Ready or Start. The host also gets the
 * invite address. The world stays visible behind it, and so does the chat. Its look: docs/HUD_AND_UI.md §2h.
 */
final class LobbyScreen extends Screen {
    private static final int ITEMS_WIDTH = 96, GO_WIDTH = 196, INVITE_WIDTH = 90, GAP = 4, ROW = 20, MARGIN = 8, HEADING = 17, LEVEL_WIDTH = 82;
    private static final int CARD_WIDTH = 92, CARD_HEIGHT = 26;
    private static final int COPIED_TICKS = 30;
    static final int CHAT_LIFT = 26;

    private Button go, invite;
    private int copied;

    LobbyScreen() {
        super(Component.translatable("killclaude.lobby.title"));
    }

    @Override
    protected void init() {
        StartingSet[] all = StartingSet.values();
        int each = Math.min(ITEMS_WIDTH, (width - 2 * MARGIN + GAP) / all.length - GAP);
        int left = (width - (all.length * (each + GAP) - GAP)) / 2;
        int y = itemsY();
        for (int i = 0; i < all.length; i++) addRenderableWidget(new ItemsButton(all[i], left + i * (each + GAP), y, each));
        Temperature[] levels = Temperature.values();
        int row = (width - (levels.length * (LEVEL_WIDTH + GAP) - GAP)) / 2;
        for (int i = 0; i < levels.length; i++) addRenderableWidget(new LevelButton(levels[i], row + i * (LEVEL_WIDTH + GAP), levelsY()));
        go = addRenderableWidget(Button.builder(Component.empty(), b -> pressGo()).bounds((width - GO_WIDTH) / 2, y + ROW + GAP, GO_WIDTH, ROW).build());
        invite = addRenderableWidget(Button.builder(Component.empty(), b -> pressInvite()).bounds(width - MARGIN - INVITE_WIDTH, MARGIN + 20, INVITE_WIDTH, ROW).build());
        refresh();
    }

    private int itemsY() {
        return height - MARGIN - 2 * ROW - GAP;
    }

    private int levelsY() {
        return itemsY() - HEADING - ROW - GAP;
    }

    @Override
    public void tick() {
        if (copied > 0) copied--;
        refresh();
    }

    private void refresh() {
        LobbyPayload.Member me = me();
        if (me == null) return;
        if (me.host()) {
            long waiting = LobbyClient.members().stream().filter(member -> !member.host() && !member.ready()).count();
            go.active = waiting == 0;
            go.setMessage(waiting == 0 ? Component.translatable("killclaude.lobby.button.start")
                    : Component.translatable("killclaude.lobby.button.start_waiting", waiting));
        } else {
            go.setMessage(Component.translatable(me.ready() ? "killclaude.lobby.button.not_ready" : "killclaude.lobby.button.ready"));
        }
        invite.visible = InviteLink.canHost() && InviteLink.state() != InviteLink.State.OPENING;
        invite.setMessage(Component.translatable("killclaude.lobby.invite." + switch (InviteLink.state()) {
            case OPEN -> copied > 0 ? "copied" : "copy";
            case FAILED -> "retry";
            default -> "open";
        }));
    }

    private void pressGo() {
        LobbyPayload.Member me = me();
        if (me == null) return;
        send(new LobbyActionPayload(me.host() ? Action.START : me.ready() ? Action.NOT_READY : Action.READY));
    }

    private void pressInvite() {
        if (InviteLink.state() == InviteLink.State.OPEN) {
            InviteLink.copyAddress();
            copied = COPIED_TICKS;
        } else {
            InviteLink.open();
        }
    }

    private static void send(LobbyActionPayload payload) {
        PacketDistributor.sendToServer(payload);
    }

    private LobbyPayload.Member me() {
        UUID id = minecraft.player == null ? null : minecraft.player.getUUID();
        for (LobbyPayload.Member member : LobbyClient.members()) if (member.id().equals(id)) return member;
        return null;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        List<LobbyPayload.Member> members = LobbyClient.members();
        for (int i = 0; i < members.size(); i++) card(graphics, members.get(i), LobbyStage.spot(i, members.size()));
        heading(graphics, "killclaude.lobby.pick", itemsY());
        heading(graphics, "killclaude.temperature.pick", levelsY());
        if (InviteLink.canHost()) address(graphics);
    }

    /** What the row of buttons under it is for. */
    private void heading(GuiGraphics graphics, String key, int row) {
        Component text = Component.translatable(key);
        int w = font.width(text) + 12;
        Ui.panel(graphics, (width - w) / 2, row - HEADING, w, 14, Ui.SLATE_3);
        graphics.drawCenteredString(font, text, width / 2, row - HEADING + 3, Ui.IVORY);
    }

    private void address(GuiGraphics graphics) {
        InviteLink.State state = InviteLink.state();
        // No star when it failed: nothing is on its way.
        int star = state == InviteLink.State.OPENING || state == InviteLink.State.OPEN ? 11 : 0;
        Component line = switch (state) {
            case OPEN -> Component.translatable("killclaude.lobby.invite.address", InviteLink.address());
            case OPENING -> Component.translatable("killclaude.lobby.invite.opening");
            case FAILED -> Component.translatable("killclaude.lobby.invite.failed");
            case CLOSED -> Component.translatable("killclaude.lobby.invite.closed");
        };
        int w = font.width(line) + 11 + star, x = width - MARGIN - w;
        Ui.panel(graphics, x, MARGIN, w, 17, Ui.EDGE);
        if (state == InviteLink.State.OPENING) Ui.thinking(graphics, x + 5, MARGIN + 5, Ui.CLAY_LIGHT);
        else if (state == InviteLink.State.OPEN) Ui.star(graphics, x + 5, MARGIN + 5, 3, Ui.CLAY_LIGHT);
        graphics.drawString(font, line, x + 5 + star, MARGIN + 5, Ui.IVORY, false);
    }

    /** Face, name and starting items, centred under the player's feet. The star is full once they are ready. */
    private void card(GuiGraphics graphics, LobbyPayload.Member member, Vec3 feet) {
        int x = screenX(feet) - CARD_WIDTH / 2, y = screenY(feet) + 4;
        boolean mine = minecraft.player != null && member.id().equals(minecraft.player.getUUID());
        Ui.panel(graphics, x, y, CARD_WIDTH, CARD_HEIGHT, mine ? Ui.IVORY : Ui.EDGE);
        Ui.face(graphics, member.id(), x + 5, y + 5, 16);
        int room = CARD_WIDTH - 25 - 13;
        graphics.drawString(font, Ui.fit(font, member.name(), room), x + 25, y + 5, Ui.IVORY, false);
        StartingSet set = StartingSet.byId(member.set());
        if (set != null) graphics.drawString(font, Ui.fit(font, set.displayName().getString(), CARD_WIDTH - 30), x + 25, y + 15, Ui.OAT_DARK, false);
        if (member.ready() || member.host()) Ui.star(graphics, x + CARD_WIDTH - 12, y + 5, 3, Ui.CLAY_LIGHT);
        else Ui.thinking(graphics, x + CARD_WIDTH - 12, y + 5, Ui.CLAY_LIGHT);
    }

    // The camera looks north, so east is right on screen and only its pitch matters.

    private static double depth(Vec3 point) {
        double pitch = LobbyStage.CAMERA_PITCH * Mth.DEG_TO_RAD;
        return (LobbyStage.CAMERA.z - point.z) * Math.cos(pitch) + (LobbyStage.CAMERA.y - point.y) * Math.sin(pitch);
    }

    private double scale(Vec3 point) {
        return height / 2.0 / (Math.tan(LobbyStage.CAMERA_FOV / 2 * Mth.DEG_TO_RAD) * depth(point));
    }

    private int screenX(Vec3 point) {
        return (int) Math.round(width / 2.0 + (point.x - LobbyStage.CAMERA.x) * scale(point));
    }

    private int screenY(Vec3 point) {
        double pitch = LobbyStage.CAMERA_PITCH * Mth.DEG_TO_RAD;
        double up = (point.y - LobbyStage.CAMERA.y) * Math.cos(pitch) + (LobbyStage.CAMERA.z - point.z) * Math.sin(pitch);
        return (int) Math.round(height / 2.0 - up * scale(point));
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (minecraft.options.keyChat.matches(key, scan)) {
            minecraft.setScreen(new ChatScreen(""));
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** Escape opens the pause menu; this screen comes back when that closes. */
    @Override
    public void onClose() {
        minecraft.setScreen(null);
        minecraft.pauseGame(false);
    }

    /** No blur and no darkening: the party is the background. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {}

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** One temperature. Everyone sees which one it is, and the host picks it. */
    private final class LevelButton extends Button {
        private final Temperature level;

        LevelButton(Temperature level, int x, int y) {
            super(x, y, LEVEL_WIDTH, ROW, Component.translatable("killclaude.temperature.button", level.degrees, level.displayName()),
                    b -> send(new LobbyActionPayload(Action.TEMPERATURE, level.id())), DEFAULT_NARRATION);
            this.level = level;
            setTooltip(Tooltip.create(level.describe()));
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            LobbyPayload.Member me = me();
            active = me != null && me.host();
            super.renderWidget(graphics, mouseX, mouseY, partialTick);
            if (LobbyClient.temperature() != level) return;
            Ui.edge(graphics, getX(), getY(), getWidth(), getHeight(), level.colour());
            Ui.star(graphics, getX() + getWidth() - 9, getY() + 2, 3, level.colour());
        }
    }

    /** One choice of starting items: icon and name. The one you have carries an ivory edge and a star. */
    private final class ItemsButton extends Button {
        private final StartingSet set;
        private final ItemStack icon;

        ItemsButton(StartingSet set, int x, int y, int width) {
            super(x, y, width, ROW, set.displayName(), b -> send(new LobbyActionPayload(Action.CHOOSE, set.id())), DEFAULT_NARRATION);
            this.set = set;
            this.icon = set.startingItems().get(0);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            LobbyPayload.Member me = me();
            // Ready means settled.
            active = me != null && !me.ready();
            super.renderWidget(graphics, mouseX, mouseY, partialTick);
            graphics.renderItem(icon, getX() + 4, getY() + 2);
            if (me == null || !set.id().equals(me.set())) return;
            Ui.edge(graphics, getX(), getY(), getWidth(), getHeight(), Ui.IVORY);
            Ui.star(graphics, getX() + getWidth() - 9, getY() + 2, 3, Ui.CLAY_LIGHT);
        }

        @Override
        public void renderString(GuiGraphics graphics, Font font, int colour) {
            graphics.drawString(font, Ui.fit(font, getMessage().getString(), getWidth() - 26), getX() + 23, getY() + (getHeight() - 8) / 2, colour);
        }
    }
}
