package com.killclaude.lobby.client;

import com.killclaude.client.hud.Ui;
import com.killclaude.lobby.LobbyStage;
import com.killclaude.net.LobbyActionPayload;
import com.killclaude.net.LobbyActionPayload.Action;
import com.killclaude.net.LobbyPayload;
import com.killclaude.run.kits.StartingSet;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Over the lobby's camera: a card under each player, the classes with what you start with, and Play. The host also gets the
 * invite link: a card that says it is copied and what to do with it while they wait alone, one line once somebody is there. The world stays visible behind it, and so does the chat. Its look: docs/HUD_AND_UI.md §2h.
 */
final class LobbyScreen extends Screen {
    private static final int ITEMS_WIDTH = 96, INVITE_WIDTH = 90, GAP = 4, ROW = 20, MARGIN = 8;
    private static final int CARD_WIDTH = 92, CARD_HEIGHT = 26;
    /** The host's card while nobody has come yet: at least this wide, and how long it shows that the link was just copied. */
    private static final int LINK_WIDTH = 178, LINK_PAD = 6, COPIED_MILLIS = 1500, NEW_MILLIS = 2500;
    /** The panel under the classes: four lines of text high. */
    private static final int PANEL = 50, SLOT = 18, PAD = 6;
    static final int CHAT_LIFT = 44;

    private int left, each;
    private final Map<StartingSet, List<ItemStack>> items = new EnumMap<>(StartingSet.class);

    private Button go, invite;

    LobbyScreen() {
        super(Component.translatable("killclaude.lobby.title"));
    }

    @Override
    protected void init() {
        StartingSet[] all = StartingSet.values();
        each = Math.min(ITEMS_WIDTH, (width - 2 * MARGIN + GAP) / all.length - GAP);
        left = (width - (all.length * (each + GAP) - GAP)) / 2;
        int y = itemsY();
        for (int i = 0; i < all.length; i++) addRenderableWidget(new ItemsButton(all[i], left + i * (each + GAP), y, each));
        go = addRenderableWidget(Button.builder(Component.empty(), b -> send(new LobbyActionPayload(Action.PLAY))).bounds(goX(), y + ROW + GAP, each, PANEL).build());
        invite = addRenderableWidget(Button.builder(Component.empty(), b -> pressInvite()).bounds(width - MARGIN - INVITE_WIDTH, MARGIN + 20, INVITE_WIDTH, ROW).build());
        refresh();
    }

    private int itemsY() {
        return height - MARGIN - PANEL - ROW - GAP;
    }

    /** Under the last class, beside the panel. */
    private int goX() {
        return left + (StartingSet.values().length - 1) * (each + GAP);
    }

    @Override
    public void tick() {
        refresh();
    }

    private void refresh() {
        LobbyPayload.Member me = me();
        if (me == null) return;
        go.active = LobbyClient.go() != LobbyPayload.Go.WAIT;
        go.setMessage(switch (LobbyClient.go()) {
            case WAIT -> Component.translatable("killclaude.lobby.button.wait");
            case PLAY -> Component.translatable("killclaude.lobby.button.play");
            case WATCH -> Component.translatable("killclaude.lobby.button.watch");
        });
        invite.visible = LobbyClient.inviting() && InviteLink.state() != InviteLink.State.OPENING;
        boolean card = linkCard();
        invite.setMessage(Component.translatable("killclaude.lobby.invite." + switch (InviteLink.state()) {
            case OPEN -> InviteLink.copiedWithin(COPIED_MILLIS) ? "copied" : card ? "copy.again" : "copy";
            case FAILED -> "retry";
            default -> "open";
        }));
        if (card) {
            int w = linkWidth();
            invite.setRectangle(w - 2 * LINK_PAD, ROW, width - MARGIN - w + LINK_PAD, MARGIN + linkHeight(w) - LINK_PAD - ROW);
        } else invite.setRectangle(INVITE_WIDTH, ROW, width - MARGIN - INVITE_WIDTH, MARGIN + 20);
    }

    private void pressInvite() {
        if (InviteLink.state() == InviteLink.State.OPEN) InviteLink.copyAddress();
        else InviteLink.open();
    }

    /** A host with a link and nobody to play with yet is told what to do with it. Once a friend is here, they know. */
    private boolean linkCard() {
        return LobbyClient.inviting() && InviteLink.state() == InviteLink.State.OPEN && LobbyClient.members().size() <= 1;
    }

    private int linkWidth() {
        int widest = Math.max(font.width(InviteLink.address()), font.width(Component.translatable("killclaude.lobby.invite.copied.title")) + 11);
        return Mth.clamp(widest + 2 * LINK_PAD, LINK_WIDTH, Math.max(LINK_WIDTH, width - 2 * MARGIN));
    }

    private List<FormattedCharSequence> linkSteps(int w) {
        return font.split(Component.translatable("killclaude.lobby.invite.send"), w - 2 * LINK_PAD);
    }

    private int linkHeight(int w) {
        return LINK_PAD + 12 + 13 + linkSteps(w).size() * 10 + 4 + ROW + LINK_PAD;
    }

