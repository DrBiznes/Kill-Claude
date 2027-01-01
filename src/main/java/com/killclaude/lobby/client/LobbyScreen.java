package com.killclaude.lobby.client;

import com.killclaude.client.hubscreen.Parts;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.lobby.LobbyStage;
import com.killclaude.net.LobbyActionPayload;
import com.killclaude.net.LobbyActionPayload.Action;
import com.killclaude.net.LobbyPayload;
import com.killclaude.run.kits.StartingSet;
import com.killclaude.voice.client.Voice;
import com.killclaude.voice.client.VoiceClient;
import com.killclaude.voice.client.VoiceMark;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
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
import org.jetbrains.annotations.Nullable;

/**
 * Over the lobby's camera, which looks at the party on the quay with the port behind them: a plate under each place in the
 * row, and one dock along the bottom with the kits, what the chosen one is, and Play. A place nobody has yet is an empty
 * plate, and the first of those is the host's invite: the code, and a click copies it. Nothing is drawn over a body, and
 * the sky stays free. The chat stands over the heads, on the left. With more here than seats, a strip across the top says who plays and who
 * watches: you move yourself with its button, and whoever hosts moves anybody by clicking their name. Its look: docs/HUD_AND_UI.md §2h.
 */
final class LobbyScreen extends Screen {
    private static final int MARGIN = 6, GAP = 4, PAD = 6;
    /** The dock: how high, how wide at most, its two side columns, and the square of one starting item. */
    private static final int DOCK = 56, DOCK_WIDTH = 440, SIDE = 92, SLOT = 18;
    /** A plate, and how far under the feet it hangs. With the dock and the gaps this is {@link LobbyStage#UNDER_FEET}. */
    private static final int PLATE_WIDTH = 84, PLATE = 26, UNDER = 4;
    /** How long a plate shows that the code was just copied. */
    private static final int COPIED_MILLIS = 1500;
    /** The strip of seats across the top: its headings, the button at its end, a name at its widest, and a line. */
    private static final int HEADING = 56, SEAT_BUTTON = 76, NAME = 72, LINE = 13;
    private static final int DIM = 0x80C9BFAE, HOVER = 0x38D97757;

    /** For pictures of states this machine can't reach (dev): the invite as it would be, and whether it was just copied. */
    static @Nullable InviteLink.State pretend;
    static boolean pretendCopied;
    private static final String PRETEND_CODE = "ABCD-EFGH";

    private int left, top, wide, side;
    /** Where the first starting item is drawn, for the robot that points at it. */
    int slotsX, slotsY;
    private final Map<StartingSet, List<ItemStack>> items = new EnumMap<>(StartingSet.class);

    private Button go, voice;
    private InvitePlate invite;
    /** The list's buttons, and who they were made for. */
    private final List<Button> roster = new ArrayList<>();
    private List<LobbyPayload.Person> listed = List.of();

    LobbyScreen() {
        super(Component.translatable("killclaude.lobby.title"));
    }

    @Override
    protected void init() {
        StartingSet[] all = StartingSet.values();
        wide = Math.min(DOCK_WIDTH, width - 2 * MARGIN);
        left = (width - wide) / 2;
        top = height - MARGIN - DOCK;
        side = Math.min(SIDE, (wide - 2 * GAP) / 4);
        int row = (DOCK + 1) / all.length;
        for (int i = 0; i < all.length; i++) addRenderableWidget(new KitButton(all[i], left, top + i * row, side, row - 1));
        go = addRenderableWidget(new PlayButton(left + wide - side, top, side, DOCK));
        voice = addRenderableWidget(Button.builder(Component.translatable("killclaude.lobby.voice"), b -> VoiceClient.open(this)).bounds(left + wide - side, top + DOCK - row + 1, side, row - 1).build());
        invite = addRenderableWidget(new InvitePlate());
        roster.clear();
        listed = List.of();
        refresh();
    }

    @Override
    public void tick() {
        refresh();
    }

