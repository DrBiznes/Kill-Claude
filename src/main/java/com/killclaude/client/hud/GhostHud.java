package com.killclaude.client.hud;

import com.killclaude.net.HudPayload;
import com.killclaude.net.RunScreenPayload;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * For whoever is in a run without a body (HUD_AND_UI §2p): a ghost who went down and waits to come back, or somebody who only
 * watches. A box where the hotbar would be says which, what ends it and how the others are doing; the edges of the screen go grey for a ghost.
 */
final class GhostHud {
    private GhostHud() {}

    private static @Nullable Component why;
    private static long since;

    static void down(RunScreenPayload payload) {
        why = payload.lines().isEmpty() ? null : payload.lines().getFirst();
        since = Util.getMillis();
    }

    static void reset() {
        why = null;
    }

    static void render(GuiGraphics g, Minecraft mc) {
        if (mc.player == null || !mc.player.isSpectator() || RunOver.shown()) return;
        boolean watching = HudClient.watching();
        HudPayload.Member me = null;
        int up = 0, others = 0;
        for (HudPayload.Member member : HudState.hud().party()) {
            if (member.id().equals(mc.player.getUUID())) me = member;
            else {
                others++;
                if (!member.downed()) up++;
            }
        }
        // Somebody testing in spectator mode is neither.
        if (!watching && (me == null || !me.downed())) return;
        Font font = mc.font;
        long now = Util.getMillis();
        Component head = Component.translatable(watching ? "killclaude.ghost.watching" : "killclaude.run.ghost");
        Component line = watching ? Component.translatable("killclaude.ghost.watching.sub") : why != null ? why : Component.translatable("killclaude.run.ghost.sub");
        Component team = others == 0 ? Component.empty() : Component.translatable(up == 1 ? "killclaude.ghost.up.one" : "killclaude.ghost.up", up, others);
        Component hint = Component.translatable("killclaude.ghost.fly");
        int w = Math.max(Math.max(font.width(head) * 2, font.width(line)), Math.max(font.width(team), font.width(hint))) + 20, h = others == 0 ? 49 : 59;
        int x = (g.guiWidth() - w) / 2, y = g.guiHeight() - h - 8;
        if (!watching) {
            // Grey at the edges: this is not your body any more. It comes in with the fall.
            int shade = Math.round(Mth.clamp((now - since) / 600f, 0, 1) * 0x70) << 24, t = g.guiHeight() / 5;
            g.fillGradient(0, 0, g.guiWidth(), t, shade | 0x101014, 0x101014);
            g.fillGradient(0, g.guiHeight() - t, g.guiWidth(), g.guiHeight(), 0x101014, shade | 0x101014);
        }
        int colour = watching ? Ui.OAT : Ui.RED;
        Ui.panel(g, x, y, w, h, !watching && now - since < 1200 && now / 150 % 2 == 0 ? Ui.IVORY : colour);
        g.pose().pushPose();
        g.pose().translate(g.guiWidth() / 2f, y + 6, 0);
        g.pose().scale(2, 2, 1);
        g.drawString(font, head, -font.width(head) / 2, 0, colour, false);
        g.pose().popPose();
        int at = y + 26;
        g.drawCenteredString(font, line, g.guiWidth() / 2, at, Ui.IVORY);
        at += 10;
        if (others > 0) {
            g.drawCenteredString(font, team, g.guiWidth() / 2, at, up == 0 ? Ui.RED : Ui.HEALTH);
            at += 10;
        }
        g.drawCenteredString(font, hint, g.guiWidth() / 2, at, 0xFF8A877E);
    }
}
