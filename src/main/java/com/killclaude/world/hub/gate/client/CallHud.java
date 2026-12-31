package com.killclaude.world.hub.gate.client;

import com.killclaude.client.hud.KeyCaps;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.net.GatePayload;
import com.killclaude.net.GatePayload.Member;
import com.killclaude.net.GatePayload.Phase;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** At the top while a run is called: how much of it stands, who is ready, and what is still wanted of you. */
final class CallHud {
    private CallHud() {}

    private static final int TOP = 6, FACE = 12, SEAT = 24;
    private static float shown;

    static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        GatePayload now = GateClient.now();
        if (now.phase() == Phase.QUIET || mc.player == null || mc.options.hideGui || mc.screen instanceof GateScreen) {
            shown = 0;
            return;
        }
        Font font = mc.font;
        List<Member> members = now.members();
        Member me = GateClient.me();
        boolean stands = now.built() >= 100, together = members.size() > 1;
        long waiting = members.stream().filter(member -> !member.ready()).count();
        Component title = Component.translatable("killclaude.gate.top." + (now.phase() == Phase.LEAVING ? "leaving" : !stands ? now.goesOn() ? "building_again" : "building" : "stands"));
        // Smoothly, though it comes in steps.
        shown = Mth.lerp(0.08f, shown, now.built() / 100f);
        Component share = Fonts.small(stands ? "" : Math.round(shown * 100) + "%");
        int w = Math.max(150, Math.max(font.width(title) + font.width("100%") + 24, together ? members.size() * SEAT + 12 : 0)), h = together ? 38 : 20;
        int x = g.guiWidth() / 2 - w / 2, y = TOP;
        Ui.panel(g, x, y, w, h, Ui.EDGE);
        g.drawString(font, title, x + 6, y + 5, Ui.IVORY, false);
        if (stands) Ui.star(g, x + w - 13, y + 5, 3, Ui.CLAY_LIGHT);
        else g.drawString(font, share, x + w - 6 - font.width(share), y + 4, Ui.CLAY_LIGHT, false);
        Ui.line(g, x + 6, y + 15, w - 12, 2, stands ? 1 : shown, Ui.CLAY, Ui.SLATE_3);
        if (together) {
            int fx = x + w / 2 - members.size() * SEAT / 2;
            for (Member member : members) {
                g.setColor(member.ready() ? 1 : 0.45f, member.ready() ? 1 : 0.45f, member.ready() ? 1 : 0.45f, 1);
                Ui.face(g, member.id(), fx, y + 21, FACE);
                g.setColor(1, 1, 1, 1);
                if (member.ready()) Ui.star(g, fx + FACE + 2, y + 24, 3, Ui.CLAY_LIGHT);
                else Ui.thinking(g, fx + FACE + 2, y + 24, Ui.OAT_DARK);
                fx += SEAT;
            }
        }
        if (me == null || now.phase() != Phase.CALLED || !together) return;
        Component key = KeyCaps.of(GateClient.READY);
        if (!me.ready()) chip(g, font, Component.translatable("killclaude.gate.top.press", key), y + h + 3, true);
        else if (waiting > 0 && stands) chip(g, font, Component.translatable("killclaude.gate.top.waiting", waiting), y + h + 3, false);
    }

    private static void chip(GuiGraphics g, Font font, Component text, int y, boolean calls) {
        int w = font.width(text) + 14, x = g.guiWidth() / 2 - w / 2;
        boolean bright = calls && Util.getMillis() / 500 % 2 == 0;
        Ui.panel(g, x, y, w, 15, bright ? Ui.IVORY : calls ? Ui.CLAY_LIGHT : Ui.SLATE_3);
        g.drawCenteredString(font, text, x + w / 2, y + 4, calls ? Ui.IVORY : Ui.OAT_DARK);
    }
}
