package com.killclaude.client.pack;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.items.ItemText;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.PassiveItem;
import com.killclaude.items.Tier;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** What one item is and does, in a dark box with its tier's edge. It stands still beside the list, so it never covers what you point at. */
public final class ItemCard {
    private ItemCard() {}

    private static final int PAD = 6, ROW = 10, HEAD = 34, BREAK = 4;

    /** A line of the card. A sentence that takes several lines stands a little apart from its neighbours, so each can be found. */
    private record Row(FormattedCharSequence text, boolean apart) {
        int tall() {
            return ROW + (apart ? BREAK : 0);
        }
    }

    /**
     * @param count how many of it you have; 0 leaves the line out
     * @param hint  what the buttons do with it, as the last line; null for none
     * @param most  the height there is. What doesn't fit is left out from the end, but never the hint
     * @return the height it took
     */
    public static int draw(GuiGraphics g, ItemStack stack, int count, @Nullable Component hint, int x, int y, int width, int most) {
        Font font = Minecraft.getInstance().font;
        List<Row> text = text(stack, width);
        int foot = hint == null ? 0 : ROW + 4;
        int fit = 0, tall = 0;
        while (fit < text.size() && HEAD + PAD + tall + text.get(fit).tall() + foot <= most) tall += text.get(fit++).tall();
        text = text.subList(0, fit);
        int height = HEAD + PAD + tall + foot;

        Tier tier = ItemTiers.of(stack);
        int colour = Ui.rarity(stack);
        Ui.panel(g, x, y, width, height, tier != null ? 0xFF000000 | tier.color : colour == Ui.IVORY ? Ui.EDGE : colour);
        g.pose().pushPose();
        g.pose().translate(x + PAD, y + PAD, 0);
        g.pose().scale(1.5f, 1.5f, 1);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();

        int left = x + PAD + 28, room = width - 2 * PAD - 28;
        List<FormattedCharSequence> name = font.split(Fonts.display(stack.getHoverName()), room);
        boolean two = name.size() > 1;
        int row = y + PAD - (two ? 1 : 0);
        for (int i = 0; i < Math.min(2, name.size()); i++, row += ROW) g.drawString(font, name.get(i), left, row, colour, false);
        Component have = count > 0 ? Component.translatable("killclaude.pack.have", count) : null;
        if (two || tier == null) {
            // One line is left for both.
            Component both = tier == null ? have : have == null || count == 1 ? tier.label() : tier.label().append(" x" + count);
            if (both != null) g.drawString(font, Fonts.small(both), left, row - 1, Ui.OAT_DARK, false);
        } else {
            g.drawString(font, Fonts.small(tier.label()), left, row - 1, Ui.OAT_DARK, false);
            if (have != null) g.drawString(font, Fonts.small(have), left, row + ROW - 1, Ui.OAT_DARK, false);
        }
        row = y + HEAD + 2;
        for (Row line : text) {
            if (line.apart()) row += BREAK;
            g.drawString(font, line.text(), x + PAD, row, Ui.OAT, false);
            row += ROW;
        }
        if (hint != null) g.drawString(font, Fonts.small(hint), x + PAD, y + height - ROW - 4, Ui.PLATE, false);
        return height;
    }

    /** What {@link #draw} would take with a hint, if there were room for all of it. */
    public static int height(ItemStack stack, int width) {
        int tall = 0;
        for (Row row : text(stack, width)) tall += row.tall();
        return HEAD + PAD + tall + ROW + 4;
    }

    private static List<Row> text(ItemStack stack, int width) {
        Minecraft mc = Minecraft.getInstance();
        List<Row> text = new ArrayList<>();
        boolean wrapped = false;
        for (Component line : lines(mc, stack)) {
            List<FormattedCharSequence> split = mc.font.split(line, width - 2 * PAD);
            // Rows of numbers, one line each, stay together.
            boolean apart = !text.isEmpty() && (wrapped || split.size() > 1);
            for (int i = 0; i < split.size(); i++) text.add(new Row(split.get(i), apart && i == 0));
            wrapped = split.size() > 1;
        }
        return text;
    }

    private static List<Component> lines(Minecraft mc, ItemStack stack) {
        List<Component> lines = new ArrayList<>();
        if (stack.getItem() instanceof PassiveItem) {
            ItemText.describe(stack, lines);
            ItemText.add(lines, stack.getDescriptionId() + ".stack");
            return lines;
        }
        Tier tier = ItemTiers.of(stack);
        List<Component> all = Screen.getTooltipFromItem(mc, stack);
        for (int i = 1; i < all.size(); i++) {
            // The name and the tier are at the top already, and room is short.
            if (all.get(i).getString().isBlank() || tier != null && i == 1) continue;
            lines.add(all.get(i));
        }
        return lines;
    }
}
