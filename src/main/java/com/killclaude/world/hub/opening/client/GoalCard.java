package com.killclaude.world.hub.opening.client;

import com.killclaude.client.hud.Ui;
import com.killclaude.rooms.content.hub.HubLayout;
import com.killclaude.world.hub.opening.Stop;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class GoalCard {
    private static final String KEY = "killclaude.goal_card.";
    private static final List<ItemStack> PICTURES = List.of(new ItemStack(Items.OAK_DOOR), new ItemStack(Items.CUT_SANDSTONE), new ItemStack(Items.BELL));
    private static final ItemStack LEFT_WOOL = new ItemStack(Items.ORANGE_WOOL);
    private static final ItemStack RIGHT_WOOL = new ItemStack(Items.LIGHT_BLUE_WOOL);
    private static long expires;

    private GoalCard() {}

    static void init() {
        NeoForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered event) -> {
            if (event.isUseItem()) expires = 0;
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> expires = 0);
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post event) -> render(event.getGuiGraphics()));
    }

    static void show() {
        if (Minecraft.getInstance().screen == null) expires = Util.getMillis() + 20_000;
    }

    public static boolean showing() {
        Minecraft mc = Minecraft.getInstance();
        return Util.getMillis() < expires && mc.screen == null && mc.player != null
                && mc.player.level().dimension() == HubLayout.LAND.dimension(false)
                && mc.player.position().distanceToSqr(HubLayout.LAND.world(Stop.GATE.at())) < 14 * 14;
    }

    private static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (!showing()) {
            expires = 0;
            return;
        }
        if (mc.options.hideGui) return;
        var font = mc.font;
        int width = Math.min(280, Math.max(200, g.guiWidth() - 172)), cell = (width - 18) / 3;
        var captions = java.util.stream.IntStream.rangeClosed(1, 3)
                .mapToObj(n -> font.split(Component.translatable(KEY + n), cell - 12)).toList();
        int rows = captions.stream().mapToInt(List::size).max().orElse(1);
        var time = font.split(Component.translatable(KEY + "time"), width - 16);
        int high = 51 + (rows + time.size()) * 10, x = (g.guiWidth() - width) / 2;
        int y = g.guiWidth() < 372 ? 84 : Math.max(8, g.guiHeight() / 8);
        Ui.panel(g, x, y, width, high, Ui.EDGE);
        g.drawCenteredString(font, Component.translatable(KEY + "title"), x + width / 2, y + 6, Ui.CLAY);
        for (int i = 0; i < 3; i++) {
            int middle = x + 9 + cell * i + cell / 2;
            g.renderItem(PICTURES.get(i), middle - 8, y + 21);
            if (i == 0) {
                g.renderItem(LEFT_WOOL, middle - 22, y + 26);
                g.renderItem(RIGHT_WOOL, middle + 6, y + 26);
            }
            if (i == 1) {
                g.renderItem(LEFT_WOOL, middle - 15, y + 17);
                g.renderItem(RIGHT_WOOL, middle, y + 17);
            }
            if (i < 2) g.drawCenteredString(font, "→", middle + cell / 2, y + 27, Ui.OAT);
            int row = y + 43;
            for (var text : captions.get(i)) {
                g.drawString(font, text, middle - font.width(text) / 2, row, Ui.IVORY, false);
                row += 10;
            }
        }
        int last = y + 47 + rows * 10;
        for (var text : time) {
            g.drawString(font, text, x + (width - font.width(text)) / 2, last, Ui.CLAY, false);
            last += 10;
        }
    }
}
