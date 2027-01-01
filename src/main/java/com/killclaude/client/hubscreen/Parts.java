package com.killclaude.client.hubscreen;

import com.mojang.math.Axis;
import net.minecraft.Util;
import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** The pieces a hub person's screen is put together from, beside the {@link Grid}. */
public final class Parts {
    private Parts() {}

    /** A slot's side, and the room between two. */
    public static final int SLOT = 20, SLOT_GAP = 3;

    /**
     * A small square for one thing to put on, take or switch.
     *
     * @param has whether it is yours: a question mark if not
     * @param on  whether it is in use: an ivory edge and a star
     */
    public static void slot(GuiGraphics g, Font font, int sx, int sy, boolean has, boolean on, boolean over) {
        g.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, has ? Ui.SLATE_2 : Ui.SLATE);
        Ui.edge(g, sx, sy, SLOT, SLOT, on ? Ui.IVORY : over && has ? Ui.CLAY : Ui.SLATE_3);
        if (!has) g.drawCenteredString(font, "?", sx + SLOT / 2, sy + 6, Ui.SLATE_3);
        if (on) Ui.star(g, sx + SLOT - 8, sy + 1, 3, Ui.CLAY_LIGHT);
    }

    /** The box in the middle that shows what you picked. Empty, it holds a question mark. */
    public static void stage(GuiGraphics g, Font font, int sx, int sy, int wide, int tall, boolean empty) {
        g.fill(sx + 1, sy + 1, sx + wide - 1, sy + tall - 1, Ui.SLATE_2);
        Ui.edge(g, sx, sy, wide, tall, Ui.SLATE_3);
        if (empty) g.drawCenteredString(font, "?", sx + wide / 2, sy + tall / 2 - 12, Ui.SLATE_3);
    }

    /** Somebody on the stage as they are in the world, turning their head to the mouse. The two rows of {@link #captions} stay free below. */
    public static void figure(GuiGraphics g, int sx, int sy, int wide, int tall, LivingEntity who, int size, int mouseX, int mouseY) {
        InventoryScreen.renderEntityInInventoryFollowsMouse(g, sx + 2, sy + 2, sx + wide - 2, sy + tall - 26, size, 0.0625f, mouseX, mouseY, who);
    }

    /**
     * An item on the stage, large, as it lies in the inventory. It doesn't turn: guns and wands draw themselves, and turned they
     * were not there at all.
     *
     * @param gray a shape only, for what is not yours yet
     */
    public static void item(GuiGraphics g, int sx, int sy, int wide, int tall, ItemStack stack, boolean gray) {
        float size = Math.min(wide, tall - 26) * 0.6f / 16;
        g.pose().pushPose();
        g.pose().translate(sx + wide / 2f, sy + (tall - 26) / 2f, 150);
        g.pose().mulPose(Axis.YP.rotationDegrees(Util.getMillis() % 7200 / 20f));
        g.pose().scale(size, size, size);
        // renderItem draws 150 forward. Without this the item would swing round the stage's middle at that distance, out of sight.
        g.pose().translate(0, 0, -150);
        if (gray) g.setColor(0.3f, 0.3f, 0.3f, 1);
        g.renderItem(stack, -8, -8);
        g.flush();
        g.setColor(1, 1, 1, 1);
        g.pose().popPose();
    }

    /** A name and a smaller row under it, at the foot of the stage. */
    public static void captions(GuiGraphics g, Font font, int sx, int sy, int wide, int tall, Component name, int colour, Component below) {
        g.drawCenteredString(font, Fonts.display(font.getSplitter().plainHeadByWidth(name.getString(), wide - 8, Fonts.DISPLAY_STYLE)), sx + wide / 2, sy + tall - 23, colour);
        g.drawCenteredString(font, Fonts.small(font.getSplitter().plainHeadByWidth(below.getString(), wide - 8, Fonts.SMALL_STYLE)), sx + wide / 2, sy + tall - 13, Ui.OAT_DARK);
    }

    /**
     * Text in rows, as on the right of a screen. If it has more rows than there is room for, it is drawn smaller before any of it is left out.
     *
     * @return the height of the next free row
     */
    public static int text(GuiGraphics g, Font font, Component text, int tx, int ty, int wide, int rows, int colour) {
        List<FormattedCharSequence> lines = font.split(text, wide);
        if (lines.size() <= rows) {
            for (int i = 0; i < lines.size(); i++) g.drawString(font, lines.get(i), tx, ty + i * 10, colour, false);
            return ty + lines.size() * 10;
        }
        // Too long for its place at this window and GUI scale: smaller letters, in the same height, before a sentence is cut off.
        float small = Ui.SMALLEST_TEXT;
        lines = font.split(text, (int) (wide / small));
        int fit = Math.min(lines.size(), rows * 10 / 8);
        g.pose().pushPose();
        g.pose().translate(tx, ty, 0);
        g.pose().scale(small, small, 1);
        for (int i = 0; i < fit; i++) g.drawString(font, lines.get(i), 0, Math.round(i * 8 / small), colour, false);
        g.pose().popPose();
        return ty + fit * 8;
    }

    /** A small heading over a row of slots. */
    public static void heading(GuiGraphics g, Font font, Component text, int tx, int ty) {
        g.drawString(font, Fonts.small(text), tx, ty - 1, Ui.OAT_DARK, false);
    }

    /** A small flat button with one word on it, like a tab. @param on for the one of several that is picked */
    public static void press(GuiGraphics g, Font font, Component label, int bx, int by, int wide, int tall, boolean on, boolean over, int colour) {
        g.fill(bx + 1, by + 1, bx + wide - 1, by + tall - 1, on ? Ui.SLATE_2 : Ui.SLATE);
        Ui.edge(g, bx, by, wide, tall, on ? Ui.IVORY : over ? Ui.CLAY : Ui.SLATE_3);
        Ui.fitted(g, font, Fonts.small(label), bx + wide / 2, by + (tall - 7) / 2, wide - 4, 1, colour, true);
    }

    /** A thin bar for how far a task is, with its numbers at the right end. */
    public static void progress(GuiGraphics g, Font font, int tx, int ty, int wide, int have, int need) {
        Component numbers = Fonts.small(Math.min(have, need) + " / " + need);
        int bar = wide - font.width(numbers) - 6;
        Ui.line(g, tx, ty + 3, bar, 2, need <= 0 ? 1 : have / (float) need, have >= need ? Ui.HEALTH : Ui.CLAY, Ui.SLATE_3);
        g.drawString(font, numbers, tx + bar + 6, ty - 1, have >= need ? Ui.HEALTH : Ui.OAT, false);
    }
}
