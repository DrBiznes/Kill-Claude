package com.killclaude.world.hub.opening.client;

import com.killclaude.client.hud.KeyCaps;
import com.killclaude.client.hud.OfferHud;
import com.killclaude.client.hud.Ui;
import com.killclaude.world.hub.opening.FirstTimes;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;

final class FirstCard {
    private static FirstTimes.Card card;
    private static long until;

    private FirstCard() {}

    static void init() {
        FirstTimes.onHint = hint -> {
            int i = hint.card();
            card = i >= 0 && i < FirstTimes.Card.values().length ? FirstTimes.Card.values()[i] : null;
            until = Util.getMillis() + 10_000;
        };
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> card = null);
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post e) -> render(e.getGuiGraphics()));
    }

    private static void render(GuiGraphics g) {
        if (card == null || Util.getMillis() >= until) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mc.options.hideGui || PracticeCard.done() >= 0 || GoalCard.showing()) return;
        String key = "killclaude.first." + card.name().toLowerCase(Locale.ROOT);
        Component text = switch (card) {
            case SHOP -> Component.translatable(key, KeyCaps.of(mc.options.keyUse));
            case OFFER -> Component.translatable(key, KeyCaps.of(OfferHud.ACCEPT), KeyCaps.of(OfferHud.DECLINE));
            case WOOL -> Component.translatable(key);
        };
        // The offer and its keys stay at the left edge. Leave the center clear for aiming.
        int width = Math.min(156, g.guiWidth() / 2 - 14), x = g.guiWidth() - width - 6;
        var lines = mc.font.split(text, width - 16);
        int high = 24 + lines.size() * 10, y = (g.guiHeight() - high) / 2;
        Ui.panel(g, x, y, width, high, Ui.EDGE);
        g.drawString(mc.font, Component.translatable(key + ".title"), x + 8, y + 7, Ui.CLAY, false);
        for (int i = 0; i < lines.size(); i++) g.drawString(mc.font, lines.get(i), x + 8, y + 20 + i * 10, Ui.IVORY, false);
    }
}
