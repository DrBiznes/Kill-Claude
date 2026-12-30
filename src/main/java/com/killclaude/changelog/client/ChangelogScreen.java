package com.killclaude.changelog.client;

import com.killclaude.changelog.Changelog;
import com.killclaude.changelog.Changelog.Version;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * What's new (docs/HUD_AND_UI.md §6c): the versions down the left, newest first, and what the chosen one changed on the right. A long
 * version lists its headings under its name, and a click on one scrolls there.
 */
public final class ChangelogScreen extends Screen {
    private static final int WIDE = 420, TALL = 252, PAD = 12, TOP = 28, BOTTOM = 34, SIDE = 98, HEAD = 17;
    private static final int ROW = 14, SMALL_ROW = 11, LINE = 10, BAR = 3;
    /** Clay and green dark enough to read as small text on the page. */
    private static final int CLAY_INK = 0xFFB4553A, FIX_INK = 0xFF3F8370;
    private static final Style STRONG = Style.EMPTY.withColor(Ui.SLATE & 0xFFFFFF);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);

    private final @Nullable Screen from;
    private final Changelog notes;
    private final String current = News.version();
    /** Whether the notes still being made are those of this very build. */
    private final boolean wipIsThis;
    private int chosen;

    private int left, top, wide, tall;
    private int paneX, paneY, paneW, paneH;
    private final List<Row> rows = new ArrayList<>();
    private final List<Drawn> drawn = new ArrayList<>();
    private final List<int[]> marks = new ArrayList<>();
    /** Where each heading of the chosen version begins. */
    private final List<Integer> headings = new ArrayList<>();
    private int textTall;
    private double scroll, shown, sideScroll;
    private boolean dragging;
    private long last = Util.getMillis();

    private record Drawn(FormattedCharSequence text, int x, int y, int colour) {}

    /** @param from where Done and Escape lead back to */
    public ChangelogScreen(@Nullable Screen from) {
        super(Component.translatable("killclaude.changelog.title"));
        this.from = from;
        notes = News.read();
        List<Version> all = notes.versions();
        wipIsThis = !current.isEmpty() && all.stream().noneMatch(v -> !v.wip() && (v.name().equals(current) || current.startsWith(v.name() + "-"))) && all.stream().anyMatch(v -> v.wip() && !v.name().equals(current));
        for (int i = 0; i < all.size(); i++) if (isThis(all.get(i))) chosen = i;
        News.markRead();
    }

    /** Every build of a version (0.2.0-b5) reads that version's one entry (0.2.0). */
    private boolean isThis(Version version) {
        if (version.wip()) return wipIsThis;
        return version.name().equals(current) || current.startsWith(version.name() + "-");
    }

    private Component label(Version version) {
        if (!version.wip()) return Component.literal(version.name());
        return wipIsThis ? Component.literal(current) : Component.translatable("killclaude.changelog.next");
    }

    /** Beside the version's name: its day, or that it is not out. */
    private Component when(Version version) {
        if (version.wip()) return wipIsThis ? Component.empty() : Component.translatable("killclaude.changelog.next.after", version.name());
        if (version.date().isEmpty()) return Component.empty();
        try {
            return Component.literal(DAY.format(LocalDate.parse(version.date())));
        } catch (DateTimeParseException e) {
            return Component.literal(version.date());
        }
    }

    // ---- Laying out -------------------------------------------------------------------------------

    @Override
    protected void init() {
        wide = Math.min(width - 16, WIDE);
        tall = Math.min(height - 12, TALL);
        left = (width - wide) / 2;
        top = (height - tall) / 2;
        paneX = left + PAD + SIDE + 12;
        paneY = top + TOP + HEAD;
        paneW = left + wide - PAD - BAR - 5 - paneX;
        paneH = top + tall - BOTTOM - paneY;
        layOut();
        rows.clear();
        List<Version> all = notes.versions();
        int y = 0;
        for (int i = 0; i < all.size(); i++) {
            int version = i;
            rows.add(addRenderableWidget(new Row(label(all.get(i)), y, -1, version, isThis(all.get(i)), b -> choose(version))));
            y += ROW;
            if (i != chosen) continue;
            List<Changelog.Heading> parts = all.get(i).blocks().stream().filter(b -> b instanceof Changelog.Heading).map(b -> (Changelog.Heading) b).toList();
            // One heading is no list.
            if (parts.size() < 2) continue;
            for (int j = 0; j < parts.size(); j++) {
                int part = j;
                rows.add(addRenderableWidget(new Row(Component.literal(parts.get(j).text()), y, part, version, false, b -> scrollTo(headings.get(part)))));
                y += SMALL_ROW;
            }
            y += 3;
        }
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> onClose()).bounds(left + wide - PAD - 60, top + tall - PAD - 18, 60, 18).build());
        scroll = Mth.clamp(scroll, 0, most());
        shown = scroll;
        placeRows();
    }

    /** The chosen version as lines of text, from 0 down. */
    private void layOut() {
        drawn.clear();
        marks.clear();
        headings.clear();
        int y = 0;
        if (chosen < notes.versions().size()) {
            for (Changelog.Block block : notes.versions().get(chosen).blocks()) {
                switch (block) {
                    case Changelog.Heading heading -> {
                        if (y > 0) y += 7;
                        headings.add(y);
                        y = text(Fonts.display(heading.text()), 0, y, CLAY_INK);
                        marks.add(new int[] {0, y, paneW, 1, Ui.OAT});
                        y += 5;
                    }
                    case Changelog.Text text -> y = text(runs(text.text(), false), 0, y, Ui.SLATE_3) + 4;
                    case Changelog.Item item -> {
                        int in = 9 + 10 * item.depth();
                        if (item.depth() == 0) marks.add(new int[] {in - 7, y + 3, 3, 3, item.fix() ? FIX_INK : Ui.CLAY});
                        else marks.add(new int[] {in - 7, y + 4, 3, 1, Ui.OAT_DARK});
                        y = text(runs(item.text(), item.fix()), in, y, Ui.SLATE_3) + 3;
                    }
                }
            }
        }
        textTall = y;
    }

    private MutableComponent runs(List<Changelog.Run> runs, boolean fix) {
        MutableComponent out = Component.empty();
        if (fix) out.append(Component.translatable("killclaude.changelog.fix").withStyle(Style.EMPTY.withColor(FIX_INK & 0xFFFFFF))).append(" ");
        for (Changelog.Run run : runs) out.append(Component.literal(run.text()).withStyle(run.strong() ? STRONG : Style.EMPTY));
        return out;
    }

    /** @return where the next line goes */
    private int text(Component text, int x, int y, int colour) {
        for (FormattedCharSequence line : font.split(text, paneW - x)) {
            drawn.add(new Drawn(line, x, y, colour));
            y += LINE;
        }
        return y;
    }

    // ---- Moving about -----------------------------------------------------------------------------

    private void choose(int version) {
        if (version == chosen || version < 0 || version >= notes.versions().size()) return;
        chosen = version;
        scroll = 0;
        rebuildWidgets();
    }

    private double most() {
        return Math.max(0, textTall - paneH);
    }

    private void scrollTo(double y) {
        scroll = Mth.clamp(y, 0, most());
    }

    private int sideHeight() {
        return top + tall - BOTTOM - (top + TOP);
    }

    private double sideMost() {
        if (rows.isEmpty()) return 0;
        Row end = rows.get(rows.size() - 1);
        return Math.max(0, end.at + end.getHeight() - sideHeight());
    }

    /** The rows that the column has no room for are not there to be clicked. */
    private void placeRows() {
        sideScroll = Mth.clamp(sideScroll, 0, sideMost());
        int from = top + TOP, to = from + sideHeight();
        for (Row row : rows) {
            row.setY(from + row.at - (int) sideScroll);
            row.visible = row.getY() >= from && row.getY() + row.getHeight() <= to;
        }
    }

    /** The heading whose changes are at the top of the page. */
    private int reading() {
        int part = 0;
        for (int i = 0; i < headings.size(); i++) if (headings.get(i) <= scroll + 12) part = i;
        return part;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX < paneX - 6) {
            sideScroll -= scrollY * ROW * 2;
            placeRows();
        } else scrollTo(scroll - scrollY * LINE * 3);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        // Arrows, Page keys, Home and End, for whoever has no wheel. Left and right change the version.
        switch (key) {
            case 265 -> scrollTo(scroll - LINE * 3);
            case 264 -> scrollTo(scroll + LINE * 3);
            case 266 -> scrollTo(scroll - paneH + LINE * 2);
            case 267 -> scrollTo(scroll + paneH - LINE * 2);
            case 268 -> scrollTo(0);
            case 269 -> scrollTo(most());
            case 263 -> choose(chosen - 1);
            case 262 -> choose(chosen + 1);
            default -> {
                return super.keyPressed(key, scan, modifiers);
            }
        }
        return true;
    }

    private int barX() {
        return left + wide - PAD - BAR;
    }

    private int knob() {
        return Math.max(14, (int) (paneH * (double) paneH / (paneH + most())));
    }

    private void drag(double mouseY) {
        int knob = knob();
        if (paneH > knob) scrollTo((mouseY - paneY - knob / 2.0) / (paneH - knob) * most());
        shown = scroll;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && most() > 0 && mouseX >= barX() - 3 && mouseX < barX() + BAR + 4 && mouseY >= paneY && mouseY < paneY + paneH) {
            dragging = true;
            drag(mouseY);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (!dragging) return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        drag(mouseY);
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(from);
    }

    // ---- Drawing ----------------------------------------------------------------------------------

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        Ui.page(g, left, top, wide, tall);
        Ui.star(g, left + PAD, top + PAD, 3, Ui.CLAY);
        g.drawString(font, Fonts.display(title), left + PAD + 11, top + PAD, Ui.SLATE, false);
        Component have = Fonts.small(Component.translatable("killclaude.changelog.have", current));
        g.drawString(font, have, left + wide - PAD - font.width(have), top + PAD - 1, Ui.SLATE_3, false);
        g.fill(paneX - 7, top + TOP, paneX - 6, top + tall - BOTTOM, Ui.OAT);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        long now = Util.getMillis();
        shown += (scroll - shown) * (1 - Math.exp((last - now) / 55.0));
        if (Math.abs(scroll - shown) < 0.4) shown = scroll;
        last = now;
        super.render(g, mouseX, mouseY, partialTick);
        if (notes.versions().isEmpty()) {
            g.drawString(font, Component.translatable("killclaude.changelog.none"), left + PAD, top + TOP + 2, Ui.SLATE_3, false);
            return;
        }
        Version version = notes.versions().get(chosen);
        g.drawString(font, Fonts.display(label(version)), paneX, top + TOP + 1, Ui.SLATE, false);
        Component when = Fonts.small(when(version));
        g.drawString(font, when, paneX + paneW + BAR + 5 - font.width(when), top + TOP, Ui.SLATE_3, false);
        g.fill(paneX, paneY - 5, paneX + paneW + BAR + 5, paneY - 4, Ui.OAT_DARK);

        int off = (int) Math.round(shown);
        g.enableScissor(paneX, paneY, paneX + paneW, paneY + paneH);
        for (int[] mark : marks) g.fill(paneX + mark[0], paneY + mark[1] - off, paneX + mark[0] + mark[2], paneY + mark[1] + mark[3] - off, mark[4]);
        for (Drawn line : drawn) {
            int y = paneY + line.y() - off;
            if (y > paneY - LINE && y < paneY + paneH) g.drawString(font, line.text(), paneX + line.x(), y, line.colour(), false);
        }
        g.disableScissor();
        if (drawn.isEmpty()) g.drawString(font, Component.translatable("killclaude.changelog.none"), paneX, paneY, Ui.SLATE_3, false);
        if (most() > 0) {
            int bar = barX(), knob = knob(), at = (int) ((paneH - knob) * shown / most());
            boolean lit = dragging || mouseX >= bar - 3 && mouseX < bar + BAR + 4 && mouseY >= paneY && mouseY < paneY + paneH;
            g.fill(bar, paneY, bar + BAR, paneY + paneH, Ui.OAT);
            g.fill(bar, paneY + at, bar + BAR, paneY + at + knob, lit ? Ui.CLAY : Ui.OAT_DARK);
            // More below: the page fades out instead of ending in half a line.
            if (shown < most() - 1) g.fillGradient(paneX, paneY + paneH - 12, paneX + paneW, paneY + paneH, Ui.IVORY & 0xFFFFFF, Ui.IVORY);
            if (shown > 1) g.fillGradient(paneX, paneY, paneX + paneW, paneY + 8, Ui.IVORY, Ui.IVORY & 0xFFFFFF);
        }
    }

    /** A version in the left column, or one of the chosen version's headings under it. */
    private final class Row extends Button {
        /** From the top of the column. */
        final int at;
        private final int part, version;
        private final boolean star;

        Row(Component text, int at, int part, int version, boolean star, OnPress press) {
            super(left + PAD, 0, SIDE, part < 0 ? ROW - 1 : SMALL_ROW, text, press, DEFAULT_NARRATION);
            this.at = at;
            this.part = part;
            this.version = version;
            this.star = star;
        }

        @Override
        protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            Font font = Minecraft.getInstance().font;
            boolean lit = isHovered() || isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard();
            int x = getX(), y = getY();
            if (part < 0) {
                boolean open = version == chosen;
                if (open || lit) g.fill(x, y, x + width, y + height, open ? Ui.OAT : 0xFFF0EBE1);
                if (open) g.fill(x, y, x + 2, y + height, Ui.CLAY);
                g.drawString(font, Ui.fit(font, getMessage().getString(), width - (star ? 22 : 10)), x + 6, y + 3, open || lit ? Ui.SLATE : Ui.SLATE_3, false);
                if (star) Ui.star(g, x + width - 11, y + 3, 3, Ui.CLAY);
            } else {
                boolean here = part == reading();
                if (lit) g.fill(x + 8, y, x + width, y + height, 0xFFF0EBE1);
                g.fill(x + 8, y, x + 9, y + height, here ? Ui.CLAY : Ui.OAT);
                g.drawString(font, Ui.fit(font, getMessage().getString(), width - 16), x + 13, y + 2, here ? CLAY_INK : lit ? Ui.SLATE : Ui.SLATE_3, false);
            }
        }
    }

    // ---- For the robot ------------------------------------------------------------------------------

    public int versions() {
        return notes.versions().size();
    }

    public void show(int version, double at) {
        choose(version);
        scrollTo(at * most());
        shown = scroll;
    }

    public boolean scrolls() {
        return most() > 0;
    }
}
