package com.killclaude.client.hud;

import com.killclaude.net.RunScreenPayload;
import com.killclaude.run.Run;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * The moment a run is decided (HUD_AND_UI §2p): two dark bands close on the picture like a film ending, with the verdict between them, and
 * stay until the way out. Back in the hub the run's numbers open as a page ({@code client/menu/ResultsScreen}); that is handed over through
 * {@link #results}. Client thread only.
 */
public final class RunOver {
    private RunOver() {}

    /** A banner the server never took back is not left on the screen for good. */
    private static final long LONGEST_MS = 8_000;

    private static @Nullable RunScreenPayload over;
    private static long since;
    private static @Nullable RunScreenPayload results;

    static void accept(RunScreenPayload payload) {
        switch (payload.kind()) {
            case DOWN -> GhostHud.down(payload);
            case PASSED -> Passed.branch(payload.title(), payload.outcome());
            case OVER -> {
                // A layer passed is good news and no ending: a line at the top, and the game and the Keeper go on under it.
                if (payload.outcome() == Run.Outcome.NEXT.ordinal()) {
                    Passed.layer(payload.title(), payload.lines().isEmpty() ? null : payload.lines().getFirst());
                    return;
                }
                over = payload;
                since = Util.getMillis();
            }
            case RESULTS -> {
                over = null;
                // Any other outcome only takes the banner away.
                results = payload.outcome() == Run.Outcome.WON.ordinal() || payload.outcome() == Run.Outcome.WIPED.ordinal() ? payload : null;
            }
        }
    }

    /** Another world: the banner belongs to the one that was left. The results are for the next one. */
    static void left() {
        over = null;
    }

    static void forget() {
        over = null;
        results = null;
    }

    /** A win's bands must give way when Claude and the Keeper come into view. */
    public static void keeperSpeaking() {
        if (over != null && over.outcome() == Run.Outcome.WON.ordinal()) over = null;
    }

    static boolean shown() {
        return over != null && Util.getMillis() - since < LONGEST_MS;
    }

    /** What waits to be shown as a page, once. */
    public static @Nullable RunScreenPayload results() {
        RunScreenPayload out = results;
        results = null;
        return out;
    }

    public static boolean hasResults() {
        return results != null;
    }

    /** For pictures and the playground. */
    public static void pretend(RunScreenPayload payload) {
        accept(payload);
    }

    public static boolean won(RunScreenPayload payload) {
        return payload.outcome() == Run.Outcome.WON.ordinal() || payload.outcome() == Run.Outcome.NEXT.ordinal();
    }

    public static int colour(RunScreenPayload payload) {
        return won(payload) ? 0xFFFFC83D : Ui.RED;
    }

    /** Over everything else of the HUD, and with any screen but the pause menu closed. */
    static void render(GuiGraphics g) {
        if (!shown()) return;
        Minecraft mc = Minecraft.getInstance();
        Screen screen = mc.screen;
        if (screen != null && !screen.isPauseScreen()) return;
        Font font = mc.font;
        long age = Util.getMillis() - since;
        float in = Mth.clamp(age / 500f, 0, 1), eased = 1 - (1 - in) * (1 - in);
        int w = g.guiWidth(), h = g.guiHeight(), band = Math.round(h * 0.22f * eased), colour = colour(over);
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        g.fill(0, 0, w, h, Math.round(eased * 0x66) << 24 | (won(over) ? 0x1F1E1D : 0x200808));
        g.fill(0, 0, w, band, 0xFF000000 | Ui.SLATE & 0xFFFFFF);
        g.fill(0, h - band, w, h, 0xFF000000 | Ui.SLATE & 0xFFFFFF);
        g.fill(0, band, w, band + 1, colour);
        g.fill(0, h - band - 1, w, h - band, colour);
        if (age > 350) {
            float pop = Mth.clamp((age - 350) / 200f, 0, 1), size = 4 + (1 - pop) * 1.5f;
            g.pose().pushPose();
            g.pose().translate(w / 2f, h / 2f - 22, 0);
            Ui.fitted(g, font, Fonts.display(over.title().copy().withStyle(style -> style.withBold(false))), 0, 0, w - 16, size, colour, true);
            g.pose().popPose();
            List<Component> lines = over.lines();
            for (int i = 0; i < lines.size(); i++) Ui.fitted(g, font, lines.get(i), w / 2, h / 2 + 18 + i * 11, w - 16, 1, Ui.IVORY, true);
            Ui.thinking(g, w / 2 - 3, h - band + 8, colour);
        }
        g.pose().popPose();
    }
}
