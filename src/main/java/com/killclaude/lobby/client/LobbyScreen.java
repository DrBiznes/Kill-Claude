package com.killclaude.lobby.client;

import com.killclaude.lobby.LobbyStage;
import com.killclaude.net.LobbyActionPayload;
import com.killclaude.net.LobbyActionPayload.Action;
import com.killclaude.net.LobbyPayload;
import com.killclaude.run.kits.StartingSet;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Over the lobby's camera: a name card under each player, the starting sets, and Ready or Go. The host also
 * gets the invite address. The world stays visible behind it, and so does the chat.
 */
final class LobbyScreen extends Screen {
    private static final int SET_WIDTH = 84, GAP = 4, ROW = 20, MARGIN = 8;
    private static final int WHITE = 0xFFFFFFFF, MUTED = 0xFFC9C2B8, GOOD = 0xFF9BE38A, PANEL = 0xA0181512;
    private static final int COPIED_TICKS = 30;

    private final Map<StartingSet, Button> sets = new EnumMap<>(StartingSet.class);
    private Button go, invite;
    private int copied;

    LobbyScreen() {
        super(Component.translatable("killclaude.lobby.title"));
    }

    @Override
    protected void init() {
        StartingSet[] all = StartingSet.values();
        int left = (width - (all.length * (SET_WIDTH + GAP) - GAP)) / 2;
        int y = height - MARGIN - 2 * ROW - GAP;
        for (int i = 0; i < all.length; i++) {
            StartingSet set = all[i];
            sets.put(set, addRenderableWidget(Button.builder(set.displayName(), b -> send(new LobbyActionPayload(Action.CHOOSE, set.id())))
                    .bounds(left + i * (SET_WIDTH + GAP), y, SET_WIDTH, ROW).build()));
        }
        go = addRenderableWidget(Button.builder(Component.empty(), b -> pressGo()).bounds(width / 2 - 75, y + ROW + GAP, 150, ROW).build());
        invite = addRenderableWidget(Button.builder(Component.empty(), b -> pressInvite()).bounds(width - MARGIN - 90, MARGIN + 14, 90, ROW).build());
        refresh();
    }

    @Override
    public void tick() {
        if (copied > 0) copied--;
        refresh();
    }

    private void refresh() {
        LobbyPayload.Member me = me();
        if (me == null) return;
        sets.forEach((set, button) -> button.active = !me.ready() && !set.id().equals(me.set()));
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
        graphics.drawCenteredString(font, Component.translatable("killclaude.lobby.pick"), width / 2, height - MARGIN - 2 * ROW - GAP - 12, WHITE);
        if (InviteLink.canHost()) {
            Component line = switch (InviteLink.state()) {
                case OPEN -> Component.translatable("killclaude.lobby.invite.address", InviteLink.address());
                case OPENING -> Component.translatable("killclaude.lobby.invite.opening");
                case FAILED -> Component.translatable("killclaude.lobby.invite.failed");
                case CLOSED -> Component.translatable("killclaude.lobby.invite.closed");
            };
            int textWidth = font.width(line);
            graphics.fill(width - MARGIN - textWidth - 4, MARGIN - 3, width - MARGIN + 4, MARGIN + 11, PANEL);
            graphics.drawString(font, line, width - MARGIN - textWidth, MARGIN, WHITE);
        }
    }

    /** Name, set and state, centred under the player's feet. */
    private void card(GuiGraphics graphics, LobbyPayload.Member member, Vec3 feet) {
        Component name = Component.literal(member.name());
        StartingSet set = StartingSet.byId(member.set());
        Component setName = set == null ? Component.empty() : set.displayName();
        Component state = Component.translatable("killclaude.lobby." + (member.host() ? "host" : member.ready() ? "ready" : "not_ready"));
        int half = Math.max(font.width(name), Math.max(font.width(setName), font.width(state))) / 2 + 5;
        int x = screenX(feet), y = screenY(feet) + 4;
        graphics.fill(x - half, y, x + half, y + 36, PANEL);
        graphics.drawCenteredString(font, name, x, y + 3, WHITE);
        graphics.drawCenteredString(font, setName, x, y + 14, MUTED);
        graphics.drawCenteredString(font, state, x, y + 25, member.ready() || member.host() ? GOOD : MUTED);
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
}
