package com.killclaude.client.hud;

import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemTuning;
import com.killclaude.items.Passive;
import com.killclaude.items.PassiveItem;
import com.killclaude.items.RowSlot;
import com.killclaude.net.HudPayload;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * Minecraft's inventory with your stats where the crafting grid was, and no armour slots (HUD_AND_UI §2g). Every other
 * slot is where it always is. Point at an item to see which part of a stat it is responsible for.
 */
public final class KcInventoryScreen extends InventoryScreen {
    /** The crafting result, its four squares and the four for armour, which still exist but are never drawn or clicked. */
    private static final int GONE_SLOTS = 9;
    private static final int LEFT = 99, TOP = 9, WIDTH = 69, ROW = 12;

    public KcInventoryScreen(Player player) {
        super(player);
    }

    @Override
    protected void init() {
        super.init();
        // The recipe book remembers that it was open.
        if (getRecipeBookComponent().isVisible()) getRecipeBookComponent().toggleVisibility();
        leftPos = (width - imageWidth) / 2;
        for (GuiEventListener widget : List.copyOf(children())) {
            if (widget instanceof ImageButton || widget == getRecipeBookComponent()) removeWidget(widget);
        }
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.blit(INVENTORY_LOCATION, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (rowShown()) {
            // Cut from the same picture: the gap over the hotbar, a row of the pack, the lower edge.
            g.blit(INVENTORY_LOCATION, leftPos, topPos + RowSlot.TOP - 5, 0, 137, imageWidth, 4);
            g.blit(INVENTORY_LOCATION, leftPos, topPos + RowSlot.TOP - 1, 0, 83, imageWidth, 18);
            g.blit(INVENTORY_LOCATION, leftPos, topPos + RowSlot.TOP + 17, 0, 159, imageWidth, 7);
        }
        // In the middle of the room the armour slots left.
        renderEntityInInventoryFollowsMouse(g, leftPos + 7, topPos + 8, leftPos + 75, topPos + 78, 30, 0.0625f, mouseX, mouseY, minecraft.player);
    }

    /** The row Swap Space opens. */
    private boolean rowShown() {
        return menu.slots.stream().anyMatch(slot -> slot instanceof RowSlot && slot.isActive());
    }

    /** What is dropped on the row's edge isn't thrown away. */
    @Override
    protected boolean hasClickedOutside(double x, double y, int left, int top, int button) {
        return super.hasClickedOutside(x, y, left, top, button) && !(rowShown() && x >= left && x < left + imageWidth && y >= top && y < top + RowSlot.TOP + 24);
    }

    @Override
    protected void renderSlot(GuiGraphics g, Slot slot) {
        if (slot.index >= GONE_SLOTS) super.renderSlot(g, slot);
    }

    @Override
    protected boolean isHovering(int x, int y, int w, int h, double mouseX, double mouseY) {
        // The only slots up there: crafting on the right, armour on the left.
        if (w == 16 && h == 16 && (x >= 97 && y < 60 || x == 8 && y < 80)) return false;
        return super.isHovering(x, y, w, h, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        HudPayload.Stats s = HudState.stats();
        Slot over = getSlotUnderMouse();
        ItemStack stack = over == null ? ItemStack.EMPTY : over.getItem();
        Passive passive = stack.getItem() instanceof PassiveItem item ? item.passive() : null;
        int count = passive == null ? 0 : minecraft.player.getInventory().countItem(ItemModule.item(passive));
        double copies = passive == null ? 0 : passive.strength(count);
        boolean air = passive == Passive.AIR_GAP && !minecraft.player.onGround();
        double rate = passive == Passive.LOW_LATENCY ? copies * ItemTuning.LOW_LATENCY_SPEED : 0;
        double reload = passive == Passive.LAZY_LOADING ? copies * ItemTuning.LAZY_LOADING_SPEED : 0;
        double guard = passive == Passive.CHECKSUM_RING ? copies * ItemTuning.CHECKSUM_REDUCTION : air ? ItemTuning.AIR_GAP_REDUCTION_STACKING.of(count) * ItemTuning.AIR_GAP_REDUCTION : 0;
        row(g, 0, "damage", s.damage(), 3, air ? copies * ItemTuning.AIR_GAP_DAMAGE : 0);
        row(g, 1, "rate", s.rate(), 2.5, rate);
        row(g, 2, "crit", s.crit(), 1, 0);
        row(g, 3, "reload", s.reload(), 2.5, reload);
        row(g, 4, "guard", s.guard(), 0.9, guard);
        row(g, 5, "speed", s.speed(), 2, 0);
    }

    /** Under the stats, which it would otherwise hide just when they say something. */
    @Override
    protected void renderTooltip(GuiGraphics g, int x, int y) {
        super.renderTooltip(g, x, Math.max(y, topPos + 101));
    }

    /** @param from how much of the value the item under the mouse gives */
    private void row(GuiGraphics g, int index, String name, double value, double most, double from) {
        int y = TOP + index * ROW;
        boolean lit = from > 0;
        g.drawString(font, Component.translatable("killclaude.stat." + name), LEFT, y, lit ? 0xFFA64F36 : Ui.SLATE, false);
        String text = Math.round(value * 100) + "%";
        g.drawString(font, text, LEFT + WIDTH - font.width(text), y, lit ? 0xFFA64F36 : 0xFF6B6860, false);
        int all = (int) Math.round(WIDTH * Math.min(1, value / most)), without = (int) Math.round(WIDTH * Math.clamp((value - from) / most, 0, 1));
        g.fill(LEFT, y + 9, LEFT + WIDTH, y + 10, Ui.OAT);
        g.fill(LEFT, y + 9, LEFT + without, y + 10, Ui.SLATE);
        if (!lit) return;
        g.fill(LEFT + without, y + 9, LEFT + all, y + 10, Ui.CLAY);
        Ui.star(g, Math.min(LEFT + all, LEFT + WIDTH) - 4, y + 6, 3, Ui.CLAY);
    }
}