    private void refresh() {
        LobbyPayload.Person self = self();
        if (self == null) return;
        if (!listed.equals(LobbyClient.everyone())) list();
        go.active = LobbyClient.go() != LobbyPayload.Go.WAIT;
        go.setMessage(switch (LobbyClient.go()) {
            case WAIT -> Component.translatable("killclaude.lobby.button.wait");
            case PLAY -> Component.translatable("killclaude.lobby.button.play");
            case WATCH -> Component.translatable("killclaude.lobby.button.watch");
        });
        // Voices are for company.
        voice.visible = Voice.installed() && LobbyClient.everyone().size() > 1;
        go.setHeight(voice.visible ? DOCK - voice.getHeight() - 2 : DOCK);
        int place = invitePlace();
        invite.visible = place >= 0;
        if (place < 0) return;
        InviteLink.State state = state();
        invite.active = state != InviteLink.State.OPENING;
        invite.setMessage(Component.translatable("killclaude.lobby.invite." + switch (state) {
            case OPEN -> copied() ? "copied" : "copy";
            case FAILED -> "retry";
            default -> "open";
        }));
        invite.setTooltip(state == InviteLink.State.OPEN ? Tooltip.create(Component.translatable("killclaude.lobby.invite.send")) : null);
        invite.setRectangle(plateWidth(), PLATE, plateX(place), plateY());
    }

    // ---- Who plays and who watches ----------------------------------------------------------------

    /** Only with more here than there are seats. With fewer, whoever just wants to watch says so at the gate. */
    private boolean rostered() {
        return LobbyClient.everyone().size() > LobbyStage.PLACES;
    }

    private static long playing() {
        return LobbyClient.everyone().stream().filter(LobbyPayload.Person::plays).count();
    }

    /** Built again whenever somebody comes, goes or changes sides: a row of those who play, a row of those who watch, and what you can do. */
    private void list() {
        roster.forEach(this::removeWidget);
        roster.clear();
        listed = LobbyClient.everyone();
        LobbyPayload.Person self = self();
        if (self == null) return;
        // Somebody who watches needs a way to a seat also without the strip, say when others have left.
        if (!rostered()) {
            if (!self.plays()) roster.add(addRenderableWidget(Button.builder(Component.translatable("killclaude.lobby.seat.take"), b -> seat(self, true))
                    .bounds((width - SEAT_BUTTON) / 2, MARGIN, SEAT_BUTTON, 16).build()));
            return;
        }
        boolean full = playing() >= LobbyStage.PLACES;
        int room = stripWidth() - HEADING - SEAT_BUTTON - 2 * GAP;
        for (boolean plays : new boolean[] {true, false}) {
            List<LobbyPayload.Person> row = listed.stream().filter(p -> p.plays() == plays).toList();
            // More watchers than there are seats share the room.
            int each = Math.min(NAME, room / Math.max(LobbyStage.PLACES, row.size()));
            int x = stripLeft() + HEADING, y = MARGIN + 2 + (plays ? 0 : LINE);
            for (LobbyPayload.Person person : row) {
                Button name = Button.builder(Component.literal(person.name()), b -> seat(person, !person.plays())).bounds(x, y, each - 2, LINE - 1).build();
                name.active = self.host() && (person.plays() || !full);
                if (self.host()) name.setTooltip(Tooltip.create(Component.translatable(person.plays() ? "killclaude.lobby.seat.bench" : full ? "killclaude.lobby.seat.full" : "killclaude.lobby.seat.give")));
                roster.add(addRenderableWidget(name));
                x += each;
            }
        }
        Button mine = Button.builder(Component.translatable("killclaude.lobby.seat." + (self.plays() ? "sit_out" : full ? "full" : "take")), b -> seat(self, !self.plays()))
                .bounds(stripLeft() + stripWidth() - SEAT_BUTTON - 2, MARGIN + 2, SEAT_BUTTON, 2 * LINE - 1).build();
        mine.active = self.plays() || !full;
        roster.add(addRenderableWidget(mine));
    }

