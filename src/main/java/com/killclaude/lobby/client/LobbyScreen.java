package com.killclaude.lobby.client;

import com.killclaude.client.hubscreen.Parts;
import com.killclaude.client.hud.Ui;
import com.killclaude.lobby.LobbyStage;
import com.killclaude.net.LobbyActionPayload;
import com.killclaude.net.LobbyActionPayload.Action;
import com.killclaude.net.LobbyPayload;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.voice.client.Voice;
import com.killclaude.voice.client.VoiceMark;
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
 * invite code, as a strip over the classes. The top of the screen and the row where friends stand stay free. The world stays visible
 * behind it, and so does the chat. Its look: docs/HUD_AND_UI.md §2h.
 */
final class LobbyScreen extends Screen {
    private static final int ITEMS_WIDTH = 96, INVITE_WIDTH = 90, GAP = 4, ROW = 20, MARGIN = 8;
    private static final int CARD_WIDTH = 92, CARD_HEIGHT = 26;
    /** The host's invite strip, how long its button and its edge show that the code was just copied, and how many can play. */
    private static final int STRIP = 32, COPIED_MILLIS = 1500, NEW_MILLIS = 2500, PARTY = 4;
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
        invite = addRenderableWidget(Button.builder(Component.empty(), b -> pressInvite()).bounds(left + all() - PAD - INVITE_WIDTH, stripY() + (STRIP - ROW) / 2, INVITE_WIDTH, ROW).build());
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
        invite.visible = LobbyClient.inviting();
        invite.active = InviteLink.state() != InviteLink.State.OPENING;
        invite.setMessage(Component.translatable("killclaude.lobby.invite." + switch (InviteLink.state()) {
            case OPEN -> InviteLink.copiedWithin(COPIED_MILLIS) ? "copied" : "copy";
            case FAILED -> "retry";
            default -> "open";
        }));
        invite.setRectangle(INVITE_WIDTH, ROW, left + all() - PAD - INVITE_WIDTH, stripY() + (STRIP - ROW) / 2);
    }

    private void pressInvite() {
        if (InviteLink.state() == InviteLink.State.OPEN) InviteLink.copyAddress();
        else InviteLink.open();
    }

    /** How far the chat is lifted over what stands at the bottom. */
    static int chatLift() {
        return CHAT_LIFT + (LobbyClient.inviting() && net.minecraft.client.Minecraft.getInstance().screen instanceof LobbyScreen lobby && lobby.low() ? STRIP + GAP : 0);
    }

    /** Whether the strip has room between the cards under the party's feet and the classes. A small window has none. */
    private boolean low() {
        return itemsY() - GAP - STRIP >= screenY(LobbyStage.spot(0, 1)) + 4 + CARD_HEIGHT + 2;
    }

    /** Over the classes; in a window too low for that, along the top, over everybody's head. */
    private int stripY() {
        return low() ? itemsY() - GAP - STRIP : MARGIN;
    }

    /**
     * The host's invite, as one strip over the classes and as wide as they are: the code, what to do with it, and the one button that gets
     * it, copies it or tries again. Down here it is beside the thing you came to do, and the row where friends stand stays free.
     */
    private void strip(GuiGraphics graphics) {
        InviteLink.State state = InviteLink.state();
        boolean fresh = state == InviteLink.State.OPEN && InviteLink.copiedWithin(NEW_MILLIS);
        int w = all() , x = left, y = stripY(), in = x + PAD, room = w - 3 * PAD - INVITE_WIDTH;
        // Ivory for a moment each time it is copied, so that pressing the button shows.
        Ui.panel(graphics, x, y, w, STRIP, fresh ? Ui.IVORY : Ui.EDGE);
        if (state == InviteLink.State.OPENING) Ui.thinking(graphics, in, y + 6, Ui.CLAY_LIGHT);
        else Ui.star(graphics, in, y + 6, state == InviteLink.State.OPEN ? 3 : 0, state == InviteLink.State.OPEN ? Ui.CLAY_LIGHT : Ui.OAT_DARK);
        String id = switch (state) {
            case OPEN -> "label";
            case OPENING -> "opening";
            case FAILED -> "failed";
            case CLOSED -> "closed";
        };
        Component head = Component.translatable("killclaude.lobby.invite." + id);
        graphics.drawString(font, head, in + 11, y + 6, state == InviteLink.State.OPEN ? Ui.OAT_DARK : Ui.IVORY, false);
        if (state == InviteLink.State.OPEN) {
            int codeX = in + 11 + font.width(head) + 6;
            graphics.drawString(font, Ui.fit(font, InviteLink.address(), x + PAD + room - codeX), codeX, y + 6, Ui.CLAY_LIGHT, false);
        }
        Component under = Component.translatable("killclaude.lobby.invite." + (fresh ? "copied.title" : state == InviteLink.State.OPEN ? LobbyClient.members().size() > 1 ? "more" : "send" : id + ".sub"));
        Ui.fitted(graphics, font, under, in, y + 18, room, 1, fresh ? Ui.HEALTH : Ui.OAT_DARK, false);
        // How many are here, of how many there can be.
        Component count = Component.translatable("killclaude.lobby.party", LobbyClient.members().size(), PARTY);
        graphics.drawString(font, count, x + w - PAD - INVITE_WIDTH - PAD - font.width(count), y + 6, Ui.OAT_DARK, false);
    }

    /** How wide the classes are together. */
    private int all() {
        int count = StartingSet.values().length;
        return count * (each + GAP) - GAP;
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
        // Before the buttons: one of them lies on the strip.
        if (LobbyClient.inviting()) strip(graphics);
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
        Parts.text(graphics, font, set.describe(), x + PAD, y + PAD + 1, slotsX - 2 * PAD - x, 4, Ui.IVORY);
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

    /** Face, name and starting items, centred under the player's feet. The star is whoever hosts. */
    private void card(GuiGraphics graphics, LobbyPayload.Member member, Vec3 feet) {
        int x = screenX(feet) - CARD_WIDTH / 2, y = screenY(feet) + 4;
        boolean mine = minecraft.player != null && member.id().equals(minecraft.player.getUUID());
        Ui.panel(graphics, x, y, CARD_WIDTH, CARD_HEIGHT, mine ? Ui.IVORY : Ui.EDGE);
        Ui.face(graphics, member.id(), x + 5, y + 5, 16);
        boolean talks = Voice.talking(member.id());
        int room = CARD_WIDTH - 25 - 13 - (talks ? 11 : 0);
        graphics.drawString(font, Ui.fit(font, member.name(), room), x + 25, y + 5, Ui.IVORY, false);
        if (talks) VoiceMark.talking(graphics, x + CARD_WIDTH - 23, y + 5, Ui.HEALTH);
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