    /** Top right, clear of the row: that it is copied, the link itself, what to do with it, and the button to copy it again. */
    private void link(GuiGraphics graphics) {
        int w = linkWidth(), h = linkHeight(w), x = width - MARGIN - w, y = MARGIN, in = x + LINK_PAD;
        // Ivory for a moment each time it is copied, so that pressing the button shows.
        Ui.panel(graphics, x, y, w, h, InviteLink.copiedWithin(NEW_MILLIS) ? Ui.IVORY : Ui.EDGE);
        Ui.star(graphics, in, y + LINK_PAD, 3, Ui.CLAY_LIGHT);
        graphics.drawString(font, Component.translatable("killclaude.lobby.invite.copied.title"), in + 11, y + LINK_PAD, Ui.IVORY, false);
        graphics.drawString(font, Ui.fit(font, InviteLink.address(), w - 2 * LINK_PAD), in, y + LINK_PAD + 12, Ui.CLAY_LIGHT, false);
        int lineY = y + LINK_PAD + 25;
        for (FormattedCharSequence line : linkSteps(w)) {
            graphics.drawString(font, line, in, lineY, Ui.OAT_DARK, false);
            lineY += 10;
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
        // Before the buttons: one of them lies on the link's card.
        if (LobbyClient.inviting()) address(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        List<LobbyPayload.Member> members = LobbyClient.members();
        for (int i = 0; i < members.size(); i++) card(graphics, members.get(i), LobbyStage.spot(i, members.size()));
        LobbyPayload.Member me = me();
        StartingSet mine = me == null ? null : StartingSet.byId(me.set());
        if (mine != null) details(graphics, mine, mouseX, mouseY);
    }

    /** The class you have: how it plays, and exactly what it starts with. Each item has its own tooltip. */
    private void details(GuiGraphics graphics, StartingSet set, int mouseX, int mouseY) {
        int x = left, y = itemsY() + ROW + GAP, w = goX() - GAP - left;
        Ui.panel(graphics, x, y, w, PANEL, Ui.EDGE);
        List<ItemStack> stacks = items(set);
        Component title = Component.translatable("killclaude.lobby.items");
        int slotsX = x + w - PAD - Math.max(stacks.size() * SLOT, font.width(title)), slotsY = y + 22;
        int lineY = y + PAD + 1;
        for (FormattedCharSequence line : font.split(set.describe(), slotsX - 2 * PAD - x)) {
            if (lineY + 9 > y + PANEL) break;
            graphics.drawString(font, line, x + PAD, lineY, Ui.IVORY, false);
            lineY += 10;
        }
        graphics.drawString(font, title, slotsX, y + PAD + 1, Ui.OAT_DARK, false);
        ItemStack under = ItemStack.EMPTY;
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            int sx = slotsX + i * SLOT;
            boolean over = mouseX >= sx && mouseX < sx + SLOT && mouseY >= slotsY && mouseY < slotsY + SLOT;
            graphics.fill(sx, slotsY, sx + SLOT - 1, slotsY + SLOT - 1, over ? Ui.SLATE_3 : Ui.SLATE_2);
            graphics.renderItem(stack, sx, slotsY);
            graphics.renderItemDecorations(font, stack, sx, slotsY);
            if (over) under = stack;
        }
        if (!under.isEmpty()) graphics.renderTooltip(font, under, mouseX, mouseY);
    }

    /** One stack of each thing, however many it takes to carry them. */
    private List<ItemStack> items(StartingSet set) {
        return items.computeIfAbsent(set, StartingSet::shown);
    }

    private void address(GuiGraphics graphics) {
        if (linkCard()) {
            link(graphics);
            return;
        }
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

    /** Face, name and starting items, centred under the player's feet. The star is whoever hosts. */
    private void card(GuiGraphics graphics, LobbyPayload.Member member, Vec3 feet) {
        int x = screenX(feet) - CARD_WIDTH / 2, y = screenY(feet) + 4;
        boolean mine = minecraft.player != null && member.id().equals(minecraft.player.getUUID());
        Ui.panel(graphics, x, y, CARD_WIDTH, CARD_HEIGHT, mine ? Ui.IVORY : Ui.EDGE);
        Ui.face(graphics, member.id(), x + 5, y + 5, 16);
        int room = CARD_WIDTH - 25 - 13;
        graphics.drawString(font, Ui.fit(font, member.name(), room), x + 25, y + 5, Ui.IVORY, false);
        StartingSet set = StartingSet.byId(member.set());
        if (set != null) {
            graphics.drawString(font, Ui.fit(font, set.displayName().getString(), CARD_WIDTH - 46), x + 25, y + 15, Ui.OAT_DARK, false);
            // What they carry, for whoever can't tell it by the hand it is in.
            graphics.pose().pushPose();
            graphics.pose().translate(x + CARD_WIDTH - 14, y + 13, 0);
            graphics.pose().scale(0.625f, 0.625f, 1);
            graphics.renderItem(items(set).getFirst(), 0, 0);
            graphics.pose().popPose();
        }
        if (member.host()) Ui.star(graphics, x + CARD_WIDTH - 12, y + 5, 3, Ui.CLAY_LIGHT);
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
        if (minecraft.options.keyCommand.matches(key, scan)) {
            minecraft.setScreen(new ChatScreen("/"));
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

    /** One choice of starting items: icon and name. The one you have carries an ivory edge and a star. */
    private final class ItemsButton extends Button {
        private final StartingSet set;
        private final ItemStack icon;

        ItemsButton(StartingSet set, int x, int y, int width) {
            super(x, y, width, ROW, set.displayName(), b -> send(new LobbyActionPayload(Action.CHOOSE, set.id())), DEFAULT_NARRATION);
            this.set = set;
            this.icon = items(set).get(0);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            LobbyPayload.Member me = me();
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
