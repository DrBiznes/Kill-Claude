package com.killclaude.client.pack;

import com.killclaude.client.hud.Ui;
import com.killclaude.items.ItemKind;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.PackRules;
import com.killclaude.items.Tier;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Items in rows, each group beginning a new one. Only where things are and how they look; what a click does is the screen's business. */
public final class PackGrid {
    /** From one item to the next. */
    public static final int CELL = 19;
    /** Between two groups. */
    private static final int GAP = 3;

    /**
     * @param slot as {@link Inventory} counts
     * @param x    of the item itself, without its plate
     */
    public record Cell(int slot, ItemStack stack, int x, int y) {
        public boolean has(double mouseX, double mouseY) {
            return mouseX >= x - 1 && mouseX < x + 17 && mouseY >= y - 1 && mouseY < y + 17;
        }
    }

    public final List<Cell> cells = new ArrayList<>();
    public final int height;

    /** @param groups inventory slots; empty groups take no room */
    public PackGrid(Inventory inventory, List<List<Integer>> groups, int x, int y, int columns) {
        int top = y;
        for (List<Integer> group : groups) {
            if (group.isEmpty()) continue;
            if (y > top) y += GAP;
            for (int i = 0; i < group.size(); i++) {
                int slot = group.get(i);
                cells.add(new Cell(slot, inventory.getItem(slot), x + 1 + i % columns * CELL, y + 1 + i / columns * CELL));
            }
            y += rows(group.size(), columns) * CELL;
        }
        height = Math.max(0, y - top - 1);
    }

    /** How high those groups become, to choose the number of columns by. */
    public static int height(List<List<Integer>> groups, int columns) {
        int rows = 0, shown = 0;
        for (List<Integer> group : groups) {
            if (group.isEmpty()) continue;
            rows += rows(group.size(), columns);
            shown++;
        }
        return shown == 0 ? 0 : rows * CELL + (shown - 1) * GAP - 1;
    }

    private static int rows(int size, int columns) {
        return (size + columns - 1) / columns;
    }

    public static int width(int columns) {
        return columns * CELL - 1;
    }

    /** Where the items that work by being carried lie, a group for each tier with the best first. */
    public static List<List<Integer>> byTier(Inventory inventory) {
        List<List<Integer>> groups = new ArrayList<>();
        for (Tier ignored : Tier.values()) groups.add(new ArrayList<>());
        for (int slot : packSlots()) {
            ItemStack stack = inventory.getItem(slot);
            if (ItemKind.of(stack) != ItemKind.PASSIVE) continue;
            Tier tier = ItemTiers.of(stack);
            groups.get(Tier.values().length - 1 - (tier == null ? 0 : tier.ordinal())).add(slot);
        }
        return groups;
    }

    /** Every slot of the pack, with the row Swap Space adds. */
    public static List<Integer> packSlots() {
        List<Integer> slots = new ArrayList<>();
        for (int i = Inventory.getSelectionSize(); i < Inventory.INVENTORY_SIZE; i++) slots.add(i);
        for (int i = PackRules.ROW_FROM; i < PackRules.ROW_FROM + PackRules.ROW; i++) slots.add(i);
        return slots;
    }

    public @Nullable Cell at(double mouseX, double mouseY) {
        for (Cell cell : cells) if (cell.has(mouseX, mouseY)) return cell;
        return null;
    }

    public @Nullable Cell of(int slot) {
        for (Cell cell : cells) if (cell.slot() == slot) return cell;
        return null;
    }

    public void plates(GuiGraphics g) {
        for (Cell cell : cells) plate(g, cell.x(), cell.y());
    }

    /** The darker square an item lies on. */
    public static void plate(GuiGraphics g, int x, int y) {
        g.fill(x - 1, y - 1, x + 17, y + 17, Ui.SLATE_2);
    }

    /** For a window that has no slots of Minecraft's own to draw them. */
    public void items(GuiGraphics g, Font font) {
        for (Cell cell : cells) {
            g.renderItem(cell.stack(), cell.x(), cell.y());
            g.renderItemDecorations(font, cell.stack(), cell.x(), cell.y());
        }
    }

    /** A thick edge round an item: the one that is about to go. */
    public static void mark(GuiGraphics g, int x, int y, int colour) {
        g.pose().pushPose();
        g.pose().translate(0, 0, 250);
        g.renderOutline(x - 1, y - 1, 18, 18, colour);
        g.renderOutline(x - 2, y - 2, 20, 20, colour);
        g.pose().popPose();
    }
}