    private int stripWidth() {
        return Math.min(HEADING + LobbyStage.PLACES * NAME + SEAT_BUTTON + 2 * GAP, width - 2 * MARGIN);
    }

    private int stripLeft() {
        return (width - stripWidth()) / 2;
    }

    private static void seat(LobbyPayload.Person who, boolean play) {
        send(new LobbyActionPayload(play ? Action.SIT : Action.WATCH, who.id()));
    }

    private void strip(GuiGraphics graphics) {
        if (!rostered()) return;
        int x = stripLeft();
        Ui.panel(graphics, x, MARGIN, stripWidth(), 2 * LINE + 3, Ui.EDGE);
        Ui.fitted(graphics, font, Fonts.small(Component.translatable("killclaude.lobby.seat.playing", playing(), LobbyStage.PLACES)), x + PAD, MARGIN + 5, HEADING - PAD - 2, 1, Ui.IVORY, false);
        Ui.fitted(graphics, font, Fonts.small(Component.translatable("killclaude.lobby.seat.watching")), x + PAD, MARGIN + 5 + LINE, HEADING - PAD - 2, 1, Ui.OAT, false);
    }

    private static InviteLink.State state() {
        return pretend != null ? pretend : InviteLink.state();
    }

    private static boolean copied() {
        return pretend != null ? pretendCopied : InviteLink.copiedWithin(COPIED_MILLIS);
    }

    private void pressInvite() {
        if (pretend != null) return;
        if (InviteLink.state() == InviteLink.State.OPEN) InviteLink.copyAddress();
        else InviteLink.open();
    }

    /** Whether the row has places for more than me: not in a game that is closed to others. */
    private boolean company() {
        LobbyPayload.Member me = me();
        // Whoever watches sees the row too.
        return me == null ? self() != null : me.place() != LobbyStage.ALONE;
    }

    private static boolean taken(int place) {
        for (LobbyPayload.Member member : LobbyClient.members()) if (member.place() == place) return true;
        return false;
    }

    /** The place the next friend gets, where the host's invite stands; -1 without one. */
    private int invitePlace() {
        LobbyPayload.Person self = self();
        if (!LobbyClient.inviting() || !company() || self == null || !self.host()) return -1;
        for (int n = 0; n < LobbyStage.PLACES; n++) if (!taken(LobbyStage.order(n))) return LobbyStage.order(n);
        return -1;
    }

    private static void send(LobbyActionPayload payload) {
        PacketDistributor.sendToServer(payload);
    }

    private LobbyPayload.Person self() {
        UUID id = minecraft.player == null ? null : minecraft.player.getUUID();
        for (LobbyPayload.Person person : LobbyClient.everyone()) if (person.id().equals(id)) return person;
        return null;
    }

    /** Your place in the row; none while you watch. */
    private LobbyPayload.Member me() {
        UUID id = minecraft.player == null ? null : minecraft.player.getUUID();
        for (LobbyPayload.Member member : LobbyClient.members()) if (member.id().equals(id)) return member;
        return null;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (company()) {
            int next = invitePlace();
            for (int place = 0; place < LobbyStage.PLACES; place++) if (place != next && !taken(place)) empty(graphics, plateX(place), plateY());
        }
        for (LobbyPayload.Member member : LobbyClient.members()) plate(graphics, member);
        strip(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        LobbyPayload.Member me = me();
        StartingSet mine = me == null ? null : StartingSet.byId(me.set());
        if (mine != null) details(graphics, mine, mouseX, mouseY);
    }

    // ---- The dock ---------------------------------------------------------------------------------

    /** The kit you have: how it plays, and exactly what it starts with. Each item has its own tooltip. */
    private void details(GuiGraphics graphics, StartingSet set, int mouseX, int mouseY) {
        int x = left + side + GAP, w = wide - 2 * (side + GAP);
        Ui.panel(graphics, x, top, w, DOCK, Ui.EDGE);
        List<ItemStack> stacks = items(set);
        int slots = stacks.size() * SLOT, room = w - 3 * PAD - slots;
        // In a narrow window the items go under the words instead of beside them.
        boolean under = room < 84;
        slotsX = under ? x + PAD : x + w - PAD - slots;
        slotsY = under ? top + DOCK - PAD - SLOT + 1 : top + (DOCK - SLOT) / 2;
        Parts.text(graphics, font, set.describe(), x + PAD, top + PAD + 2, under ? w - 2 * PAD : room, under ? 2 : 4, Ui.IVORY);
        ItemStack pointed = ItemStack.EMPTY;
        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            int sx = slotsX + i * SLOT;
            boolean over = mouseX >= sx && mouseX < sx + SLOT && mouseY >= slotsY && mouseY < slotsY + SLOT;
            graphics.fill(sx, slotsY, sx + SLOT - 1, slotsY + SLOT - 1, over ? Ui.SLATE_3 : Ui.SLATE_2);
            graphics.renderItem(stack, sx, slotsY);
            graphics.renderItemDecorations(font, stack, sx, slotsY);
            if (over) pointed = stack;
        }
        if (!pointed.isEmpty()) graphics.renderTooltip(font, pointed, mouseX, mouseY);
    }

