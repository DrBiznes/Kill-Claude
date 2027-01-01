package com.killclaude.subagent.client;

import com.killclaude.client.hud.Fonts;
import com.killclaude.client.hud.Ui;
import com.killclaude.client.hubscreen.HubScreen;
import com.killclaude.meta.client.MyProfile;
import com.killclaude.subagent.Herd;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * One page of the rancher's book. The frame round it, with his line, the tabs and the foot, is {@link RanchBookScreen}'s. A page is made anew
 * each time the book opens. It looks up what the player has whenever it draws, because the server may have changed it since.
 */
public abstract class BookPage {
    /** Where a page begins under the tabs, from the book's top edge, and where it has to end. With a foot it ends at {@link #FOOT}. */
    public static final int TOP = HubScreen.TOP + 15, END = HubScreen.TALL - HubScreen.PAD, FOOT = END - 11;
    protected static final int GOLD = 0xFFF2B632;

    protected final RanchBookScreen book;
    protected final Font font = Minecraft.getInstance().font;

    protected BookPage(RanchBookScreen book) {
        this.book = book;
    }

    /** What he says while the mouse is on nothing. */
    protected abstract Component line();

    /** Everything on it. For what the mouse is on, call {@link RanchBookScreen#says} and {@link RanchBookScreen#tooltip}. */
    protected abstract void draw(GuiGraphics g, int mouseX, int mouseY);

    /** @return whether something was clicked, which then makes the sound */
    protected abstract boolean click(int mouseX, int mouseY);

    /** @return whether that was over something that scrolls */
    protected boolean scroll(int mouseX, int mouseY, double by) {
        return false;
    }

    /** Called when the screen is laid out, for buttons. */
    protected void layout() {}

    /** @param open whether this is the page that shows */
    protected void tick(boolean open) {}

    /** One gray line along the bottom, or null. */
    protected @Nullable Component foot() {
        return null;
    }

    // ---- For all of them -------------------------------------------------------------------------------

    /** The page's left and right edge and its top, on the screen. */
    protected final int left() {
        return book.left() + HubScreen.PAD;
    }

    protected final int right() {
        return book.left() + HubScreen.WIDE - HubScreen.PAD;
    }

    protected final int top() {
        return book.top() + TOP;
    }

    /** A line of his: {@code killclaude.ranch.book.says.<what>}. It may name the keys for use, sneak and swap hands, in that order. */
    public static Component says(String what) {
        return Component.translatable("killclaude.ranch.book.says." + what, Component.keybind("key.use"), Component.keybind("key.sneak"), Component.keybind("key.swapOffhand"));
    }

    protected static Herd herd() {
        return MyProfile.get(Herd.PART);
    }

    /** Every one this build knows, in the order they were found. */
    protected static List<Herd.One> all() {
        return herd().all().stream().filter(one -> one.isA() != null).toList();
    }

    protected static boolean in(int mouseX, int mouseY, int ax, int ay, int wide, int tall) {
        return HubScreen.in(mouseX, mouseY, ax, ay, wide, tall);
    }

    /** In a tooltip, what comes after the name. */
    protected static Component gray(Component text) {
        return text.copy().withStyle(s -> s.withColor(Ui.OAT_DARK & 0xFFFFFF));
    }

    /** A small flat button with one word on it, like a tab. */
    protected final void press(GuiGraphics g, Component label, int bx, int by, int wide, int tall, boolean on, boolean over, int colour) {
        g.fill(bx + 1, by + 1, bx + wide - 1, by + tall - 1, on ? Ui.SLATE_2 : Ui.SLATE);
        Ui.edge(g, bx, by, wide, tall, on ? Ui.IVORY : over ? Ui.CLAY : Ui.SLATE_3);
        Ui.fitted(g, font, Fonts.small(label), bx + wide / 2, by + (tall - 7) / 2, wide - 4, 1, colour, true);
    }
}
