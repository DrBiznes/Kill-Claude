package com.killclaude.client.hud;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * A branch or a layer was passed (HUD_AND_UI §2x): one slim line at the top of the screen that is stamped on, underlined and gone again.
 * Not a title ({@link Titles}): the middle of the screen belongs to the wool flying home and to the Keeper climbing out, and both happen
 * while this shows. The layer's is a notch grander: gold, bold, a star and a rule on each side, and a second line. Client thread only.
 */
public final class Passed {
    private Passed() {}

    /** As wide as it gets, and how far from the top it stands: under one boss bar. */
    static final int WIDTH = 190, TOP = 30, HEIGHT = 15;
    private static final int PAD = 6, STAR = 7, GAP = 4, UNDER = 11, RULE = 30;
    private static final long BRANCH_MS = 2_000, LAYER_MS = 2_800, IN_MS = 140, OUT_MS = 300, DRAWN_MS = 380;
    private static final int GOLD = 0xFFFFC83D;

    private static @Nullable Component words, under;
    private static int colour;
    private static boolean grand;
    private static long since, lasts, heldAt;

    /** @param name the branch's, @param edge its wool's colour */
    public static void branch(Component name, int edge) {
        show(Component.translatable("killclaude.run.passed.branch", name), null, 0xFF000000 | edge, false, BRANCH_MS);
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_CHIME.value(), 1.25f, 0.6f));
    }

    /** The server plays the layer's own fanfare. */
    public static void layer(Component heading, @Nullable Component second) {
        show(heading.copy().withStyle(ChatFormatting.BOLD), second, GOLD, true, LAYER_MS);
    }

    private static void show(Component heading, @Nullable Component second, int edge, boolean big, long ms) {
        words = heading;
        under = second;
        colour = edge;
        grand = big;
        since = Util.getMillis();
        lasts = ms;
    }

    static void reset() {
        words = null;
    }

    /** Under the titles, over the rest of the HUD. An open screen is drawn over it: it is nothing one has to read. */
    static void layer(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (words == null || mc.options.hideGui) return;
        long now = Util.getMillis();
        // Like a title, it waits while something covers the whole screen.
        if (Titles.hold.getAsBoolean()) {
            since += now - (heldAt == 0 ? now : heldAt);
            heldAt = now;
            return;
        }
        heldAt = 0;
        long age = now - since;
        if (age >= lasts) {
            words = null;
            return;
        }
        HudLayout.Part.PASSED.begin(g);
        draw(g, mc.font, age);
        HudLayout.Part.PASSED.end(g);
    }

    private static void draw(GuiGraphics g, Font font, long age) {
        float in = Mth.clamp(age / (float) IN_MS, 0, 1), out = Mth.clamp((lasts - age) / (float) OUT_MS, 0, 1);
        float drawn = Mth.clamp(age / (float) DRAWN_MS, 0, 1), eased = 1 - (1 - drawn) * (1 - drawn);
        if (out <= 0.05f) return;
        int stars = grand ? 2 : 1, inside = Ui.room(g, WIDTH, 8) - 2 * PAD - stars * (STAR + GAP);
        int text = Math.min(inside, font.width(words)), w = text + 2 * PAD + stars * (STAR + GAP);
        int mid = g.guiWidth() / 2, x = mid - w / 2, y = TOP;
        g.pose().pushPose();
        // Stamped on: it comes down a little too big. It leaves upwards.
        float size = 1 + (1 - in) * 0.3f;
        g.pose().translate(mid, y + HEIGHT / 2f - (1 - out) * 5, 300);
        g.pose().scale(size, size, 1);
        g.pose().translate(-mid, -(y + HEIGHT / 2f), 0);
        g.fill(x, y, x + w, y + HEIGHT, faded(0xD81F1E1D, out));
        // The rule under it runs out from the middle.
        int half = Math.round(w / 2f * eased);
        g.fill(mid - half, y + HEIGHT - 1, mid + half, y + HEIGHT, faded(colour, out));
        int step = (int) Math.min(3, age / 90), ink = age < IN_MS + 90 ? Ui.IVORY : grand ? colour : Ui.IVORY;
        Ui.star(g, x + PAD, y + 4, step, faded(colour, out));
        if (grand) Ui.star(g, x + w - PAD - STAR, y + 4, step, faded(colour, out));
        Ui.fitted(g, font, words, x + PAD + STAR + GAP + (grand ? text / 2 : 0), y + 4, text, 1, faded(ink, out), grand);
        if (grand) {
            // A rule to each side, and the second line hanging under it.
            int reach = Math.round(Math.min(RULE, Math.max(0, x - 8)) * eased);
            g.fill(x - 3 - reach, y + HEIGHT / 2, x - 3, y + HEIGHT / 2 + 1, faded(colour, out));
            g.fill(x + w + 3, y + HEIGHT / 2, x + w + 3 + reach, y + HEIGHT / 2 + 1, faded(colour, out));
            if (under != null && age > IN_MS) {
                float shown = Mth.clamp((age - IN_MS) / 200f, 0, 1) * out;
                int room = Ui.room(g, WIDTH, 8) - 2 * PAD, uw = Math.min(room, font.width(under)) + 2 * PAD;
                g.fill(mid - uw / 2, y + HEIGHT, mid + uw / 2, y + HEIGHT + UNDER, faded(0xA01F1E1D, shown));
                Ui.fitted(g, font, under, mid, y + HEIGHT + 2, uw - 2 * PAD, 1, faded(Ui.OAT, shown), true);
            }
        }
        g.pose().popPose();
    }

    /** The colour, as much there as {@code share}. The font takes next to nothing for everything. */
    private static int faded(int argb, float share) {
        return Math.max(4, Math.round((argb >>> 24) * share)) << 24 | argb & 0xFFFFFF;
    }
}
