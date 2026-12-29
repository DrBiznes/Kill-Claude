package com.killclaude.client.hud;

import com.killclaude.net.RunScreenPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.util.FormattedCharSequence;

/**
 * How the run went, as a page, for whoever won or lost it (HUD_AND_UI §2p). It opens back in the hub and the game goes on behind it.
 * After a win the credits wait until it is closed: they never open over another screen.
 */
public final class ResultsScreen extends Screen {
    private static final int WIDTH = 270;
    private final RunScreenPayload results;
    private final List<FormattedCharSequence> rows = new ArrayList<>();
    private int top, high;

    ResultsScreen(RunScreenPayload results) {
        super(results.title());
        this.results = results;
    }

    @Override
    protected void init() {
        rows.clear();
        results.lines().forEach(line -> rows.addAll(font.split(line, WIDTH - 24)));
        high = Math.min(height - 12, 44 + rows.size() * 11 + 34);
        top = (height - high) / 2;
        addRenderableWidget(Button.builder(CommonComponents.GUI_CONTINUE, b -> onClose()).bounds(width / 2 - 60, top + high - 28, 120, 20).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int x = (width - WIDTH) / 2, colour = RunOver.colour(results);
        g.fill(0, 0, width, height, 0x66000000);
        Ui.panel(g, x, top, WIDTH, high, colour);
        g.fill(x + 10, top + 34, x + WIDTH - 10, top + 35, Ui.SLATE_3);
        g.pose().pushPose();
        g.pose().translate(width / 2f, top + 10, 0);
        float size = Math.min(2, (WIDTH - 24) / (float) Math.max(1, font.width(title)));
        g.pose().scale(size, size, 1);
        g.drawString(font, title, -font.width(title) / 2, 0, colour, false);
        g.pose().popPose();
        Ui.star(g, x + 8, top + 8, 3, colour);
        int y = top + 42;
        for (FormattedCharSequence row : rows) {
            if (y > top + high - 42) break;
            g.drawString(font, row, x + 12, y, Ui.IVORY, false);
            y += 11;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
