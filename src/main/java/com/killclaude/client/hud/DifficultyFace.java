package com.killclaude.client.hud;

import com.killclaude.KcIds;
import com.killclaude.client.map.Minimap;
import com.killclaude.net.HudPayload;
import com.killclaude.net.RunStatusPayload;
import com.killclaude.run.RunModifier;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * How hard the run has become, as Claude's face (HUD_AND_UI §2e). Six moods; the segment that is filling is the
 * time to the next. He blinks and looks about, jumps when his mood changes, and naps while the clock stands still.
 */
final class DifficultyFace {
    private DifficultyFace() {}

    static final int MOODS = 6;
    /** How much difficulty one mood covers: 1 to 2.5 over the six. */
    private static final float SPAN = 0.25f;
    static final int WIDTH = 76, HEIGHT = 31, MARGIN = 6;
    private static final int[] COLOURS = {0xFFFAF9F5, 0xFFFAF9F5, 0xFFFFD0A8, 0xFFFFC83D, 0xFFF0835E, 0xFFE5484D};
    private static final long HOP_MS = 900;
    /** The first free row under the map where it stands by itself. */
    private static final int UNDER_MAP = 84;

    /** The last seconds before he gets worse are counted out loud. */
    private static final int HURRY_S = 10;
    private static final long BANNER_MS = 3200;

    private static int mood = -1;
    private static long since;
    /** What the difficulty was a moment ago and when, to see how fast the clock runs: the server only says where it stands. */
    private static float seenAt = -1, perSecond;
    private static long seenWhen;
    private static int ticked = -1;

    static void reset() {
        mood = -1;
        seenAt = -1;
        perSecond = 0;
        ticked = -1;
    }

    private static void pace(float difficulty, boolean clock, long now) {
        if (!clock || seenAt < 0 || difficulty < seenAt) {
            seenAt = clock ? difficulty : -1;
            seenWhen = now;
            return;
        }
        long passed = now - seenWhen;
        if (passed < 2000) return;
        float rate = (difficulty - seenAt) * 1000 / passed;
        // A step all at once, a finished branch or a new layer, is not the clock.
        if (rate > 0 && rate < 0.02f) perSecond = perSecond == 0 ? rate : Mth.lerp(0.5f, perSecond, rate);
        seenAt = difficulty;
        seenWhen = now;
    }

    /** Seconds until his next mood, or -1 when nobody can say: the clock stands, or he can't get worse. */
    private static int secondsLeft(float along, boolean clock) {
        if (!clock || perSecond <= 0 || along >= MOODS - 1) return -1;
        return (int) Math.ceil((1 - (along - (float) Math.floor(along))) * SPAN / perSecond);
    }

    /** Whether it takes the top right corner now. */
    static boolean shown() {
        return HudState.hud().difficulty() > 0;
    }

    /** Under the minimap, or in the corner without one. */
    static int top() {
        // A map the player has moved no longer says where this goes, and the layout screen hides the map while it is open.
        if (HudLayout.Part.MAP.changed() || Minecraft.getInstance().screen instanceof HudLayoutScreen) return UNDER_MAP;
        return Minimap.bottom(MARGIN);
    }

    /** The mood without moving, for a screen. @return where it ends */
    static int still(GuiGraphics g, Font font, float difficulty, int x, int y) {
        int now = Mth.clamp((int) (Math.max(0, (difficulty - 1) / SPAN) + 1e-3f), 0, MOODS - 1);
        RenderSystem.enableBlend();
        g.blitSprite(KcIds.id("hud/ui/face_" + now), x, y, 14, 9);
        RenderSystem.disableBlend();
        return g.drawString(font, Component.translatable("killclaude.hud.mood." + now), x + 19, y + 1, COLOURS[now], false);
    }

