package com.killclaude.client.menu;

import com.killclaude.client.hud.Ui;
import com.killclaude.lobby.client.InviteLink;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

/**
 * Join a friend (docs/HUD_AND_UI.md §6): a second sheet of Claude's blue paper, laid where the main menu's plan lies, with one line to
 * paste the friend's invite code on. The bench goes on behind it. A code that is already in the clipboard is filled in. e4all finds the
 * way to the host, and what it says while it does stands under the line ({@link InviteLink.Joining}). An address still works, for a home network.
 */
final class JoinFriendScreen extends Screen {
    private static final Component HOW = Component.translatable("killclaude.menu.join.how");
    private static final Component WHERE = Component.translatable("killclaude.menu.join.where");
    private static final Component SAYS = Component.translatable("killclaude.menu.say.join");
    /** What the sheet's rooms are wide together, as on the main menu. */
    /** A long code holds every address of its host. */
    private static final int MAX = 4096;
    private static final int ROOMS = 216, PASTE = 62, FIELD_Y = 50, FIELD_H = 26, ROOMS_Y = 96, ROOMS_H = 46;

    private enum Note { NONE, FOUND, WRONG, NOTHING }

    /** A code on its way to its host, and what was last said about it: while it goes, or why it failed. */
    private InviteLink.@Nullable Joining joining;
    private String said = "";
    private boolean failed;

    private final MainMenuScreen parent;
    private @Nullable EditBox address;
    private FloorPlan.Room join;
    private FloorPlan plan;
    private Note note = Note.NONE;
    /** What we put in the field ourselves; typing anything else takes the note about it away. */
    private String filled = "";
    private int x, y;

