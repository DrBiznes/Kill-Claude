package com.killclaude.items.swap.client;

import com.killclaude.client.hud.Ui;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * No room for it (HUD_AND_UI §2k): what you carry on the left, the new thing on the right, and under it what you point at. One click
 * swaps. In the middle of the screen, where the mouse is anyway; the game goes on round it.
 */
public final class SwapScreen extends Screen {
    private static final int PAD = 8, LEFT = PackGrid.WIDTH + 2 * PAD, RIGHT = 168, GAP = 4, HEAD = 15;
    /** The click that opened it, or the second half of a double click, must not destroy anything. */
    private static final int DEAF_MILLIS = 250;

    private final SwapPayload offer;
    /** Whether what goes is destroyed, or only dropped. */
    private final boolean destroys;
    private final long opened = Util.getMillis();
    private final ItemCard fresh;
    /** What the inventory held when the grid was made: it can change while the window is open. */
    private List<Integer> slots = List.of();
    private List<Item> held = List.of();
    private PackGrid grid;
    private int over = -1;
    private @Nullable ItemStack shown;
    private @Nullable ItemCard old;
    private boolean sent;

    SwapScreen(SwapPayload offer) {
        super(Component.translatable("killclaude.swap.title"));
        this.offer = offer;
        this.destroys = ItemKind.of(offer.stack()) == ItemKind.PASSIVE;
        Component head = offer.price() > 0 ? Component.translatable("killclaude.swap.new.price", offer.price()) : Component.translatable("killclaude.swap.new");
        this.fresh = new ItemCard(offer.stack(), head, Ui.CLAY_LIGHT, 0, RIGHT);
    }

    int id() {
        return offer.id();
    }

    private int left() {
        return (width - LEFT - GAP - RIGHT) / 2;
    }

    private int top() {
        return Math.max(4, height / 2 - Math.max(100, panelHeight() / 2));
    }

    private int panelHeight() {
        return grid.height + HEAD + 2 * PAD;
    }

    @Override
    protected void init() {
        look();
    }

    @Override
    public void tick() {
        if (minecraft.player == null || !minecraft.player.isAlive()) onClose();
        else look();
    }

    /** What can go, as the inventory is now. */
    private void look() {
        Inventory inventory = minecraft.player.getInventory();
        List<Integer> now = IntStream.range(0, inventory.getContainerSize()).filter(i -> Swaps.replaces(minecraft.player, offer.stack(), i)).boxed().toList();
        List<Item> items = now.stream().map(i -> inventory.getItem(i).getItem()).toList();
        if (grid != null && now.equals(slots) && items.equals(held)) return;
        slots = now;
        held = items;
        grid = new PackGrid(inventory, now, destroys);
    }

    private int slotAt(double x, double y) {
        return grid.at(x - left() - PAD, y - top() - PAD - HEAD);
    }

    /** For the robot: where on the screen this slot is, in gui pixels. */
    public int @Nullable [] middle(int slot) {
        int[] at = grid.middle(slot);
        return at == null ? null : new int[] {left() + PAD + at[0], top() + PAD + HEAD + at[1]};
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        int x = left(), y = top();
        over = slotAt(mouseX, mouseY);
        Ui.panel(g, x, y, LEFT, panelHeight(), Ui.EDGE);
        g.drawString(font, title, x + PAD, y + PAD, Ui.IVORY, false);
        grid.draw(g, x + PAD, y + PAD + HEAD, over);

        int right = x + LEFT + GAP;
        fresh.draw(g, right, y);
        ItemStack stack = over < 0 ? null : minecraft.player.getInventory().getItem(over);
        if (stack == null || stack.isEmpty()) {
            shown = null;
            old = null;
        } else if (shown == null || !ItemStack.matches(shown, stack)) {
            shown = stack.copy();
            old = new ItemCard(shown, Component.translatable(destroys ? "killclaude.swap.destroyed" : "killclaude.swap.dropped"), destroys ? Ui.RED : Ui.CLAY_LIGHT, destroys ? Ui.RED : 0, RIGHT);
        }
        int below = y + fresh.height + GAP;
        if (old != null) {
            old.draw(g, right, below);
            return;
        }
        List<FormattedCharSequence> how = font.split(Component.translatable(destroys ? "killclaude.swap.how" : "killclaude.swap.how.hand"), RIGHT - 2 * PAD);
        Ui.panel(g, right, below, RIGHT, how.size() * 10 + 2 * PAD - 2, Ui.EDGE);
        for (int i = 0; i < how.size(); i++) g.drawString(font, how.get(i), right + PAD, below + PAD + i * 10, Ui.OAT, false);
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        int slot = slotAt(x, y);
        if (sent || button != InputConstants.MOUSE_BUTTON_LEFT || slot < 0 || Util.getMillis() - opened < DEAF_MILLIS) return super.mouseClicked(x, y, button);
        Item item = minecraft.player.getInventory().getItem(slot).getItem();
        // The server closes this window, or sends the next one.
        sent = true;
        PacketDistributor.sendToServer(new SwapChoicePayload(offer.id(), slot, item));
        return true;
    }

    /** The server found something else in that slot. */
    void again() {
        sent = false;
    }

    /** The inventory's own key closes it too, as it does every window with your things in it. */
    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void onClose() {
        if (!sent) PacketDistributor.sendToServer(new SwapChoicePayload(offer.id(), SwapChoicePayload.LEAVE, offer.stack().getItem()));
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
