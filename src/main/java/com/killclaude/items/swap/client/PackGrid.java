package com.killclaude.items.swap.client;

import com.killclaude.client.hud.Ui;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Tier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Things out of the inventory in rows, each tier on lines of its own, the best on top. It knows which of them the mouse is on. */
final class PackGrid {
    static final int CELL = 19, COLUMNS = 6, WIDTH = COLUMNS * CELL - 1;
    private static final int BETWEEN = 3;

    private record Cell(int slot, int x, int y, int colour) {}

    private final Inventory inventory;
    private final List<Cell> cells = new ArrayList<>();
    final int height;

    /** @param tiers one line for each tier; otherwise in the order they are in */
    PackGrid(Inventory inventory, List<Integer> slots, boolean tiers) {
        this.inventory = inventory;
        TreeMap<Integer, List<Integer>> rows = new TreeMap<>(Comparator.reverseOrder());
        for (int slot : slots) {
            Tier tier = ItemTiers.of(inventory.getItem(slot));
            rows.computeIfAbsent(!tiers ? 0 : tier == null ? -1 : tier.ordinal(), k -> new ArrayList<>()).add(slot);
        }
        int y = 0;
        for (List<Integer> row : rows.values()) {
            if (y > 0) y += BETWEEN;
            for (int i = 0; i < row.size(); i++) {
                Tier tier = ItemTiers.of(inventory.getItem(row.get(i)));
                cells.add(new Cell(row.get(i), i % COLUMNS * CELL, y + i / COLUMNS * CELL, tier == null || tier == Tier.COMMON ? Ui.PLATE : 0xFF000000 | tier.color));
            }
            y += (row.size() + COLUMNS - 1) / COLUMNS * CELL;
        }
        height = y;
    }

    /** The inventory slot under the mouse, or -1. The gaps belong to the thing beside them. */
    int at(double x, double y) {
        for (Cell cell : cells) if (x >= cell.x && x < cell.x + CELL && y >= cell.y && y < cell.y + CELL) return cell.slot;
        return -1;
    }

    /** The middle of a slot's place, for the robot. */
    int[] middle(int slot) {
        return cells.stream().filter(c -> c.slot == slot).findFirst().map(c -> new int[] {c.x + 9, c.y + 9}).orElse(null);
    }

    void draw(GuiGraphics g, int left, int top, int over) {
        for (Cell cell : cells) {
            ItemStack stack = inventory.getItem(cell.slot);
            int x = left + cell.x, y = top + cell.y;
            boolean lit = cell.slot == over;
            g.fill(x, y, x + 18, y + 18, lit ? Ui.SLATE_3 : Ui.SLATE_2);
            g.fill(x, y + 17, x + 18, y + 18, cell.colour);
            g.renderItem(stack, x + 1, y);
            g.renderItemDecorations(Minecraft.getInstance().font, stack, x + 1, y);
            if (lit) g.renderOutline(x, y, 18, 18, Ui.RED);
        }
    }
}
