package com.killclaude.client.hud;

import com.killclaude.net.RunStatusPayload;
import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;

/**
 * What to do next, in a line under the minimap (HUD_AND_UI §2u). The words are the pause screen's ({@link RunPanel}): both read
 * {@link RunStatusPayload#next}, which the run writes once. It blinks when it changes, so that nobody misses a new errand.
 */
final class GoalLine {
    private GoalLine() {}

    /** As wide as it may get. The map and the face under it are narrower: it grows to the left. */
    static final int WIDTH = 112;
    private static final int ROW = 9, PAD = 4, STAR = 9, GAP = 2;
    private static final long BLINKS_MS = 1800;

    private static String text = "";
    private static long since;

    static void reset() {
        text = "";
    }

    private static String now() {
        RunStatusPayload run = HudState.run();
        // The gate's card says more than this, and lies where this does.
        var said = run == null ? com.killclaude.world.hub.opening.client.GoalCard.showing() ? null : HudState.errand() : run.next().orElse(null);
        if (said == null) return "";
        String next = said.getString();
        return next.isEmpty() ? "" : next.substring(0, 1).toUpperCase(Locale.ROOT) + next.substring(1);
    }

    private static List<String> rows(Font font, String line) {
        return font.getSplitter().splitLines(FormattedText.of(line), WIDTH - 2 * PAD - STAR, Style.EMPTY).stream().map(FormattedText::getString).toList();
    }

    /** How much room it takes under the map now, the gap to what follows included. Nothing while there is nothing to do. */
    static int height() {
        String line = now();
        return line.isEmpty() ? 0 : rows(Minecraft.getInstance().font, line).size() * ROW + 2 * PAD - 1 + GAP;
    }

    /** How much it pushes down what stands under the map: nothing once the player has put it somewhere else. */
    static int room() {
        return HudLayout.Part.GOAL.changed() || Minecraft.getInstance().screen instanceof HudLayoutScreen ? 0 : height();
    }

    /** @param top the first free row under the map */
    static void render(GuiGraphics g, int top) {
        String line = now();
        long time = Util.getMillis();
        if (!line.equals(text)) {
            // Not for the first one of a run: the title of the world has those seconds.
            since = text.isEmpty() && HudState.run() != null ? 0 : time;
            text = line;
        }
        if (line.isEmpty()) return;
        Font font = Minecraft.getInstance().font;
        List<String> rows = rows(font, line);
        int w = rows.stream().mapToInt(font::width).max().orElse(0) + 2 * PAD + STAR, h = rows.size() * ROW + 2 * PAD - 1;
        int x = g.guiWidth() - DifficultyFace.MARGIN - w;
        boolean blink = time - since < BLINKS_MS && (time - since) / 150 % 2 == 0;
        Ui.panel(g, x, top, w, h, blink ? Ui.IVORY : Ui.EDGE);
        Ui.star(g, x + PAD, top + PAD, 3, blink ? Ui.IVORY : Ui.CLAY);
        int y = top + PAD;
        for (String row : rows) {
            g.drawString(font, row, x + PAD + STAR, y, blink ? Ui.IVORY : Ui.CLAY_LIGHT, false);
            y += ROW;
        }
    }
}
