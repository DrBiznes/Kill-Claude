package com.killclaude.client.hud;

import com.killclaude.net.HudPayload;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;

/**
 * Draws every vanilla boss bar our way (HUD_AND_UI §2c). A boss: grey renovation plates come off the friendly
 * colour under them, and a star lights for each round won. A wave: one lamp for each enemy, going out. Any other
 * bar is a plain clay line, with how far it is if a world is loading.
 */
final class FightBars {
    private FightBars() {}

    private static final int BOSS_WIDTH = 190, WAVE_WIDTH = 126, HEIGHT = 19, MAX_LAMPS = 24;

    static void onBar(CustomizeGuiOverlayEvent.BossEventProgress event) {
        GuiGraphics g = event.getGuiGraphics();
        LerpingBossEvent bar = event.getBossEvent();
        HudPayload.Fight fight = HudState.fight(bar.getId());
        Font font = Minecraft.getInstance().font;
        String name = bar.getName().getString();
        // Vanilla's first bar is at 12, under its name. Ours holds its own name.
        int y = event.getY() - 6;
        boolean boss = fight != null && fight.boss();
        String share = isLoading(bar) ? Math.round(bar.getProgress() * 100) + "%" : "";
        int w = boss ? BOSS_WIDTH : Math.max(WAVE_WIDTH, font.width(name) + (share.isEmpty() ? 12 : 24 + font.width("100%")));
        int x = g.guiWidth() / 2 - w / 2;
        Ui.panel(g, x, y, w, HEIGHT, Ui.EDGE);
        if (boss) {
            Ui.fitted(g, font, Fonts.display(name), x + 6, y + 3, w - 45, 1, Ui.IVORY, false);
            boss(g, x + 6, y, w - 12, bar.getProgress(), fight.rounds());
        } else if (fight != null && fight.total() > 0) {
            g.drawString(font, Ui.fit(font, name, w - 12), x + 6, y + 4, Ui.IVORY, false);
            Component left = Fonts.small(Integer.toString(fight.left()));
            g.drawString(font, left, x + w - 5 - font.width(left), y + 3, Ui.CLAY_LIGHT, false);
            wave(g, x + 6, y + 14, w - 12, fight);
        } else {
            g.drawString(font, Ui.fit(font, name, w - 12), x + 6, y + 4, Ui.IVORY, false);
            Component percent = Fonts.small(share);
            g.drawString(font, percent, x + w - 6 - font.width(percent), y + 3, Ui.CLAY_LIGHT, false);
            Ui.line(g, x + 6, y + 14, w - 12, 2, bar.getProgress(), Ui.CLAY, Ui.SLATE_3);
        }
        event.setCanceled(true);
        event.setIncrement(HEIGHT + 3);
    }

    /** {@link com.killclaude.run.LoadingBar} */
    private static boolean isLoading(LerpingBossEvent bar) {
        return bar.getName().getContents() instanceof TranslatableContents text && text.getKey().equals("killclaude.loading");
    }

    private static void boss(GuiGraphics g, int x, int y, int w, float left, int rounds) {
        // Shares of the whole fight, counted from the end: round 1 is the last third of the bar's life.
        float done = (1 - left) * rounds;
        int seg = (w - 2 * (rounds - 1)) / rounds;
        for (int i = 0; i < rounds; i++) {
            float off = Mth.clamp(done - i, 0, 1);
            int sx = x + i * (seg + 2), plate = Math.round(seg * (1 - off));
            g.fill(sx, y + 13, sx + seg, y + 16, Ui.HEALTH);
            g.fill(sx, y + 13, sx + plate, y + 16, Ui.PLATE);
            for (int rivet = 2; rivet < plate - 1; rivet += 8) g.fill(sx + rivet, y + 14, sx + rivet + 1, y + 15, Ui.SLATE_2);
            if (off > 0 && off < 1) g.fill(sx + plate, y + 12, sx + plate + 1, y + 17, Ui.IVORY);
            boolean won = off >= 1;
            // The one being fought for twinkles.
            boolean next = !won && done >= i;
            int step = !next || Util.getMillis() / 400 % 4 != 0 ? 3 : 2;
            Ui.star(g, x + w - 9 * (rounds - i) + 2, y + 4, step, won ? Ui.CLAY : next ? 0xFF7A776F : Ui.SLATE_3);
        }
    }

    private static void wave(GuiGraphics g, int x, int y, int w, HudPayload.Fight fight) {
        int total = Math.max(fight.total(), fight.left());
        if (total > MAX_LAMPS) {
            Ui.line(g, x, y, w, 2, fight.left() / (float) total, Ui.CLAY, Ui.SLATE_3);
            return;
        }
        for (int i = 0; i < total; i++) {
            int from = i * (w + 1) / total, to = (i + 1) * (w + 1) / total - 1;
            g.fill(x + from, y, x + to, y + 2, i < fight.left() ? Ui.CLAY : Ui.SLATE_3);
        }
    }
}