    /** One stack of each thing, however many it takes to carry them. */
    private List<ItemStack> items(StartingSet set) {
        return items.computeIfAbsent(set, StartingSet::shown);
    }

    // ---- The plates -------------------------------------------------------------------------------

    /** Narrower in a window where four would not fit side by side. */
    private int plateWidth() {
        // Never wider than the feet are apart: in the lowest windows the camera sees them closer together than a plate.
        int apart = Math.abs(screenX(LobbyStage.spot(1)) - screenX(LobbyStage.spot(0)));
        return Math.min(Math.min(PLATE_WIDTH, apart - 2), (width - 2 * MARGIN - 3 * 2) / LobbyStage.PLACES);
    }

    /** Under the feet of whoever stands in that place. In a window too narrow for that, the four share its width. */
    private int plateX(int place) {
        int w = plateWidth();
        if (place == LobbyStage.ALONE) return screenX(LobbyStage.spot(place)) - w / 2;
        int first = screenX(LobbyStage.spot(0)) - w / 2, last = screenX(LobbyStage.spot(LobbyStage.PLACES - 1)) - w / 2;
        if (first < MARGIN || last + w > width - MARGIN) {
            first = MARGIN;
            last = width - MARGIN - w;
        }
        return first + Math.round((last - first) * place / (LobbyStage.PLACES - 1f));
    }

    private int plateY() {
        return screenY(LobbyStage.spot(LobbyStage.ALONE)) + UNDER;
    }

    /** Face, name, kit and its weapon, under the player's feet. The star is whoever hosts, the bars whoever talks. Yours has the ivory edge. */
    private void plate(GuiGraphics graphics, LobbyPayload.Member member) {
        int w = plateWidth(), x = plateX(member.place()), y = plateY();
        boolean mine = minecraft.player != null && member.id().equals(minecraft.player.getUUID());
        int edge = mine ? Ui.IVORY : Ui.EDGE;
        Ui.panel(graphics, x, y, w, PLATE, edge);
        // A tick up to the feet it belongs to.
        graphics.fill(x + w / 2, y - UNDER + 1, x + w / 2 + 1, y, edge);
        Ui.face(graphics, member.id(), x + 5, y + 5, 16);
        int right = x + w - 5;
        if (member.host()) Ui.star(graphics, right -= 7, y + 5, 3, Ui.CLAY_LIGHT);
        if (LobbyClient.members().size() > 1 && Voice.installed()) {
            if (Voice.talking(member.id())) VoiceMark.talking(graphics, right -= 9, y + 5, Ui.HEALTH);
            else if (Voice.deaf(member.id())) VoiceMark.silent(graphics, right -= 9, y + 5, Ui.SLATE_3);
        }
        Ui.fitted(graphics, font, Component.literal(member.name()), x + 25, y + 5, right - 2 - (x + 25), 1, Ui.IVORY, false);
        StartingSet set = StartingSet.byId(member.set());
        if (set == null) return;
        Ui.fitted(graphics, font, Fonts.small(set.displayName()), x + 25, y + 14, w - 25 - 16, 1, Ui.OAT_DARK, false);
        // What they carry, for whoever can't tell it by the hand it is in.
        graphics.pose().pushPose();
        graphics.pose().translate(x + w - 13, y + 13, 0);
        graphics.pose().scale(0.625f, 0.625f, 1);
        graphics.renderItem(items(set).getFirst(), 0, 0);
        graphics.pose().popPose();
    }

