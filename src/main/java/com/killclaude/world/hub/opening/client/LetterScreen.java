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
import org.jetbrains.annotations.Nullable;

/**
 * Claude's letter: an ivory page he writes while you watch, with his star at the end. The star is orange here, so that the gray
 * one on the work orders looks wrong later. A click shows the whole letter at once.
 */
public final class LetterScreen extends Screen {
    private static final int WIDE = 232, EDGE = 18, ROW = 11, GAP = 7;
    /** Letters a second. */
    private static final float SPEED = 48;
    private static final String KEY = Stop.BASE + "letter.";

    private final @Nullable Screen parent;
    private final Runnable answered;
    private final long opened = Util.getMillis();
    private final List<List<FormattedCharSequence>> parts = new ArrayList<>();
    private int tall, top;
    private boolean whole;

    /** @param parent where Escape leads, or null for the world */
    public LetterScreen(@Nullable Screen parent, Runnable answered) {
        super(Component.translatable(KEY + "title"));
        this.parent = parent;
        this.answered = answered;
    }

    @Override
    protected void init() {
        parts.clear();
        tall = EDGE * 2 + ROW;
        for (int i = 1; I18n.exists(KEY + i); i++) {
            List<FormattedCharSequence> rows = font.split(Fonts.voice(Component.translatable(KEY + i)), WIDE - EDGE * 2);
            parts.add(rows);
            tall += rows.size() * ROW + GAP;
        }
        top = Math.max(6, (height - tall - 28) / 2);
        addRenderableWidget(Button.builder(Component.translatable(KEY + "go"), b -> answered.run()).bounds((width - 120) / 2, top + tall + 8, 120, 20).build());
    }

    private static int length(FormattedCharSequence row) {
        int[] n = {0};
        row.accept((i, style, c) -> ++n[0] > 0);
        return n[0];
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(g, mouseX, mouseY, partialTick);
        int x = (width - WIDE) / 2, y = top + EDGE;
        Ui.page(g, x, top, WIDE, tall);
        int left = whole ? Integer.MAX_VALUE : (int) ((Util.getMillis() - opened) / 1000f * SPEED);
        for (List<FormattedCharSequence> part : parts) {
            for (FormattedCharSequence row : part) {
                int show = left;
                if (show > 0) g.drawString(font, sink -> row.accept((i, style, c) -> i >= show || sink.accept(i, style, c)), x + EDGE, y, Ui.SLATE, false);
                left -= length(row);
                y += ROW;
            }
            y += GAP;
        }
        if (left <= 0) return;
        Component signed = Fonts.voice(Component.translatable(KEY + "signed"));
        int at = x + WIDE - EDGE - font.width(signed);
        g.drawString(font, signed, at, y, Ui.SLATE, false);
        Ui.star(g, at - 12, y, whole ? 3 : Math.min(3, left / 8), Ui.CLAY);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (super.mouseClicked(x, y, button)) return true;
        return whole = true;
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Read aloud in full. */
    @Override
    public Component getNarrationMessage() {
        var all = Component.empty();
        for (int i = 1; I18n.exists(KEY + i); i++) all.append(Component.translatable(KEY + i)).append(" ");
        return all.append(Component.translatable(KEY + "signed"));
    }
}
