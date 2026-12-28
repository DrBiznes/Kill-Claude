package com.killclaude.items.swap.client;

import com.killclaude.client.hud.Ui;
import com.killclaude.items.ItemText;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.Tier;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** What one thing is and does, in a dark box: its picture, its name, how many, and its sentence. */
final class ItemCard {
    private static final int PAD = 7, ROW = 10, HEAD = 34, MOST = 6;

    private final ItemStack stack;
    private final int width, edge;
    private final Component head;
    private final int headColour;
    private final List<FormattedCharSequence> text = new ArrayList<>();
    private final int copies;
    final int height;

    /**
     * @param head what happens to it, over its name
     * @param edge the box's edge, or 0 for the colour of its tier
     */
    ItemCard(ItemStack stack, Component head, int headColour, int edge, int width) {
        this.stack = stack;
        this.head = head;
        this.headColour = headColour;
        this.width = width;
        Tier tier = ItemTiers.of(stack);
        this.edge = edge != 0 ? edge : tier == null ? Ui.EDGE : 0xFF000000 | tier.color;
        Font font = Minecraft.getInstance().font;
        Component brief = ItemText.brief(stack);
        if (brief != null) text.addAll(font.split(brief, width - 2 * PAD));
        if (text.size() > MOST) text.subList(MOST, text.size()).clear();
        copies = text.size();
        String more = stack.getDescriptionId() + ".stack";
        if (Language.getInstance().has(more)) text.addAll(font.split(ItemText.line(more), width - 2 * PAD));
        if (text.size() > MOST) text.subList(Math.max(copies, MOST), text.size()).clear();
        height = 2 * PAD + HEAD + text.size() * ROW + (text.size() > copies ? 2 : 0);
    }

    void draw(GuiGraphics g, int x, int y) {
        Font font = Minecraft.getInstance().font;
        Ui.panel(g, x, y, width, height, edge);
        g.pose().pushPose();
        g.pose().translate(x + PAD, y + PAD - 1, 0);
        g.pose().scale(2, 2, 1);
        g.renderItem(stack, 0, 0);
        g.pose().popPose();
        int left = x + PAD + 38, room = width - 38 - 2 * PAD;
        g.drawString(font, Ui.fit(font, head.getString(), room), left, y + PAD, headColour, false);
        Component name = stack.getCount() > 1 ? Component.translatable("killclaude.loot.several", stack.getHoverName(), stack.getCount()) : stack.getHoverName();
        g.drawString(font, Ui.fit(font, name.getString(), room), left, y + PAD + ROW + 1, Ui.rarity(stack), false);
        Tier tier = ItemTiers.of(stack);
        if (tier != null) g.drawString(font, tier.label(), left, y + PAD + 2 * ROW + 2, Ui.PLATE, false);
        int at = y + PAD + HEAD;
        for (int i = 0; i < text.size(); i++, at += ROW) {
            if (i == copies) at += 2;
            g.drawString(font, text.get(i), x + PAD, at, i < copies ? Ui.IVORY : Ui.HEALTH, false);
        }
    }
}
