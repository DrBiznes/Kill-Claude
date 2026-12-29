package com.killclaude.items.client;

import com.killclaude.client.hud.HudLayout;
import com.killclaude.client.hud.Ui;
import com.killclaude.combat.CombatZones;
import com.killclaude.items.ItemModule;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

/** Token count left of the hotbar (HUD_AND_UI §2). */
public final class ItemHud {
    private ItemHud() {}

    /** Width of the vanilla offhand slot, which sits left of the hotbar for a right-handed player. */
    private static final int OFFHAND_WIDTH = 29;
    private static final int HEIGHT = 22;
    private static final long HOP_MS = 220;
    private static int tokens;
    private static long changed;
    private static ItemStack icon = ItemStack.EMPTY;

    static void set(int amount) {
        if (amount > tokens) changed = Util.getMillis();
        tokens = amount;
    }

    /** What we last heard we have. */
    public static int tokens() {
        return tokens;
    }

    static boolean hidden(Minecraft mc) {
        return mc.player == null || mc.options.hideGui || mc.player.isSpectator() || !CombatZones.isCombatZone(mc.player);
    }

    static void renderTokens(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (hidden(mc)) return;
        if (icon.isEmpty()) icon = new ItemStack(ItemModule.TOKEN_COIN.get());
        LocalPlayer player = mc.player;
        String text = Integer.toString(tokens);
        int right = g.guiWidth() / 2 - 91 - 4;
        if (player.getMainArm() == HumanoidArm.RIGHT && (!player.getOffhandItem().isEmpty() || mc.screen instanceof InventoryScreen)) right -= OFFHAND_WIDTH;
        int y = g.guiHeight() - HEIGHT;
        int width = 27 + Math.max(12, mc.font.width(text));
        HudLayout.Part.TOKENS.begin(g);
        Ui.panel(g, right - width, y, width, HEIGHT, Ui.EDGE);
        g.drawString(mc.font, text, right - 5 - mc.font.width(text), y + 7, Ui.IVORY, false);
        float hop = (Util.getMillis() - changed) / (float) HOP_MS;
        g.renderItem(icon, right - width + 3, y + 3 - (hop < 1 ? Math.round(Mth.sin(hop * Mth.PI) * 4) : 0));
        HudLayout.Part.TOKENS.end(g);
    }
}
