package com.killclaude.subagent.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Ranch;
import com.killclaude.subagent.RanchBook;
import com.killclaude.subagent.RanchBook.Step;
import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * What to do at the ranch, for somebody who has not done it yet (docs/SUBAGENTS.md §6a): three steps at the left edge, each ticked off
 * when it was done. Only beside the rancher, and never again once all three are. Whoever owns none reads how the first one is found.
 */
final class RanchLessonHud {
    private RanchLessonHud() {}

    private static final int WIDE = 150, PAD = 6, ROW = 10, GAP = 3, HEAD = 13;
    /** How long the three ticks stay after the last one. */
    private static final long BYE_MS = 3000;

    private static boolean wasDone = true;
    private static long finished;

    static void render(GuiGraphics g) {
        Minecraft game = Minecraft.getInstance();
        if (game.player == null || game.options.hideGui || !Ranch.byRancher(game.player)) return;
        int done = MyProfile.get(RanchBook.LESSON);
        boolean all = RanchBook.SHOWN.stream().allMatch(step -> RanchBook.has(done, step));
        if (all && !wasDone) finished = Util.getMillis();
        wasDone = all;
        if (all && Util.getMillis() - finished > BYE_MS || game.screen != null) return;
        Font font = game.font;
        boolean none = MyProfile.get(Herd.PART).all().isEmpty() && !all;
        List<List<FormattedCharSequence>> rows = none ? List.of(font.split(Component.translatable("killclaude.ranch.lesson.none"), WIDE - 2 * PAD))
                : RanchBook.SHOWN.stream().map(step -> font.split(Component.translatable("killclaude.ranch.lesson." + step.name().toLowerCase(Locale.ROOT), Component.keybind(step == Step.DUMMY ? "key.swapOffhand" : "key.use")), WIDE - 2 * PAD - 11)).toList();
        int high = PAD + HEAD + rows.stream().mapToInt(lines -> lines.size() * ROW + GAP).sum() + PAD - GAP;
        int x = 6, y = g.guiHeight() / 3 - high / 2;
        Ui.panel(g, x, y, WIDE, high, Ui.EDGE);
        Ui.fitted(g, font, Fonts.display(Component.translatable(all ? "killclaude.ranch.lesson.done" : "killclaude.ranch.lesson.title")), x + PAD, y + PAD, WIDE - 2 * PAD, 1, Ui.CLAY_LIGHT, false);
        int ty = y + PAD + HEAD;
        boolean next = true;
        for (int i = 0; i < rows.size(); i++) {
            boolean has = !none && RanchBook.has(done, RanchBook.SHOWN.get(i)), now = !none && !has && next;
            if (now) {
                next = false;
                Ui.thinking(g, x + PAD, ty, Ui.CLAY);
            } else if (!none) {
                Ui.star(g, x + PAD, ty, has ? 3 : 0, has ? Ui.HEALTH : Ui.PLATE);
            }
            for (FormattedCharSequence line : rows.get(i)) {
                g.drawString(font, line, x + PAD + (none ? 0 : 11), ty, none ? Ui.IVORY : has ? Ui.HEALTH : now ? Ui.IVORY : Ui.PLATE, false);
                ty += ROW;
            }
            ty += GAP;
        }
    }
}
