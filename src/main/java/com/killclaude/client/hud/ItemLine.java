package com.killclaude.client.hud;

import com.killclaude.items.ItemText;
import com.killclaude.items.ItemTiers;
import com.killclaude.items.PassiveItem;
import com.killclaude.items.Tier;
import com.killclaude.mixin.client.GuiAccess;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** What an item you look at does, in a sentence, where the short messages stand above the hotbar (HUD_AND_UI §2i). */
public final class ItemLine {
    private ItemLine() {}

    /** Two lines of this hold the longest short line there may be (COMBAT §3b: 110 letters). */
    private static final int WIDEST = 320, ROW = 10, PAD = 5;

    /**
     * @param count how many there are of it
     * @param hint  what the buttons do; left out if the box would reach the crosshair
     */
    public static void draw(GuiGraphics g, ItemStack stack, int count, Component hint) {
        Minecraft mc = Minecraft.getInstance();
        Font font = mc.font;
        Component name = Fonts.display(count > 1 ? Component.translatable("killclaude.loot.several", stack.getHoverName(), count) : stack.getHoverName());
        // White says Common here too: our own edge is too close to the red of a Legendary.
        Tier tier = ItemTiers.of(stack);
        if (tier != null) name = Component.empty().append(name).append("  ").append(Fonts.small(tier.label()));
        // Whether it is a first copy or one more decides what it is worth.
        int have = stack.getItem() instanceof PassiveItem && mc.player != null ? mc.player.getInventory().countItem(stack.getItem()) : 0;
        if (have > 0) name = Component.empty().append(name).append("  ").append(Fonts.small(Component.translatable("killclaude.pack.have", have)).withColor(Ui.OAT_DARK & 0xFFFFFF));
        Component brief = ItemText.brief(stack);
        List<FormattedCharSequence> lines = brief == null ? List.of() : split(font, brief.copy().withColor(Ui.OAT_DARK & 0xFFFFFF), Math.min(WIDEST, g.guiWidth() - 40));

        // The bottom of the box for short messages, or above it while one is there.
        int bottom = g.guiHeight() - Math.max(68, Math.max(mc.gui.leftHeight, mc.gui.rightHeight) + 9) + 8;
        if (((GuiAccess) mc.gui).killclaude$messageTime() > 0) bottom -= 19;
        int high = 2 * PAD - 2 + ROW * (1 + lines.size());
        hint = Fonts.small(hint);
        boolean hinted = bottom - high - ROW > g.guiHeight() / 2 + 10;
        if (hinted) high += ROW;
        int wide = Math.max(font.width(name), hinted ? font.width(hint) : 0);
        for (FormattedCharSequence line : lines) wide = Math.max(wide, font.width(line));

        int middle = g.guiWidth() / 2, y = bottom - high;
        int colour = Ui.rarity(stack);
        Ui.panel(g, middle - wide / 2 - 7, y, wide + 14, high, tier != null ? 0xFF000000 | tier.color : colour == Ui.IVORY ? Ui.EDGE : colour);
        y += PAD;
        g.drawString(font, name, middle - font.width(name) / 2, y, colour, false);
        for (FormattedCharSequence line : lines) g.drawString(font, line, middle - font.width(line) / 2, y += ROW, Ui.OAT_DARK, false);
        if (hinted) g.drawString(font, hint, middle - font.width(hint) / 2, y + ROW - 1, Ui.PLATE, false);
    }

    /** The buttons of {@link #draw}'s hint, and that sneaking shows {@link #card}. */
    public static Component more(Component buttons) {
        return Component.translatable("killclaude.chest.hint.more", buttons, Minecraft.getInstance().options.keyShift.getTranslatedKeyMessage());
    }

    /** All of it: the card the game shows for an item everywhere, beside the crosshair. */
    public static void card(GuiGraphics g, ItemStack stack, int count, Component hint) {
        Minecraft mc = Minecraft.getInstance();
        List<Component> lines = new ArrayList<>(Screen.getTooltipFromItem(mc, stack));
        if (count > 1 && !lines.isEmpty()) lines.set(0, Component.translatable("killclaude.loot.several", lines.get(0), count));
        lines.add(hint.copy().withStyle(ChatFormatting.GRAY));
        g.renderTooltip(mc.font, lines, stack.getTooltipImage(), stack, g.guiWidth() / 2 + 8, g.guiHeight() / 2 + 4);
        // Its letters wait for the next flush, and by then other layers have drawn over their depth.
        g.flush();
    }

    /** In as few lines as fit, all about the same length: a last line of one word looks like a mistake. */
    private static List<FormattedCharSequence> split(Font font, Component text, int widest) {
        List<FormattedCharSequence> best = font.split(text, widest);
        for (int width = widest - 10; width > 80; width -= 10) {
            List<FormattedCharSequence> narrower = font.split(text, width);
            if (narrower.size() > best.size()) break;
            best = narrower;
        }
        return best;
    }
}