    JoinFriendScreen(MainMenuScreen parent) {
        super(Component.translatable("killclaude.menu.join"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        x = MainMenuScreen.LEFT + MainMenuScreen.ROOMS_X;
        y = parent.sheetY() + MainMenuScreen.ROOMS_Y;
        String text;
        if (address != null) text = address.getValue();
        else {
            // The link a friend just sent is most likely still in the clipboard.
            String copied = InviteLink.clean(minecraft.keyboardHandler.getClipboard());
            boolean found = InviteLink.isCode(copied);
            text = filled = found ? InviteLink.tidy(copied) : minecraft.options.lastMpIp;
            if (found) note = Note.FOUND;
        }
        plan = new FloorPlan(x + ROOMS - 12, y + 8);
        address = addRenderableWidget(new EditBox(font, x + 8, y + FIELD_Y + 10, ROOMS - PASTE - 14, 10, Component.translatable("killclaude.menu.join.address")));
        address.setBordered(false);
        address.setMaxLength(MAX);
        address.setTextColor(Ui.IVORY);
        address.setHint(Component.translatable("killclaude.menu.join.hint").withColor(FloorPlan.FAINT));
        address.setResponder(typed -> changed());
        room("join.paste", x + ROOMS - PASTE, y + FIELD_Y, PASTE, FIELD_H, null, this::paste);
        join = room("join.go", x, y + ROOMS_Y, 136, ROOMS_H, "party", this::connect).big();
        room("join.back", x + 136, y + ROOMS_Y, ROOMS - 136, ROOMS_H, "door", this::onClose);
        address.setValue(text);
        changed();
    }

    private FloorPlan.Room room(String id, int x, int y, int w, int h, @Nullable String icon, Runnable press) {
        return addRenderableWidget(plan.add(new FloorPlan.Room(id, x, y, w, h, Component.translatable("killclaude.menu." + id), icon, b -> press.run())));
    }

    @Override
    protected void setInitialFocus() {
        setInitialFocus(address);
    }

    /** The window's new size is the bench's too. */
    @Override
    public void resize(Minecraft minecraft, int width, int height) {
        parent.resize(minecraft, width, height);
        super.resize(minecraft, width, height);
    }

    private String typed() {
        return InviteLink.clean(address.getValue());
    }

    private boolean valid() {
        // Minecraft's own check lets spaces through.
        return InviteLink.isCode(typed()) || typed().matches("[\\p{L}\\p{N}._:\\[\\]-]+") && ServerAddress.isValidAddress(typed());
    }

    private void changed() {
        if (join == null) return;
        join.active = valid() && joining == null;
        if (!address.getValue().equals(filled) && joining == null) said = "";
        if (!address.getValue().equals(filled)) note = Note.NONE;
        if (note == Note.NONE && !typed().isEmpty() && !join.active) note = Note.WRONG;
        else if (note == Note.WRONG && (join.active || typed().isEmpty())) note = Note.NONE;
    }

    private void paste() {
        String copied = InviteLink.clean(minecraft.keyboardHandler.getClipboard());
        if (copied.isEmpty()) {
            note = Note.NOTHING;
            return;
        }
        if (copied.length() > MAX) return;
        copied = InviteLink.tidy(copied);
        filled = copied;
        address.setValue(copied);
        note = valid() ? Note.FOUND : Note.WRONG;
        setFocused(address);
    }

    private void connect() {
        if (!valid() || joining != null) return;
        String to = typed();
        if (InviteLink.isCode(to) && InviteLink.hasE4all()) {
            said = "";
            failed = false;
            joining = InviteLink.Joining.start(this, InviteLink.tidy(to));
            changed();
            return;
        }
        minecraft.options.lastMpIp = to;
        minecraft.options.save();
        ConnectScreen.startConnecting(this, minecraft, ServerAddress.parseString(to), new ServerData("Kill Claude", to, ServerData.Type.OTHER), false, null);
    }

    @Override
    public void tick() {
        if (joining == null) return;
        joining.tick();
        said = joining.says();
        // Still here and no longer on its way: it failed, and what it said last is why.
        if (!joining.busy() && !said.isBlank()) {
            failed = true;
            joining = null;
            changed();
        }
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (getFocused() == address && (key == 257 || key == 335) && join.active) {
            connect();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    /** The bench, and on it the sheet with everything that is not a button. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        parent.behind(g, SAYS);
        FloorPlan.sheet(g, MainMenuScreen.LEFT, parent.sheetY(), MainMenuScreen.SHEET_W, MainMenuScreen.SHEET_H);
        FloorPlan.drawIcon(g, FloorPlan.icon("mail"), x + 3, y + 5, FloorPlan.LINE);
        g.pose().pushPose();
        g.pose().translate(x + 23, y + 5, 0);
        g.pose().scale(2, 2, 1);
        g.drawString(font, title, 0, 0, Ui.IVORY, false);
        g.pose().popPose();
        lines(g, HOW, y + 26, 2, FloorPlan.LINE);

        // The line to write on: a room without a door, lit while it has the keys.
        int w = ROOMS - PASTE, top = y + FIELD_Y, wall = address.isFocused() ? Ui.IVORY : FloorPlan.LINE;
        g.fill(x, top, x + w + 2, top + FIELD_H + 2, wall);
        g.fill(x + 2, top + 2, x + w, top + FIELD_H, 0xFF1D3F73);

        Component says = switch (note) {
            case FOUND -> Component.translatable("killclaude.menu.join.found");
            case WRONG -> Component.translatable("killclaude.menu.join.wrong");
            case NOTHING -> Component.translatable("killclaude.menu.join.nothing");
            case NONE -> null;
        };
        if (joining != null) {
            Ui.thinking(g, x + 3, top + FIELD_H + 6, Ui.CLAY_LIGHT);
            g.drawString(font, Ui.fit(font, said.isBlank() ? Component.translatable("killclaude.menu.join.going").getString() : said.replace('\n', ' '), ROOMS - 16), x + 14, top + FIELD_H + 6, Ui.IVORY, false);
        } else if (says != null && !failed) {
            Ui.star(g, x + 3, top + FIELD_H + 6, note == Note.FOUND ? 3 : 0, Ui.CLAY_LIGHT);
            g.drawString(font, Ui.fit(font, says.getString(), ROOMS - 16), x + 14, top + FIELD_H + 6, note == Note.FOUND ? Ui.IVORY : Ui.CLAY_LIGHT, false);
        }
        // Why it failed is e4all's own advice, and takes the room of ours.
        if (failed) lines(g, Component.literal(said.replace('\n', ' ')), y + ROOMS_Y + ROOMS_H + 8, 4, Ui.CLAY_LIGHT);
        else lines(g, WHERE, y + ROOMS_Y + ROOMS_H + 8, 2, FloorPlan.SOFT);
    }

    private void lines(GuiGraphics g, Component text, int at, int most, int colour) {
        List<FormattedCharSequence> lines = font.split(text, ROOMS - 6);
        for (int i = 0; i < Math.min(most, lines.size()); i++) g.drawString(font, lines.get(i), x + 3, at + i * 10, colour, false);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        plan.head(g);
    }

    @Override
    public void onClose() {
        if (joining != null) joining.stop();
        joining = null;
        parent.front();
        minecraft.setScreen(parent);
    }
}
