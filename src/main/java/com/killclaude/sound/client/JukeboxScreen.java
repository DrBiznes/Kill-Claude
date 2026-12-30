package com.killclaude.sound.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.meta.Branches;
import com.killclaude.meta.Worlds;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.sound.JukeboxPayload;
import com.killclaude.sound.Track;
import com.killclaude.sound.Tracks;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** The records in the jukebox. One this player has not unlocked is a blank disc that does not say where it is from. */
final class JukeboxScreen extends Screen {
    private static final int WIDE = 300, PAD = 12, ROW = 18, ROWS = 9, PAGE = 2 * ROWS, TOP = 26, BOTTOM = 40, DISC = 14;

    private final BlockPos at;
    /** Without the records this computer has no file for (docs/SOUND.md §3d). */
    private final List<Tracks.Entry> all = Tracks.jukebox().stream().filter(entry -> Extras.has(entry.track())).toList();
    private final int open = (int) all.stream().filter(JukeboxScreen::isOpen).count();
    private int page, left, top;
    private Button stop;

    JukeboxScreen(BlockPos at) {
        super(Component.translatable("killclaude.jukebox.title"));
        this.at = at;
    }

    private static boolean isOpen(Tracks.Entry entry) {
        return entry.open(MyProfile.get(Worlds.PART), MyProfile.get(Branches.PART));
    }

    private static int tall() {
        return TOP + ROWS * ROW + BOTTOM;
    }

    @Override
    protected void init() {
        left = (width - WIDE) / 2;
        top = Math.max(0, (height - tall()) / 2);
        int half = (WIDE - 2 * PAD) / 2;
        for (int i = page * PAGE; i < Math.min(all.size(), (page + 1) * PAGE); i++) {
            int n = i % PAGE;
            addRenderableWidget(new Record(all.get(i), left + PAD + n / ROWS * half, top + TOP + n % ROWS * ROW, half - 4));
        }
        int y = top + tall() - PAD - 16;
        stop = addRenderableWidget(Button.builder(Component.translatable("killclaude.jukebox.stop"), b -> ask("")).bounds(left + WIDE - PAD - 50, y, 50, 18).build());
        stop.active = GameMusic.record() != null;
        if (all.size() > PAGE) addRenderableWidget(Button.builder(Component.literal(">"), b -> {
            page = (page + 1) * PAGE < all.size() ? page + 1 : 0;
            rebuildWidgets();
        }).bounds(left + WIDE - PAD - 72, y, 18, 18).build());
    }

    @Override
    public void tick() {
        stop.active = GameMusic.record() != null;
    }

    private void ask(String track) {
        PacketDistributor.sendToServer(new JukeboxPayload(at, track));
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        Ui.page(g, left, top, WIDE, tall());
        g.drawString(font, Fonts.display(title), left + PAD, top + PAD, Ui.SLATE, false);
        Component count = Fonts.small(open + " / " + all.size());
        g.drawString(font, count, left + WIDE - PAD - font.width(count), top + PAD - 1, Ui.SLATE_3, false);
        Track on = Extras.real(GameMusic.record());
        Component line = on != null ? Component.translatable("killclaude.jukebox.now", on.title(), on.by())
                : Component.translatable(open < all.size() ? "killclaude.jukebox.hint" : "killclaude.jukebox.all");
        g.drawString(font, Fonts.small(font.getSplitter().plainHeadByWidth(line.getString(), WIDE - 2 * PAD - (all.size() > PAGE ? 78 : 56), Fonts.SMALL_STYLE)), left + PAD, top + tall() - PAD - 12, Ui.SLATE_3, false);
    }

    /** The music goes on while you choose. */
    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private static void disc(GuiGraphics g, int x, int y, @Nullable Track track) {
        int edge = track == null ? Ui.OAT_DARK : Ui.SLATE, middle = track == null ? Ui.OAT : 0xFF000000 | track.colour();
        for (int row = 0; row < DISC; row++) {
            double dy = row + 0.5 - DISC / 2.0;
            int r = (int) Math.round(Math.sqrt(DISC * DISC / 4.0 - dy * dy));
            g.fill(x + DISC / 2 - r, y + row, x + DISC / 2 + r, y + row + 1, edge);
        }
        g.fill(x + 5, y + 4, x + 9, y + 10, middle);
        g.fill(x + 4, y + 5, x + 10, y + 9, middle);
        g.fill(x + 6, y + 6, x + 8, y + 8, edge);
    }

    private final class Record extends AbstractButton {
        private final Track track;

        Record(Tracks.Entry entry, int x, int y, int w) {
            super(x, y, w, ROW, isOpen(entry) ? entry.track().title() : Component.translatable("killclaude.jukebox.locked"));
            active = isOpen(entry);
            track = entry.track();
        }

        @Override
        public void onPress() {
            ask(track.id());
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            boolean on = track == GameMusic.record();
            if (active && (isHoveredOrFocused() || on)) g.fill(getX(), getY(), getX() + getWidth(), getY() + ROW - 1, on ? Ui.CLAY_LIGHT : Ui.OAT);
            disc(g, getX() + 2, getY() + 2, active ? track : null);
            g.drawString(font, Ui.fit(font, getMessage().getString(), getWidth() - 22), getX() + 20, getY() + 5, active ? Ui.SLATE : Ui.OAT_DARK, false);
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput out) {
            defaultButtonNarrationText(out);
        }
    }
}
