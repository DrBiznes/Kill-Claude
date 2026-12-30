package com.killclaude.voice.client;

import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;

/** The two small marks of voice chat, 7 by 7 like the star: bars that move while somebody talks, and a struck-out microphone. */
public final class VoiceMark {
    private VoiceMark() {}

    /** Three bars that rise and fall, each in its own time. */
    public static void talking(GuiGraphics g, int x, int y, int colour) {
        long now = Util.getMillis();
        for (int i = 0; i < 3; i++) {
            int high = 2 + (int) Math.round(2.5 + 2.5 * Math.sin(now / (90.0 + 25 * i) + i * 2.1));
            g.fill(x + i * 2 + 1, y + 7 - Math.min(7, high), x + i * 2 + 2, y + 7, colour);
        }
    }

    /** The same bars, low and still, with a line through them: this voice goes nowhere. */
    public static void silent(GuiGraphics g, int x, int y, int colour) {
        for (int i = 0; i < 3; i++) g.fill(x + i * 2 + 1, y + 5, x + i * 2 + 2, y + 7, colour);
        for (int i = 0; i < 7; i++) g.fill(x + i, y + 6 - i, x + i + 1, y + 7 - i, colour);
    }
}
