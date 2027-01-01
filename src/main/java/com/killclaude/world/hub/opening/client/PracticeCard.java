package com.killclaude.world.hub.opening.client;

import com.killclaude.client.hud.KeyCaps;
import com.killclaude.client.hud.KcInventoryScreen;
import com.killclaude.client.hud.Ui;
import com.killclaude.world.hub.opening.Practice;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;

public final class PracticeCard {
    private static final String KEY = "killclaude.practice.";
    private static int mask = -1;
    private static int sent;

    private PracticeCard() {}

    public static void init() {
        Practice.onState = state -> {
            mask = state.done();
            if (mask < 0 || mask == 0) sent = 0;
        };
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> {
            mask = -1;
            sent = 0;
        });
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post e) -> {
            if (Minecraft.getInstance().screen == null) render(e.getGuiGraphics());
        });
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Render.Post e) -> {
            if (!(e.getScreen() instanceof KcInventoryScreen) || mask < 0) return;
            var player = Minecraft.getInstance().player;
            if (player != null && player.getInventory().items.stream().anyMatch(s -> s.getCount() >= 2 && Practice.isPractice(s))) did(Practice.Step.STACK);
            render(e.getGuiGraphics());
        });
    }

    public static int done() {
        return mask;
    }

    public static void did(Practice.Step step) {
        if (mask < 0 || (sent & 1 << step.ordinal()) != 0) return;
        sent |= 1 << step.ordinal();
        PacketDistributor.sendToServer(new Practice.Did(step.ordinal()));
    }

    private static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mask < 0 || mc.options.hideGui) return;
        int width = Math.min(164, g.guiWidth() / 2 - 10);
        if (width < 80) return;
        KeyMapping[] keys = {mc.options.keyUse, mc.options.keyShift, mc.options.keyUse, mc.options.keyInventory};
        var steps = Practice.Step.values();
        var lines = new java.util.ArrayList<Component>();
        for (int i = 0; i < steps.length; i++) {
            Practice.Step step = steps[i];
            Component text = Component.translatable(KEY + step.name().toLowerCase(java.util.Locale.ROOT), KeyCaps.of(keys[i]));
            lines.add(Component.literal(Practice.has(mask, step) ? "✓ " : "□ ").append(text));
        }
        if (!Practice.has(mask, Practice.Step.OPEN)) lines.add(Component.translatable(KEY + "tokens", Practice.PRICE));
        if (mask == Practice.ALL) {
            lines.add(Component.translatable(KEY + "done"));
            lines.add(Component.translatable(KEY + "more"));
        }
        var rows = lines.stream().map(line -> mc.font.split(line, width - 16)).toList();
        int high = 24 + rows.stream().mapToInt(linesInStep -> linesInStep.size() * 10 + 2).sum();
        int x = g.guiWidth() - width - 6, y = (g.guiHeight() - high) / 2;
        Ui.panel(g, x, y, width, high, Ui.EDGE);
        g.drawString(mc.font, Component.translatable(KEY + "title"), x + 8, y + 7, Ui.CLAY, false);
        int row = y + 20;
        for (var item : rows) {
            for (var line : item) {
                g.drawString(mc.font, line, x + 8, row, Ui.IVORY, false);
                row += 10;
            }
            row += 2;
        }
    }
}
