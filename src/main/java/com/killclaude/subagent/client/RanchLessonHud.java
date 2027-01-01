package com.killclaude.subagent.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.meta.Worlds;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.ranch.Built;
import com.killclaude.ranch.food.Pantry;
import com.killclaude.subagent.Gear;
import com.killclaude.subagent.Herd;
import com.killclaude.subagent.Ranch;
import com.killclaude.subagent.RanchBook;
import com.killclaude.subagent.RanchBook.Step;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * What to do at the ranch, for somebody who has not done it yet (docs/RANCH.md §8): a few steps at the left edge, each ticked off when it was
 * done. One that can't be done yet is dim, or for sewing and dyeing not there at all. Only beside the rancher, gone while all that is left has to
 * wait, and never again once all of them are done.
 */
final class RanchLessonHud {
    private RanchLessonHud() {}

    private static final int WIDE = 150, PAD = 6, ROW = 10, GAP = 3, HEAD = 13, EDGE = 4;
    /** The words of a step that has to wait. */
    private static final int WAITS = 0xFF66655F;
    /** How long the ticks stay after the last one. */
    private static final long BYE_MS = 3000;

    private static boolean wasDone = true;
    private static long finished;

    static boolean possible(Step step) {
        return RanchBook.possible(step, MyProfile.get(Herd.PART), MyProfile.get(Gear.PART), MyProfile.get(Pantry.PART), MyProfile.get(Built.PART), MyProfile.get(Worlds.PART));
    }

    /** Sewing and dyeing are only heard of once they can be done. */
    private static boolean listed(int done, Step step) {
        return step != Step.SEW && step != Step.DYE || RanchBook.has(done, step) || possible(step);
    }

    static void render(GuiGraphics g) {
        Minecraft game = Minecraft.getInstance();
        if (game.player == null || game.options.hideGui || !Ranch.byRancher(game.player)) return;
        int done = MyProfile.get(RanchBook.LESSON);
        boolean all = RanchBook.shown().stream().allMatch(step -> RanchBook.has(done, step));
        if (all && !wasDone) finished = Util.getMillis();
        wasDone = all;
        if (all && Util.getMillis() - finished > BYE_MS || game.screen != null) return;
        List<Step> steps = new ArrayList<>(RanchBook.shown().stream().filter(step -> listed(done, step)).toList());
        Step next = steps.stream().filter(step -> !RanchBook.has(done, step) && possible(step)).findFirst().orElse(null);
        if (next == null && !all) return;
        Font font = game.font;
        List<List<FormattedCharSequence>> rows = new ArrayList<>(steps.stream()
                .map(step -> font.split(Component.translatable("killclaude.ranch.lesson." + step.name().toLowerCase(Locale.ROOT), Component.keybind("key.use")), WIDE - 2 * PAD - 11)).toList());
        int high = PAD + HEAD + rows.stream().mapToInt(lines -> lines.size() * ROW + GAP).sum() + PAD - GAP;
        // On a low screen the oldest ticks make room.
        for (int i = 0; i < rows.size() && high > g.guiHeight() - 2 * EDGE; ) {
            if (!RanchBook.has(done, steps.get(i))) {
                i++;
                continue;
            }
            steps.remove(i);
            high -= rows.remove(i).size() * ROW + GAP;
        }
        int x = 6, y = Math.max(EDGE, Math.min(g.guiHeight() / 3 - high / 2, g.guiHeight() - high - EDGE));
        Ui.panel(g, x, y, WIDE, high, Ui.EDGE);
        Ui.fitted(g, font, Fonts.display(Component.translatable(all ? "killclaude.ranch.lesson.done" : "killclaude.ranch.lesson.title")), x + PAD, y + PAD, WIDE - 2 * PAD, 1, Ui.CLAY_LIGHT, false);
        int ty = y + PAD + HEAD;
        for (int i = 0; i < rows.size(); i++) {
            Step step = steps.get(i);
            boolean has = RanchBook.has(done, step), now = step == next, waits = !has && !now && !possible(step);
            if (now) Ui.thinking(g, x + PAD, ty, Ui.CLAY);
            else Ui.star(g, x + PAD, ty, has ? 3 : 0, has ? Ui.HEALTH : waits ? WAITS : Ui.PLATE);
            for (FormattedCharSequence line : rows.get(i)) {
                g.drawString(font, line, x + PAD + 11, ty, has ? Ui.HEALTH : now ? Ui.IVORY : waits ? WAITS : Ui.PLATE, false);
                ty += ROW;
            }
            ty += GAP;
        }
    }
}
