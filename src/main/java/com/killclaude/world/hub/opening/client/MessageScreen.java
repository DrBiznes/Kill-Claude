package com.killclaude.world.hub.opening.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.world.hub.opening.Stop;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Claude writes to you (docs/STORY.md §2c): a chat window in the HUD's own dark box, over the hub, before you pick a class for
 * the first time. He writes one message after the other while you watch, and your answer is the button under them. The star
 * beside his name is orange here, so that the gray one on the work orders looks wrong later. A click shows all of it at once.
 */
public final class MessageScreen extends Screen {
    private static final int WIDE = 244, EDGE = 10, HEAD = 20, ROW = 10, PAD = 5, GAP = 6, ANSWER = 20;
    /** Letters a second, and how long his star thinks before each message. */
    private static final float SPEED = 46;
    private static final int THINKS = 650;
    private static final String KEY = Stop.BASE + "message.";

    private final Runnable answered;
    private final long opened = Util.getMillis();
    private final List<List<FormattedCharSequence>> parts = new ArrayList<>();
    private int tall, top;
    private boolean whole;

    /** @param answered what Escape and the answer lead to */
    public MessageScreen(Runnable answered) {
        super(Component.translatable(KEY + "title"));
        this.answered = answered;
    }

    @Override
    protected void init() {
        parts.clear();
        tall = HEAD + GAP + ANSWER + EDGE;
        for (int i = 1; I18n.exists(KEY + i); i++) {
            // His own words are in his own font (HUD_AND_UI §1a).
            List<FormattedCharSequence> rows = font.split(Fonts.voice(Component.translatable(KEY + i)), WIDE - EDGE * 2 - PAD * 2 - 24);
            parts.add(rows);
            tall += rows.size() * ROW + PAD * 2 - 1 + GAP;
        }
        top = Math.max(4, (height - tall) / 2);
        Component go = Component.translatable(KEY + "go");
        int wide = Math.max(96, font.width(go) + 20);
        addRenderableWidget(Button.builder(go, b -> answered.run()).bounds((width + WIDE) / 2 - EDGE - wide, top + tall - EDGE - ANSWER, wide, ANSWER).build());
    }

    private static int length(List<FormattedCharSequence> rows) {
        int[] n = {0};
        for (FormattedCharSequence row : rows) row.accept((i, style, c) -> ++n[0] > 0);
        return n[0];
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        int x = (width - WIDE) / 2, y = top + HEAD + GAP;
        Ui.panel(g, x, top, WIDE, tall, Ui.EDGE);
        // Who is writing, and where from.
        Ui.star(g, x + EDGE, top + 7, 3, Ui.CLAY);
        g.drawString(font, Component.translatable(KEY + "from"), x + EDGE + 11, top + 7, Ui.IVORY, false);
        Component place = Fonts.small(Component.translatable(KEY + "place"));
        g.drawString(font, place, x + WIDE - EDGE - font.width(place), top + 6, Ui.OAT_DARK, false);
        g.fill(x + 3, top + HEAD, x + WIDE - 3, top + HEAD + 1, Ui.SLATE_3);
        long left = whole ? Long.MAX_VALUE : Util.getMillis() - opened;
        for (List<FormattedCharSequence> part : parts) {
            if (left <= 0) return;
            int high = part.size() * ROW + PAD * 2 - 1;
            if (left < THINKS) {
                Ui.thinking(g, x + EDGE + 2, y + PAD, Ui.CLAY);
                return;
            }
            left -= THINKS;
            int show = (int) Math.min(Integer.MAX_VALUE, left / 1000f * SPEED), all = length(part), wide = 0;
            for (FormattedCharSequence row : part) wide = Math.max(wide, font.width(row));
            g.fill(x + EDGE, y, x + EDGE + wide + PAD * 2, y + high, Ui.IVORY);
            g.fill(x + EDGE, y + high - 1, x + EDGE + wide + PAD * 2, y + high, Ui.OAT_DARK);
            int at = y + PAD, before = 0;
            for (FormattedCharSequence row : part) {
                int from = before;
                if (show > from) g.drawString(font, sink -> row.accept((i, style, c) -> from + i >= show || sink.accept(i, style, c)), x + EDGE + PAD, at, Ui.SLATE, false);
                int[] n = {0};
                row.accept((i, style, c) -> ++n[0] > 0);
                before += n[0];
                at += ROW;
            }
            if (show < all) return;
            left -= (long) (all / SPEED * 1000);
            y += high + GAP;
        }
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (super.mouseClicked(x, y, button)) return true;
        return whole = true;
    }

    /** Putting it away is an answer too: he is waiting outside. */
    @Override
    public void onClose() {
        answered.run();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Read aloud in full. */
    @Override
    public Component getNarrationMessage() {
        var all = Component.translatable(KEY + "from").append(". ");
        for (int i = 1; I18n.exists(KEY + i); i++) all.append(Component.translatable(KEY + i)).append(" ");
        return all;
    }
}