    /** A place nobody has yet: only a dotted outline, so that it reads as room and not as a button. */
    private void empty(GuiGraphics graphics, int x, int y) {
        int w = plateWidth();
        for (int i = 0; i < w; i += 3) {
            graphics.fill(x + i, y, Math.min(x + i + 2, x + w), y + 1, DIM);
            graphics.fill(x + i, y + PLATE - 1, Math.min(x + i + 2, x + w), y + PLATE, DIM);
        }
        for (int i = 3; i < PLATE - 2; i += 3) {
            graphics.fill(x, y + i, x + 1, Math.min(y + i + 2, y + PLATE), DIM);
            graphics.fill(x + w - 1, y + i, x + w, Math.min(y + i + 2, y + PLATE), DIM);
        }
    }

    // ---- Where the party is on the screen ---------------------------------------------------------
    // The camera looks south, so west is right on the screen and only its pitch matters.

    private static double depth(Vec3 point) {
        double pitch = LobbyClient.pitch() * Mth.DEG_TO_RAD;
        return (point.z - LobbyStage.CAMERA.z) * Math.cos(pitch) + (LobbyStage.CAMERA.y - point.y) * Math.sin(pitch);
    }

    private double scale(Vec3 point) {
        return height / 2.0 / (Math.tan(LobbyStage.CAMERA_FOV / 2 * Mth.DEG_TO_RAD) * depth(point));
    }

    private int screenX(Vec3 point) {
        return (int) Math.round(width / 2.0 + (LobbyStage.CAMERA.x - point.x) * scale(point));
    }

    private int screenY(Vec3 point) {
        double pitch = LobbyClient.pitch() * Mth.DEG_TO_RAD;
        double up = (point.y - LobbyStage.CAMERA.y) * Math.cos(pitch) + (point.z - LobbyStage.CAMERA.z) * Math.sin(pitch);
        return (int) Math.round(height / 2.0 - up * scale(point));
    }

