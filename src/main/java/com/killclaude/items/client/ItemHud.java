package com.killclaude.items.client;

import com.killclaude.KcIds;
import com.killclaude.combat.CombatZones;
import com.killclaude.items.ItemModule;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

/** Token count left of the hotbar (HUD_AND_UI §2), and brackets round the crosshair when a hook would hold. */
final class ItemHud {
    private ItemHud() {}

    private static final ResourceLocation AIM = KcIds.id("hud/hook_aim");
    private static final int AIM_SIZE = 15;
    /** Width of the vanilla offhand slot, which sits left of the hotbar for a right-handed player. */
    private static final int OFFHAND_WIDTH = 29;
    static int tokens;
    private static ItemStack icon = ItemStack.EMPTY;

    private static boolean hidden(Minecraft mc) {
        return mc.player == null || mc.options.hideGui || mc.player.isSpectator() || !CombatZones.isCombatZone(mc.player);
    }

    static void renderAim(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (hidden(mc) || !HookClient.aimed || !mc.options.getCameraType().isFirstPerson()) return;
        RenderSystem.enableBlend();
        g.blitSprite(AIM, (g.guiWidth() - AIM_SIZE) / 2, (g.guiHeight() - AIM_SIZE) / 2, AIM_SIZE, AIM_SIZE);
        RenderSystem.disableBlend();
    }

    static void renderTokens(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (hidden(mc)) return;
        if (icon.isEmpty()) icon = new ItemStack(ItemModule.TOKEN_COIN.get());
        LocalPlayer player = mc.player;
        String text = Integer.toString(tokens);
        int right = g.guiWidth() / 2 - 91 - 6;
        if (player.getMainArm() == HumanoidArm.RIGHT && !player.getOffhandItem().isEmpty()) right -= OFFHAND_WIDTH;
        int y = g.guiHeight() - 19;
        int textX = right - mc.font.width(text);
        g.drawString(mc.font, text, textX, y + 5, 0xFFFFFF, true);
        g.renderItem(icon, textX - 18, y);
    }
}