    static void render(GuiGraphics g) {
        HudPayload hud = HudState.hud();
        if (hud.difficulty() <= 0) {
            reset();
            return;
        }
        long now = Util.getMillis();
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        pace(hud.difficulty(), hud.clock(), now);
        float along = Math.max(0, (hud.difficulty() - 1) / SPAN);
        int current = Mth.clamp((int) (along + 1e-3f), 0, MOODS - 1);
        if (current != mood) {
            since = mood < 0 ? 0 : now;
            // Nobody should miss that it just got harder.
            if (mood >= 0 && current > mood) mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BELL_BLOCK, 0.6f, 0.9f));
            mood = current;
            ticked = -1;
        }
        int left = secondsLeft(along, hud.clock());
        boolean hurry = left >= 0 && left <= HURRY_S, last = mood == MOODS - 1;
        if (hurry && left != ticked && !mc.isPaused()) {
            ticked = left;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT.value(), left <= 3 ? 1.5f : 1.1f, 0.35f));
        }
        float jump = Math.min(1, (now - since) / (float) HOP_MS);
        boolean blink = now / (hurry ? 250 : 90) % 2 == 0;
        int x = g.guiWidth() - MARGIN - WIDTH, y = top();
        Ui.panel(g, x, y, WIDTH, HEIGHT, jump < 1 && blink ? Ui.IVORY : hurry && blink || last && now / 500 % 2 == 0 ? Ui.RED : Ui.EDGE);

        int dx = 0, dy = 0;
        String sprite = "hud/ui/face_" + mood;
        if (jump < 1) {
            dy = -Math.round(Mth.abs(Mth.sin(jump * Mth.PI * 2)) * 5);
        } else if (!hud.clock()) {
            sprite = "hud/ui/face_nap";
            dy = now / 1200 % 2 == 0 ? 0 : 1;
        } else {
            long beat = now % 5200;
            if (beat < 130 || beat > 2600 && beat < 2730) sprite += "_blink";
            // A look to one side and then the other.
            if (beat > 3200 && beat < 3900) dx = -1;
            else if (beat > 3900 && beat < 4600) dx = 1;
            // He can't sit still any more.
            if (mood >= 4 || hurry) {
                long shake = now / (mood == 5 ? 50 : 110);
                dx += (int) (shake % 3) - 1;
                dy += (int) (shake / 3 % 2);
            }
        }
        ResourceLocation says = ClaudeBox.face(), face = says != null ? says : KcIds.id(sprite);
        RenderSystem.enableBlend();
        g.blitSprite(face, x + 5 + dx, y + 4 + dy, 14, 9);
        RenderSystem.disableBlend();

        g.drawString(font, Component.translatable("killclaude.hud.mood." + mood), x + 25, y + 4, COLOURS[mood], false);
        // One bar for the mood he is in: when it is full, he is worse. The six marks under it are how far the whole run has come.
        int bar = WIDTH - 10, colour = !hud.clock() ? 0xFF8A877E : hurry && blink || last ? Ui.RED : COLOURS[Math.min(MOODS - 1, mood + 1)];
        Ui.line(g, x + 5, y + 15, bar, 3, last ? 1 : along - mood, colour, Ui.SLATE_3);
        for (int i = 1; i < MOODS; i++) g.fill(x + 5 + bar * i / MOODS, y + 19, x + 5 + bar * i / MOODS + 1, y + 20, i <= mood ? Ui.CLAY : Ui.SLATE_3);
        if (!hud.clock()) {
            g.drawString(font, Component.translatable("killclaude.hud.clock.stands"), x + 5, y + 21, 0xFF8A877E, false);
        } else if (last) {
            g.drawString(font, Component.translatable("killclaude.hud.clock.worst"), x + 5, y + 21, now / 500 % 2 == 0 ? Ui.RED : Ui.IVORY, false);
        } else {
            int next = COLOURS[mood + 1];
            g.drawString(font, Component.translatable("killclaude.hud.mood." + (mood + 1)), x + 5, y + 21, hurry && blink ? Ui.RED : next, false);
            String time = left < 0 ? "" : left / 60 + ":" + (left % 60 < 10 ? "0" : "") + left % 60;
            g.drawString(font, time, x + WIDTH - 5 - font.width(time), y + 21, hurry ? blink ? Ui.RED : Ui.IVORY : Ui.OAT, false);
        }
        // The rules of this run beside it, so that nobody forgets them (docs/MODIFIERS.md §2).
        RunStatusPayload run = HudState.run();
        int at = x - 13;
        if (run != null) for (RunModifier modifier : RunModifier.byIds(run.modifiers())) {
            RunModifierIcon.draw(g, modifier, at, y + 3, 11, true);
            at -= 13;
        }
    }

    /** For a few seconds after he got worse, up where the boss bars are: his new mood, and that it is harder now. Not part of the box, so it stays put when that is moved. */
    static void banner(GuiGraphics g) {
        long age = Util.getMillis() - since;
        if (mood <= 0 || since == 0 || age > BANNER_MS) return;
        Font font = Minecraft.getInstance().font;
        Component head = Component.translatable("killclaude.hud.harder", Component.translatable("killclaude.hud.mood." + mood)), sub = Component.translatable("killclaude.hud.harder.sub");
        int w = Math.max(font.width(head) * 2, font.width(sub)) + 24, x = (g.guiWidth() - w) / 2, y = g.guiHeight() / 5;
        float in = Mth.clamp(age / 150f, 0, 1), out = Mth.clamp((BANNER_MS - age) / 300f, 0, 1);
        g.pose().pushPose();
        g.pose().translate(0, -Math.round((1 - Math.min(in, out)) * 12), 0);
        Ui.panel(g, x, y, w, 36, age / 120 % 2 == 0 && age < 900 ? Ui.IVORY : COLOURS[mood]);
        g.pose().pushPose();
        g.pose().translate(g.guiWidth() / 2f, y + 5, 0);
        g.pose().scale(2, 2, 1);
        g.drawString(font, head, -font.width(head) / 2, 0, COLOURS[mood], false);
        g.pose().popPose();
        g.drawString(font, sub, (g.guiWidth() - font.width(sub)) / 2, y + 24, Ui.IVORY, false);
        g.pose().popPose();
    }
}
