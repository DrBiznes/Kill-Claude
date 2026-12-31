package com.killclaude.client.hud;

import com.killclaude.KcIds;
import com.killclaude.net.SayPayload;
import com.killclaude.run.Says;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * What Claude says, under his face at the top right (HUD_AND_UI §2e). His face moves its mouth while the letters come, with a small
 * voice of beeps. The chat keeps the line for whoever missed it.
 */
final class ClaudeBox {
    private ClaudeBox() {}

    private static final int WIDTH = 150, GAP = 2, WAITING = 3;
    private static final long LETTER_MS = 28, STAY_MS = 3200, READ_MS = 45, LEAVE_MS = 180, THINK_MS = 9000;
    private static final int GRAY = 0xFF9A9A9A, TIP = 0xFFFFC83D;

    private static final Deque<SayPayload> NEXT = new ArrayDeque<>();
    private static @Nullable SayPayload now;
    private static String text = "";
    private static long since, thinking;
    private static boolean thinksCopy;
    private static int spoken;

    static void accept(SayPayload says) {
        if (says.text().getString().isEmpty()) {
            thinking = Util.getMillis();
            thinksCopy = says.copy();
            return;
        }
        thinking = 0;
        NEXT.add(says);
        // Nobody wants to hear old news.
        if (NEXT.size() > WAITING) NEXT.removeFirst();
    }

    static void reset() {
        NEXT.clear();
        now = null;
        thinking = 0;
    }

    private static long talks() {
        return text.length() * LETTER_MS;
    }

    private static long stays() {
        return talks() + STAY_MS + text.length() * READ_MS;
    }

    private static void turn(long time) {
        if (now != null) {
            long age = time - since;
            // With something else to say, he lets each line stand just long enough to be read.
            if (age < (NEXT.isEmpty() ? stays() + LEAVE_MS : talks() + 1000 + text.length() * READ_MS / 2)) return;
            now = null;
        }
        if (NEXT.isEmpty()) return;
        now = NEXT.removeFirst();
        text = KeyCaps.fill(now.text().getString());
        since = time;
        spoken = 0;
    }

    /** His face while he speaks, or null for the everyday one. */
    static @Nullable ResourceLocation face() {
        if (now == null) return null;
        long age = Util.getMillis() - since;
        if (age > stays()) return null;
        String sprite = "hud/ui/say_" + Mth.clamp(now.face(), 0, Says.Face.values().length - 1);
        return KcIds.id(age < talks() && age / 90 % 2 == 0 ? sprite + "_open" : sprite);
    }

    private static boolean thinks(long time) {
        return thinking > 0 && time - thinking < THINK_MS;
    }

    /** His own font for his own words. The voice that isn't his keeps Minecraft's. */
    private static Style style() {
        return now != null && now.copy() ? Style.EMPTY : Fonts.VOICE_STYLE;
    }

    private static List<String> rows(Minecraft mc) {
        return mc.font.getSplitter().splitLines(FormattedText.of(text), Math.min(WIDTH, mc.getWindow().getGuiScaledWidth() / 2 - 12) - 10, style()).stream().map(FormattedText::getString).toList();
    }

    /** How much room it takes under the face now. */
    static int height() {
        if (now == null) return thinks(Util.getMillis()) ? 13 + GAP : 0;
        return rows(Minecraft.getInstance()).size() * 10 + 7 + GAP;
    }

    static void render(GuiGraphics g, Minecraft mc, int top) {
        long time = Util.getMillis();
        turn(time);
        int right = g.guiWidth() - DifficultyFace.MARGIN, y = top + GAP;
        if (now == null) {
            if (!thinks(time)) return;
            Ui.panel(g, right - 17, y, 17, 13, thinksCopy ? GRAY : Ui.EDGE);
            Ui.thinking(g, right - 12, y + 3, thinksCopy ? GRAY : Ui.CLAY);
            return;
        }
        long age = time - since;
        List<String> rows = rows(mc);
        Style style = style();
        int w = rows.stream().mapToInt(row -> mc.font.width(FormattedText.of(row, style))).max().orElse(0) + 10, h = rows.size() * 10 + 7;
        float leave = Mth.clamp((age - stays()) / (float) LEAVE_MS, 0, 1), come = 1 - Mth.clamp(age / 120f, 0, 1);
        g.pose().pushPose();
        g.pose().translate(right - w + Math.round(Math.max(leave, come) * (w + DifficultyFace.MARGIN)), y, 0);
        Ui.panel(g, 0, 0, w, h, now.copy() ? GRAY : now.tip() ? TIP : Ui.EDGE);
        int shown = (int) (age / LETTER_MS), at = 4;
        for (String row : rows) {
            if (shown <= 0) break;
            g.drawString(mc.font, Component.literal(row.substring(0, Math.min(row.length(), shown))).withStyle(style), 5, at, now.copy() ? 0xFFD0D0D0 : Ui.IVORY, false);
            shown -= row.length();
            at += 10;
        }
        g.pose().popPose();
        voice(mc, Math.min(text.length(), (int) (age / LETTER_MS)));
    }

    /** Every third letter beeps, a little higher or lower with the letter. */
    private static void voice(Minecraft mc, int letters) {
        if (letters < spoken + 3 || now == null) return;
        spoken = letters;
        char c = text.charAt(letters - 1);
        if (!Character.isLetter(c)) return;
        float pitch = (now.copy() ? 0.62f : 1.35f) + (Character.toLowerCase(c) - 'a') % 7 * (now.copy() ? 0.02f : 0.05f);
        mc.getSoundManager().play(new SimpleSoundInstance(SoundEvents.NOTE_BLOCK_BIT.value().getLocation(), SoundSource.VOICE, 0.1f, pitch, SoundInstance.createUnseededRandom(), false, 0,
                SoundInstance.Attenuation.NONE, 0, 0, 0, true));
    }
}
