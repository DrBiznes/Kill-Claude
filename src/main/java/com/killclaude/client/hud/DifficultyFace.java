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
    static final int WIDTH = 76, HEIGHT = 17, MARGIN = 6;
    private static final int[] COLOURS = {0xFFFAF9F5, 0xFFFAF9F5, 0xFFFFD0A8, 0xFFFFC83D, 0xFFF0835E, 0xFFE5484D};
    private static final long HOP_MS = 900;

    private static int mood = -1;
    private static long since;

    static void reset() {
        mood = -1;
    }

    /** Whether it takes the top right corner now. */
    static boolean shown() {
        return HudState.hud().difficulty() > 0;
    }

    /** Under the minimap, or in the corner without one. */
    static int top() {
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
        float along = Math.max(0, (hud.difficulty() - 1) / SPAN);
        int current = Mth.clamp((int) (along + 1e-3f), 0, MOODS - 1);
        if (current != mood) {
            since = mood < 0 ? 0 : now;
            mood = current;
        }
        float jump = Math.min(1, (now - since) / (float) HOP_MS);
        int x = g.guiWidth() - MARGIN - WIDTH, y = top();
        Ui.panel(g, x, y, WIDTH, HEIGHT, jump < 1 && now / 90 % 2 == 0 ? Ui.IVORY : Ui.EDGE);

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
            if (mood >= 4) {
                long shake = now / (mood == 5 ? 50 : 110);
                dx += (int) (shake % 3) - 1;
                dy += (int) (shake / 3 % 2);
            }
        }
        ResourceLocation says = ClaudeBox.face(), face = says != null ? says : KcIds.id(sprite);
        RenderSystem.enableBlend();
        g.blitSprite(face, x + 5 + dx, y + 4 + dy, 14, 9);
        RenderSystem.disableBlend();

        int left = x + 25;
        g.drawString(Minecraft.getInstance().font, Component.translatable("killclaude.hud.mood." + mood), left, y + 4, COLOURS[mood], false);
        for (int i = 0; i < MOODS; i++) {
            Ui.line(g, left + i * 8, y + 13, 7, 1, along - i, hud.clock() ? Ui.CLAY : 0xFF8A877E, Ui.SLATE_3);
        }
        // The rules of this run beside it, so that nobody forgets them (docs/MODIFIERS.md §2).
        RunStatusPayload run = HudState.run();
        int at = x - 13;
        if (run != null) for (RunModifier modifier : RunModifier.byIds(run.modifiers())) {
            RunModifierIcon.draw(g, modifier, at, y + 3, 11, true);
            at -= 13;
        }
    }
}
