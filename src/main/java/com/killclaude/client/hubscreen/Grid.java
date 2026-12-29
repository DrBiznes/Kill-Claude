package com.killclaude.client.hubscreen;

import com.killclaude.client.hud.Ui;
import java.util.function.IntUnaryOperator;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Things to pick from, a cell each, scrolled by the wheel when there are more than fit. Free places are empty frames, so the grid has
 * its full size from the first thing on.
 */
public final class Grid {
    /** Draws what is in a filled cell. Its box and edge are there already. */
    public interface Cell {
        void draw(GuiGraphics g, int index, int cx, int cy, boolean over);
    }

    private static final int CELL_GAP = 2;
    private final int columns, rows, cellW, cellH;
    private int x, y, scroll;

    public Grid(int columns, int rows, int cellW, int cellH) {
        this.columns = columns;
        this.rows = rows;
        this.cellW = cellW;
        this.cellH = cellH;
    }

    public Grid at(int x, int y) {
        this.x = x;
        this.y = y;
        return this;
    }

    public int wide() {
        return columns * (cellW + CELL_GAP) - CELL_GAP;
    }

    public int tall() {
        return rows * (cellH + CELL_GAP) - CELL_GAP;
    }

    public int cellWide() {
        return cellW;
    }

    public int cellTall() {
        return cellH;
    }

    /**
     * @param count  how many things there are
     * @param picked the one with the ivory edge, or -1
     * @param edge   the edge of a cell that is neither picked nor under the mouse, such as gold for something rare; null for the plain one
     * @return the thing under the mouse, or -1
     */
    public int draw(GuiGraphics g, int mouseX, int mouseY, int count, int picked, IntUnaryOperator edge, Cell cell) {
        int all = Math.max(rows, (count + columns - 1) / columns), under = -1;
        scroll = Math.clamp(scroll, 0, all - rows);
        for (int i = scroll * columns; i < (scroll + rows) * columns; i++) {
            int cx = x + i % columns * (cellW + CELL_GAP), cy = y + (i / columns - scroll) * (cellH + CELL_GAP);
            if (i >= count) {
                Ui.edge(g, cx, cy, cellW, cellH, Ui.SLATE_2);
                continue;
            }
            boolean over = HubScreen.in(mouseX, mouseY, cx, cy, cellW, cellH);
            if (over) under = i;
            g.fill(cx + 1, cy + 1, cx + cellW - 1, cy + cellH - 1, Ui.SLATE_2);
            Ui.edge(g, cx, cy, cellW, cellH, i == picked ? Ui.IVORY : over ? Ui.CLAY : edge == null ? Ui.SLATE_3 : edge.applyAsInt(i));
            cell.draw(g, i, cx, cy, over);
        }
        if (all > rows) {
            int knob = tall() * rows / all, top = y + (tall() - knob) * scroll / (all - rows);
            g.fill(x + wide() + 1, top, x + wide() + 2, top + knob, Ui.SLATE_3);
        }
        return under;
    }

    /** The thing at the mouse, or -1. For a click. */
    public int at(double mouseX, double mouseY, int count) {
        for (int i = scroll * columns; i < Math.min(count, (scroll + rows) * columns); i++) {
            if (HubScreen.in(mouseX, mouseY, x + i % columns * (cellW + CELL_GAP), y + (i / columns - scroll) * (cellH + CELL_GAP), cellW, cellH)) return i;
        }
        return -1;
    }

    /** Pass the wheel on from {@code mouseScrolled}. True if the mouse was over the grid. */
    public boolean scrolled(double mouseX, double mouseY, double scrollY) {
        if (!HubScreen.in(mouseX, mouseY, x, y, wide() + 4, tall())) return false;
        scroll -= (int) Math.signum(scrollY);
        return true;
    }

    /** Back to the top, after the list behind it changed, as with another tab. */
    public void top() {
        scroll = 0;
    }
}
