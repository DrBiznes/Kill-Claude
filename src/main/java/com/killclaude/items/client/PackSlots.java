package com.killclaude.items.client;

import com.killclaude.client.hud.Ui;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.items.PackRules;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Shows the pack's slots for ammo ({@link PackRules}, HUD_AND_UI §2g) in every screen with the player's inventory. */
final class PackSlots {
    private PackSlots() {}

    private static ItemStack bullet = ItemStack.EMPTY;

    static void init() {
        NeoForge.EVENT_BUS.addListener(PackSlots::draw);
        NeoForge.EVENT_BUS.addListener(PackSlots::explain);
    }

    private static void draw(ContainerScreenEvent.Render.Background event) {
        AbstractContainerScreen<?> screen = event.getContainerScreen();
        GuiGraphics g = event.getGuiGraphics();
        for (Slot slot : screen.getMenu().slots) {
            if (!inPack(slot)) continue;
            int x = screen.getGuiLeft() + slot.x, y = screen.getGuiTop() + slot.y;
            if (PackRules.isForAmmo(slot.getSlotIndex()) && !slot.hasItem()) {
                if (bullet.isEmpty()) bullet = GunKit.bullets(1).stream().findFirst().orElse(ItemStack.EMPTY);
                g.renderFakeItem(bullet, x, y);
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.fill(x, y, x + 16, y + 16, 0xB0000000 | (screen instanceof InventoryScreen ? Ui.SLATE_2 : Ui.OAT) & 0xFFFFFF);
                g.pose().popPose();
            }
        }
    }

    private static void explain(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen) || !screen.getMenu().getCarried().isEmpty()) return;
        Slot slot = screen.getSlotUnderMouse();
        if (slot == null || slot.hasItem() || !inPack(slot) || !PackRules.isForAmmo(slot.getSlotIndex())) return;
        event.getGuiGraphics().renderTooltip(Minecraft.getInstance().font, Component.translatable("killclaude.pack.ammo"), event.getMouseX(), event.getMouseY());
    }

    /** Whether a slot belongs to the player's own inventory and the rules hold. */
    private static boolean inPack(Slot slot) {
        return slot.container instanceof Inventory inventory && PackRules.apply(inventory.player);
    }
}
