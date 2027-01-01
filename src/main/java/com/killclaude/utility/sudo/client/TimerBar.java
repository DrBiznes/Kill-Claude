package com.killclaude.utility.sudo.client;

import com.killclaude.KcIds;
import com.killclaude.utility.sudo.TimerPayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.common.NeoForge;

/** A named bar that runs down, under the crosshair, for each of sudo and the Free Trial. Client thread only. */
final class TimerBar {
    private TimerBar() {}

    private static final int WIDE = 120, HIGH = 5, UNDER = 34, APART = 18;
    private static final int[] COLOURS = {0xFFECB848, 0xFF9C74CC};
    private static final String[] NAMES = {"killclaude.sudo.timer", "killclaude.free_trial.timer"};

    private static final long[] ENDS = new long[2];
    private static final int[] TOTAL = new int[2];

    static void init(IEventBus modBus) {
        TimerPayload.onReceive = payload -> Minecraft.getInstance().execute(() -> {
            var level = Minecraft.getInstance().level;
            if (level == null) return;
            ENDS[payload.which()] = payload.left() <= 0 ? 0 : level.getGameTime() + payload.left();
            TOTAL[payload.which()] = payload.total();
        });
        modBus.addListener((RegisterGuiLayersEvent event) -> event.registerAboveAll(KcIds.id("utility_timers"), TimerBar::render));
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> ENDS[0] = ENDS[1] = 0);
    }

    private static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.options.hideGui || mc.screen != null) return;
        float now = mc.level.getGameTime() + delta.getGameTimeDeltaPartialTick(false);
        int x = (g.guiWidth() - WIDE) / 2, y = g.guiHeight() / 2 + UNDER;
        for (int which = 0; which < ENDS.length; which++) {
            float left = ENDS[which] - now;
            if (left <= 0) continue;
            Component label = Component.translatable(NAMES[which], String.format(java.util.Locale.ROOT, "%.1f", left / 20f));
            g.drawCenteredString(mc.font, label, g.guiWidth() / 2, y, COLOURS[which]);
            g.fill(x - 1, y + 9, x + WIDE + 1, y + 11 + HIGH, 0xC01F1E1D);
            // The last two seconds blink.
            int colour = left < 40 && (int) left / 4 % 2 == 0 ? 0xFFFAF9F5 : COLOURS[which];
            g.fill(x, y + 10, x + Math.round(WIDE * Mth.clamp(left / TOTAL[which], 0, 1)), y + 10 + HIGH, colour);
            y += APART;
        }
    }
}