    /** How far the chat is lifted: to over the party's heads, where only the sky is. */
    static int chatLift() {
        if (!(net.minecraft.client.Minecraft.getInstance().screen instanceof LobbyScreen lobby)) return 0;
        return Math.max(0, lobby.height - 40 - (lobby.screenY(LobbyStage.spot(LobbyStage.ALONE).add(0, 2.1, 0)) - 4));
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

    /** One kit: icon and name. The one you have carries an ivory edge and a star. */
    private final class KitButton extends Button {
        private final StartingSet set;
        private final ItemStack icon;

        KitButton(StartingSet set, int x, int y, int width, int height) {
            super(x, y, width, height, set.displayName(), b -> send(new LobbyActionPayload(Action.CHOOSE, set.id())), DEFAULT_NARRATION);
            this.set = set;
            this.icon = items(set).get(0);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            LobbyPayload.Member me = me();
            super.renderWidget(graphics, mouseX, mouseY, partialTick);
            graphics.renderItem(icon, getX() + 3, getY() + (getHeight() - 16) / 2);
            if (me == null || !set.id().equals(me.set())) return;
            Ui.edge(graphics, getX(), getY(), getWidth(), getHeight(), Ui.IVORY);
            Ui.star(graphics, getX() + getWidth() - 11, getY() + (getHeight() - 7) / 2, 3, Ui.CLAY_LIGHT);
        }

        @Override
        public void renderString(GuiGraphics graphics, Font font, int colour) {
            LobbyPayload.Member me = me();
            int room = getWidth() - 23 - (me != null && set.id().equals(me.set()) ? 14 : 3);
            Ui.fitted(graphics, font, getMessage(), getX() + 23, getY() + (getHeight() - 8) / 2, room, 1, colour | 0xFF000000, false);
        }
    }

    /** The one main action, so the biggest button and the biggest word. What it says when it can't be pressed is drawn to fit. */
    private final class PlayButton extends Button {
        PlayButton(int x, int y, int width, int height) {
            super(x, y, width, height, Component.empty(), b -> send(new LobbyActionPayload(Action.PLAY)), DEFAULT_NARRATION);
        }

        @Override
        public void renderString(GuiGraphics graphics, Font font, int colour) {
            // Big, it is a heading: the display font. Small, it is a sentence about why it can't be pressed yet.
            Component big = Fonts.display(getMessage());
            boolean heading = active && font.width(big) * 2 <= getWidth() - 12;
            float size = heading ? 2 : 1;
            int tall = Math.round(8 * size);
            Ui.fitted(graphics, font, heading ? big : getMessage(), getX() + getWidth() / 2, getY() + (getHeight() - tall) / 2 + 1, getWidth() - 8, size, colour | 0xFF000000, true);
        }
    }

    /**
     * The host's invite, on the plate of the place the next friend will stand in: getting a code, the code (a click copies
     * it), no code (a click tries again), or, in a game that began closed, the offer to open it.
     */
    private final class InvitePlate extends Button {
        InvitePlate() {
            super(0, 0, PLATE_WIDTH, PLATE, Component.empty(), b -> pressInvite(), DEFAULT_NARRATION);
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            InviteLink.State state = state();
            int x = getX(), y = getY(), w = getWidth(), mid = x + w / 2;
            boolean over = active && isHoveredOrFocused(), fresh = state == InviteLink.State.OPEN && copied();
            Ui.panel(graphics, x, y, w, PLATE, fresh ? Ui.IVORY : over ? Ui.CLAY_LIGHT : Ui.EDGE);
            if (over) graphics.fill(x + 1, y + 1, x + w - 1, y + PLATE - 1, HOVER);
            switch (state) {
                case OPENING -> {
                    Ui.thinking(graphics, x + 6, y + 10, Ui.CLAY_LIGHT);
                    Ui.fitted(graphics, font, Component.translatable("killclaude.lobby.invite.opening"), x + 17, y + 9, w - 21, 1, Ui.OAT, false);
                }
                case OPEN -> {
                    Ui.fitted(graphics, font, Component.literal(pretend != null ? PRETEND_CODE : InviteLink.address()), mid, y + 5, w - 8, 1, fresh || over ? Ui.IVORY : Ui.CLAY_LIGHT, true);
                    Ui.fitted(graphics, font, Fonts.small(Component.translatable("killclaude.lobby.invite." + (fresh ? "copied" : "copy"))), mid, y + 14, w - 8, 1, fresh ? Ui.HEALTH : Ui.OAT_DARK, true);
                }
                case FAILED -> {
                    Ui.fitted(graphics, font, Component.translatable("killclaude.lobby.invite.failed"), mid, y + 5, w - 8, 1, Ui.OAT, true);
                    Ui.fitted(graphics, font, Component.translatable("killclaude.lobby.invite.retry"), mid, y + 15, w - 8, 1, over ? Ui.IVORY : Ui.CLAY_LIGHT, true);
                }
                case CLOSED -> {
                    // A plus, then what it does.
                    graphics.fill(x + 7, y + 12, x + 14, y + 13, Ui.CLAY_LIGHT);
                    graphics.fill(x + 10, y + 9, x + 11, y + 16, Ui.CLAY_LIGHT);
                    Ui.fitted(graphics, font, Component.translatable("killclaude.lobby.invite.open"), x + 18, y + 9, w - 22, 1, Ui.IVORY, false);
                }
            }
        }
    }
}
