package com.killclaude.items.client;

import com.killclaude.client.hud.Ui;
import com.killclaude.combat.gun.GunKit;
import com.killclaude.items.PackRules;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ContainerScreenEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Shows the pack's closed slots and those for ammo ({@link PackRules}, HUD_AND_UI §2g) in every screen with the player's inventory. */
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
            Inventory pack = pack(slot);
            if (pack == null) continue;
            int x = screen.getGuiLeft() + slot.x, y = screen.getGuiTop() + slot.y;
            if (PackRules.isClosed(pack, slot.getSlotIndex())) {
                // The paper shows where the slot isn't yet: four corners and a plus.
                g.fill(x - 1, y - 1, x + 17, y + 17, Ui.IVORY);
                for (int cx : new int[] {x, x + 13}) for (int cy : new int[] {y, y + 15}) g.fill(cx, cy, cx + 3, cy + 1, Ui.OAT_DARK);
                for (int cx : new int[] {x, x + 15}) for (int cy : new int[] {y, y + 13}) g.fill(cx, cy, cx + 1, cy + 3, Ui.OAT_DARK);
                if (!slot.hasItem()) {
                    g.fill(x + 6, y + 7, x + 10, y + 9, Ui.OAT_DARK);
                    g.fill(x + 7, y + 6, x + 9, y + 10, Ui.OAT_DARK);
                }
            } else if (PackRules.isForAmmo(slot.getSlotIndex()) && !slot.hasItem()) {
                if (bullet.isEmpty()) bullet = GunKit.bullets(1).stream().findFirst().orElse(ItemStack.EMPTY);
                g.renderFakeItem(bullet, x, y);
                g.pose().pushPose();
                g.pose().translate(0, 0, 200);
                g.fill(x, y, x + 16, y + 16, 0xB0000000 | Ui.OAT & 0xFFFFFF);
                g.pose().popPose();
            }
        }
    }

    private static void explain(ScreenEvent.Render.Post event) {
        if (!(event.getScreen() instanceof AbstractContainerScreen<?> screen) || !screen.getMenu().getCarried().isEmpty()) return;
        Slot slot = screen.getSlotUnderMouse();
        Inventory pack = slot == null || slot.hasItem() ? null : pack(slot);
        if (pack == null) return;
        String key = PackRules.isClosed(pack, slot.getSlotIndex()) ? "closed" : PackRules.isForAmmo(slot.getSlotIndex()) ? "ammo" : null;
        if (key != null) event.getGuiGraphics().renderTooltip(Minecraft.getInstance().font, Component.translatable("killclaude.pack." + key), event.getMouseX(), event.getMouseY());
    }

    /** The inventory a slot belongs to, if it is the player's own and the rules hold. */
    private static Inventory pack(Slot slot) {
        return slot.container instanceof Inventory inventory && PackRules.apply(inventory.player) ? inventory : null;
    }
}
