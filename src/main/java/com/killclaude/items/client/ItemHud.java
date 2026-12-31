package com.killclaude.items.client;

import com.killclaude.client.hud.HudLayout;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.KcInventoryScreen;
import com.killclaude.client.hud.Ui;
import com.killclaude.combat.CombatZones;
import com.killclaude.items.ItemModule;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

/** Token count left of the hotbar (HUD_AND_UI §2). */
public final class ItemHud {
    private ItemHud() {}

    /** Width of the vanilla offhand slot, which sits left of the hotbar for a right-handed player. The inventory hides it. */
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
        Component text = Fonts.small(Integer.toString(tokens));
        int right = g.guiWidth() / 2 - 91 - 4;
        if (player.getMainArm() == HumanoidArm.RIGHT && !player.getOffhandItem().isEmpty() && !(mc.screen instanceof KcInventoryScreen)) right -= OFFHAND_WIDTH;
        // Only the Token and how many: no box (james, b6). An outline keeps the number readable on any ground.
        // A left-handed player's Subagent stands on this side.
        if (player.getMainArm() == HumanoidArm.LEFT) right -= HudLayout.abilityRoom();
        int y = g.guiHeight() - 14, x = right - mc.font.width(text);
        HudLayout.Part.TOKENS.begin(g);
        for (int[] off : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) g.drawString(mc.font, text, x + off[0], y + 2 + off[1], 0xFF000000, false);
        g.drawString(mc.font, text, x, y + 2, Ui.IVORY, false);
        float hop = (Util.getMillis() - changed) / (float) HOP_MS;
        g.pose().pushPose();
        g.pose().translate(x - 14, y - (hop < 1 ? Math.round(Mth.sin(hop * Mth.PI) * 3) : 0), 0);
        g.pose().scale(0.75f, 0.75f, 1);
        g.renderItem(icon, 0, 0);
        g.pose().popPose();
        HudLayout.Part.TOKENS.end(g);
    }
}
