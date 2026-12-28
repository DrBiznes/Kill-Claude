package com.killclaude.items.swap.client;

import com.killclaude.client.hud.Ui;
import com.killclaude.client.pack.ItemCard;
import com.killclaude.client.pack.PackGrid;
import com.killclaude.items.ItemKind;
import com.killclaude.items.swap.SwapChoicePayload;
import com.killclaude.items.swap.SwapPayload;
import com.killclaude.items.swap.Swaps;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * No room for it (HUD_AND_UI §2k): what you carry on the left, the new thing on the right, and under it what you point at. One click
 * swaps. In the middle of the screen, where the mouse is anyway; the game goes on round it.
 */
public final class SwapScreen extends Screen {
    private static final int TOP = 8, PAD = 7, HEAD = 19, WIDEST = 210, GAP = 4, STRIP = 18, COLUMNS = 6, HOTBAR = 5, HIGHEST = 224;
    /** The click that opened it, or the second half of a double click, must not destroy anything. */
    private static final int DEAF_MILLIS = 250;

    private final SwapPayload offer;
    /** Whether what goes is destroyed, or only dropped. */
    private final boolean destroys;
    private final long opened = Util.getMillis();
    /** Laid out anew each frame, as items come and go. */
    private PackGrid grid;
    private int x, y, cardWidth, listWidth, listHeight, most;
    /** The server has our answer. It closes this window, or sends the next one. */
    private boolean sent;

    SwapScreen(SwapPayload offer) {
        super(Component.translatable("killclaude.swap.title"));
        this.offer = offer;
        this.destroys = ItemKind.of(offer.stack()) == ItemKind.PASSIVE;
    }

    @Override
    protected void init() {
        layout();
    }

    @Override
    public void tick() {
        if (!minecraft.player.isAlive()) onClose();
    }

    private void layout() {
        Inventory inventory = minecraft.player.getInventory();
        List<List<Integer>> all = destroys ? PackGrid.byTier(inventory) : List.of(IntStream.range(0, Inventory.getSelectionSize()).boxed().toList());
        List<List<Integer>> groups = all.stream().map(group -> group.stream().filter(i -> Swaps.replaces(minecraft.player, offer.stack(), i)).toList()).toList();
        int columns = destroys ? COLUMNS : HOTBAR;
        listWidth = Math.max(PackGrid.width(columns), font.width(title) + 11) + 2 * PAD;
        listHeight = HEAD + PackGrid.height(groups, columns) + PAD;
        most = Math.min(HIGHEST, height - TOP);
        cardWidth = Math.min(WIDEST, width - listWidth - GAP - 8);
        x = (width - listWidth - GAP - cardWidth) / 2;
        // High up, so that the hearts stay in sight as far as they can.
        y = Math.min(TOP, height - most);
        grid = new PackGrid(inventory, groups, x + PAD, y + HEAD, columns);
    }

    /** For the robot: where this slot's thing is, in gui pixels. */
    public int @Nullable [] middle(int slot) {
        PackGrid.Cell cell = grid.of(slot);
        return cell == null ? null : new int[] {cell.x() + 8, cell.y() + 8};
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        layout();
        PackGrid.Cell over = grid.at(mouseX, mouseY);
        Ui.panel(g, x, y, listWidth, listHeight, Ui.EDGE);
        Ui.star(g, x + PAD, y + 6, 3, Ui.CLAY);
        g.drawString(font, title, x + PAD + 11, y + 6, Ui.IVORY, false);
        g.fill(x + PAD, y + 16, x + listWidth - PAD, y + 17, Ui.SLATE_3);
        grid.plates(g);
        grid.items(g, font);
        if (over != null) PackGrid.mark(g, over.x(), over.y(), destroys ? Ui.RED : Ui.CLAY_LIGHT);

        int right = x + listWidth + GAP, card = (most - GAP) / 2 - STRIP - 1;
        ItemStack fresh = offer.stack();
        int copies = fresh.getCount();
        Component head = offer.price() > 0 ? Component.translatable("killclaude.swap.new.price", copies, offer.price()) : copies > 1 ? Component.translatable("killclaude.swap.new.several", copies)
                : Component.translatable("killclaude.swap.new");
        strip(g, right, y, head, Ui.EDGE);
        // Always the same while the window is open, so nothing under it jumps.
        int below = y + STRIP + 1 + ItemCard.draw(g, fresh, 0, null, right, y + STRIP + 1, cardWidth, card) + GAP;
        if (over != null) {
            ItemStack old = over.stack();
            Component goes = !destroys ? Component.translatable("killclaude.swap.dropped") : old.getCount() > 1 ? Component.translatable("killclaude.swap.destroyed.all", old.getCount())
                    : Component.translatable("killclaude.swap.destroyed");
            strip(g, right, below, goes, destroys ? Ui.RED : Ui.CLAY_LIGHT);
            ItemCard.draw(g, old, 0, null, right, below + STRIP + 1, cardWidth, card);
            return;
        }
        List<FormattedCharSequence> how = font.split(Component.translatable(destroys ? "killclaude.swap.how" : "killclaude.swap.how.hand"), cardWidth - 2 * PAD);
        Ui.panel(g, right, below, cardWidth, how.size() * 10 + 2 * PAD - 2, Ui.EDGE);
        for (int i = 0; i < how.size(); i++) g.drawString(font, how.get(i), right + PAD, below + PAD + i * 10, Ui.OAT, false);
    }

    private void strip(GuiGraphics g, int left, int top, Component text, int edge) {
        Ui.panel(g, left, top, cardWidth, STRIP, edge);
        g.drawString(font, text, left + (cardWidth - font.width(text)) / 2, top + 5, Ui.IVORY, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        PackGrid.Cell over = grid.at(mouseX, mouseY);
        if (sent || over == null || button != InputConstants.MOUSE_BUTTON_LEFT || Util.getMillis() - opened < DEAF_MILLIS) return super.mouseClicked(mouseX, mouseY, button);
        sent = true;
        PacketDistributor.sendToServer(new SwapChoicePayload(offer.id(), over.slot(), over.stack().getItem()));
        return true;
    }

    /** The inventory's own key closes it too, as it does every window with your things in it. */
    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (!minecraft.options.keyInventory.matches(key, scan)) return super.keyPressed(key, scan, modifiers);
        onClose();
        return true;
    }

    @Override
    public void onClose() {
        PacketDistributor.sendToServer(new SwapChoicePayload(offer.id(), SwapChoicePayload.LEAVE, offer.stack().getItem()));
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
