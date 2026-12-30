package com.killclaude.client.hud;

import com.killclaude.client.pack.ItemCard;
import com.killclaude.client.pack.PackGrid;
import com.killclaude.combat.CombatZones;
import com.killclaude.items.ItemKind;
import com.killclaude.items.ItemModule;
import com.killclaude.items.ItemTuning;
import com.killclaude.items.PackRules;
import com.killclaude.items.Passive;
import com.killclaude.items.PassiveItem;
import com.killclaude.items.swap.DestroyItemPayload;
import com.killclaude.mixin.client.SlotAccess;
import com.killclaude.net.HudPayload;
import com.killclaude.world.hub.opening.Lesson;
import com.killclaude.world.hub.opening.client.LessonClient;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/**
 * Our own inventory (HUD_AND_UI §2g) over Minecraft's slots: the items on the left sorted by tier, yourself in the middle, what the
 * item under the mouse does and your stats on the right. The hotbar is the one the HUD shows, at the same place. Everything on it
 * works as in Minecraft; the items that work by being carried stay put and can only be destroyed.
 */
public final class KcInventoryScreen extends InventoryScreen {
    private static final int MARGIN = 6, PAD = 7, TOP = 8, HEAD = 19;
    private static final int FEWEST = 6, MOST = 9;
    /** The card: as narrow as this on a small window, and as wide as a sentence reads well on a big one. */
    private static final int CARD_NARROW = 128, CARD_WIDE = 200, MIDDLE = 64, STATS = 67;
    /** Where slots nobody should see lie. */
    private static final int AWAY = -10_000;

    /** Laid out anew each frame, as items come and go. */
    private PackGrid items, rest;
    private int listWidth, listHeight, card = CARD_NARROW, cardX, statsY, ruleY;
    /** Which inventory slot the card is about, and which one is red; -1 for none. */
    private int shown = -1, marked = -1;
    private ItemStack markedStack = ItemStack.EMPTY;
    /** An item held with the left button. It isn't on Minecraft's cursor, because it can't go anywhere. */
    private @Nullable PackGrid.Cell held;

    public KcInventoryScreen(Player player) {
        super(player);
    }

    @Override
    protected void init() {
        super.init();
        // The recipe book remembers that it was open.
        if (getRecipeBookComponent().isVisible()) getRecipeBookComponent().toggleVisibility();
        for (GuiEventListener widget : List.copyOf(children())) {
            if (widget instanceof ImageButton || widget == getRecipeBookComponent()) removeWidget(widget);
        }
        // So that a slot's place is its place on the screen.
        leftPos = topPos = 0;
        imageWidth = width;
        imageHeight = height;
        layout();
    }

    // ---- Where everything is --------------------------------------------------------------------

    /** What can't be moved, dropped or given away, only destroyed. */
    private static boolean stays(ItemStack stack) {
        return ItemKind.of(stack) == ItemKind.PASSIVE;
    }

    private Inventory inventory() {
        return minecraft.player.getInventory();
    }

    private void layout() {
        Inventory inventory = inventory();
        List<List<Integer>> tiers = PackGrid.byTier(inventory);
        List<Integer> ammo = new ArrayList<>(), other = new ArrayList<>();
        ItemStack carried = menu.getCarried();
        boolean room = false;
        for (int slot : PackGrid.packSlots()) {
            ItemStack stack = inventory.getItem(slot);
            if (stays(stack)) continue;
            if (PackRules.isForAmmo(slot) && PackRules.apply(inventory.player)) ammo.add(slot);
            else if (!stack.isEmpty()) (ItemKind.of(stack) == ItemKind.AMMO ? ammo : other).add(slot);
            else if (!room && !carried.isEmpty() && !PackRules.isRow(slot) && PackRules.mayGo(inventory.player, slot, carried)) {
                // The one empty slot there is, only while there is something to put in it.
                room = true;
                other.add(slot);
            }
        }
        List<List<Integer>> below = List.of(ammo, other);
        // Not over the hearts and the food, which matter while the fight goes on around you.
        int columns = FEWEST, bottom;
        int widest = Mth.clamp(width * 2 / 5, CARD_NARROW, CARD_WIDE);
        while (true) {
            listWidth = PackGrid.width(columns) + 2 * PAD;
            bottom = height - (MARGIN + Math.max(listWidth, widest) > width / 2 - 91 ? Math.max(39, Math.max(minecraft.gui.leftHeight, minecraft.gui.rightHeight)) + 3 : 32);
            listHeight = bottom - TOP;
            int needed = HEAD + PAD + PackGrid.height(tiers, columns) + 9 + PackGrid.height(below, columns);
            if (needed <= listHeight || columns == MOST) break;
            columns++;
        }
        items = new PackGrid(inventory, tiers, MARGIN + PAD, TOP + HEAD, columns);
        ruleY = TOP + HEAD + items.height + 4;
        rest = new PackGrid(inventory, below, MARGIN + PAD, ruleY + 5, columns);
        // The room the list and you in the middle leave, so text has lines long enough to read.
        card = Mth.clamp(width - 2 * MARGIN - listWidth - 8 - MIDDLE, CARD_NARROW, widest);
        cardX = width - MARGIN - card;
        statsY = bottom - STATS;

        for (Slot slot : menu.slots) {
            int x = AWAY, y = AWAY;
            if (slot.container == inventory) {
                int index = slot.getSlotIndex();
                PackGrid.Cell cell = items.of(index);
                if (cell == null) cell = rest.of(index);
                if (Inventory.isHotbarSlot(index)) {
                    x = width / 2 - 88 + index * 20;
                    y = height - 19;
                } else if (index == Inventory.SLOT_OFFHAND) {
                    x = offhandX();
                    y = height - 19;
                } else if (cell != null) {
                    x = cell.x();
                    y = cell.y();
                }
            }
            ((SlotAccess) slot).killclaude$x(x);
            ((SlotAccess) slot).killclaude$y(y);
        }
        if (shown >= 0 && inventory.getItem(shown).isEmpty()) shown = -1;
        // Never what happened to move into its place.
        if (marked >= 0 && inventory.getItem(marked) != markedStack && !ItemStack.isSameItemSameComponents(inventory.getItem(marked), markedStack)) mark(-1);
    }

    /** Where the HUD draws it. */
    private int offhandX() {
        return minecraft.player.getMainArm() == HumanoidArm.RIGHT ? width / 2 - 91 - 26 : width / 2 + 91 + 10;
    }

    private boolean onPanel(double x, double y) {
        return x >= MARGIN && x < MARGIN + listWidth && y >= TOP && y < TOP + listHeight || x >= cardX && x < cardX + card && y >= TOP && y < statsY + STATS
                || x >= width / 2 - 91 && x < width / 2 + 91 && y >= height - 22;
    }

    // ---- Drawing --------------------------------------------------------------------------------

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        layout();
        super.render(g, mouseX, mouseY, partialTick);
        PackGrid.Cell from = held == null ? null : items.of(held.slot());
        if (from == null) {
            held = null;
        } else if (!from.has(mouseX, mouseY)) {
            g.pose().pushPose();
            g.pose().translate(0, 0, 232);
            g.renderItem(from.stack(), mouseX - 8, mouseY - 8);
            g.renderItemDecorations(font, from.stack(), mouseX - 8, mouseY - 8);
            if (!onPanel(mouseX, mouseY)) PackGrid.mark(g, mouseX - 8, mouseY - 8, Ui.RED);
            g.pose().popPose();
        }
    }

    /** The game goes on around you, so it isn't blurred or dimmed. */
    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBg(g, partialTick, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        Ui.panel(g, MARGIN, TOP, listWidth, listHeight, Ui.EDGE);
        int x = MARGIN + PAD, right = MARGIN + listWidth - PAD;
        Ui.star(g, x, TOP + 6, 3, Ui.CLAY);
        g.drawString(font, Fonts.display(Component.translatable("killclaude.pack.title")), x + 11, TOP + 5, Ui.IVORY, false);
        int used = 0, all = 0;
        for (int slot : PackGrid.packSlots()) {
            if (PackRules.isForAmmo(slot) || PackRules.isRow(slot) && !PackRules.rowOpen(inventory())) continue;
            all++;
            if (!inventory().getItem(slot).isEmpty()) used++;
        }
        Component count = Fonts.small(Component.translatable("killclaude.pack.count", used, all));
        g.drawString(font, count, right - font.width(count), TOP + 5, used >= all ? Ui.CLAY_LIGHT : Ui.OAT_DARK, false);
        g.fill(x, TOP + 16, right, TOP + 17, Ui.SLATE_3);
        items.plates(g);
        if (!rest.cells.isEmpty()) {
            if (items.height > 0) g.fill(x, ruleY, right, ruleY + 1, Ui.SLATE_3);
            rest.plates(g);
        }
        LessonClient.render(g, x, right, ruleY + 5 + rest.height, TOP + listHeight - 4);
        // The hotbar is the HUD's own, unless that is off.
        if (minecraft.options.hideGui || !CombatZones.isCombatZone(minecraft.player)) Ui.panel(g, width / 2 - 91, height - 22, 182, 22, Ui.EDGE);
        if (minecraft.player.getOffhandItem().isEmpty()) Ui.panel(g, offhandX() - 3, height - 22, 22, 22, Ui.EDGE);

        int left = MARGIN + listWidth + 4, end = cardX - 4, floor = height - Math.max(39, minecraft.gui.leftHeight) - 4;
        if (end - left > 50) {
            int scale = (int) Math.min((floor - TOP) / 2.5f, (end - left) / 1.3f);
            renderEntityInInventoryFollowsMouse(g, left, TOP, end, floor, scale, 0.0625f, mouseX, mouseY, minecraft.player);
        }
    }

    @Override
    protected void renderSlot(GuiGraphics g, Slot slot) {
        if (slot.x != AWAY) super.renderSlot(g, slot);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        Slot over = getSlotUnderMouse();
        if (over != null && over.hasItem() && held == null) {
            shown = over.getSlotIndex();
            if (stays(over.getItem())) LessonClient.did(Lesson.Step.READ);
        }
        if (marked >= 0) {
            PackGrid.Cell cell = items.of(marked);
            if (cell != null) PackGrid.mark(g, cell.x(), cell.y(), Ui.RED);
        }
        ItemStack stack = shown < 0 ? ItemStack.EMPTY : inventory().getItem(shown);
        boolean stats = true;
        if (!stack.isEmpty()) {
            boolean passive = stays(stack);
            boolean red = passive && shown == marked;
            int room = statsY - 4 - TOP - (red ? 22 : 0);
            // A weapon can have more to say than there is room for above the numbers, which it doesn't change anyway.
            stats = passive || ItemCard.height(stack, card) <= room;
            int have = passive || stack.getCount() > 1 ? inventory().countItem(stack.getItem()) : 0;
            Component hint = red ? null : passive ? Component.translatable("killclaude.pack.destroy")
                    : Component.translatable("killclaude.pack.drop", minecraft.options.keyDrop.getTranslatedKeyMessage());
            int y = TOP + ItemCard.draw(g, stack, have, hint, cardX, TOP, card, stats ? room : statsY + STATS - TOP) + 4;
            if (red) {
                Ui.panel(g, cardX, y, card, 18, Ui.RED);
                Component again = Component.translatable("killclaude.pack.destroy.again");
                g.drawString(font, again, cardX + (card - font.width(again)) / 2, y + 5, Ui.IVORY, false);
            }
        }
        if (stats) stats(g, stack);
    }

    /** The card says it all, and it covers nothing. */
    @Override
    protected void renderTooltip(GuiGraphics g, int x, int y) {}

    private void stats(GuiGraphics g, ItemStack stack) {
        Ui.panel(g, cardX, statsY, card, STATS, Ui.EDGE);
        HudPayload.Stats s = HudState.stats();
        Passive passive = stack.getItem() instanceof PassiveItem item ? item.passive() : null;
        int count = passive == null ? 0 : inventory().countItem(ItemModule.item(passive));
        double copies = passive == null ? 0 : passive.strength(count);
        boolean air = passive == Passive.AIR_GAP && !minecraft.player.onGround();
        double guard = passive == Passive.CHECKSUM_RING ? copies * ItemTuning.CHECKSUM_REDUCTION : air ? ItemTuning.AIR_GAP_REDUCTION_STACKING.of(count) * ItemTuning.AIR_GAP_REDUCTION : 0;
        stat(g, 0, "damage", s.damage(), air ? copies * ItemTuning.AIR_GAP_DAMAGE : 0);
        stat(g, 1, "rate", s.rate(), passive == Passive.LOW_LATENCY ? copies * ItemTuning.LOW_LATENCY_SPEED : 0);
        stat(g, 2, "crit", s.crit(), 0);
        stat(g, 3, "reload", s.reload(), passive == Passive.LAZY_LOADING ? copies * ItemTuning.LAZY_LOADING_SPEED : 0);
        stat(g, 4, "guard", s.guard(), guard);
        stat(g, 5, "speed", s.speed(), 0);
    }

    /** @param from how much of the value the item on the card gives */
    private void stat(GuiGraphics g, int index, String name, double value, double from) {
        int x = cardX + PAD + index % 2 * (card / 2 - 3), y = statsY + 5 + index / 2 * 20;
        g.drawString(font, Fonts.small(Component.translatable("killclaude.stat." + name)), x, y, Ui.OAT_DARK, false);
        Component text = Fonts.small(Math.round(value * 100) + "%");
        g.drawString(font, text, x, y + 9, from > 0 ? Ui.CLAY_LIGHT : Ui.IVORY, false);
        if (from > 0) g.drawString(font, Fonts.small("+" + Math.round(from * 100)), x + font.width(text) + 4, y + 9, Ui.CLAY, false);
    }

    // ---- The mouse ------------------------------------------------------------------------------

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        PackGrid.Cell cell = items.at(x, y);
        if (cell == null || !menu.getCarried().isEmpty()) {
            if (cell == null) mark(-1);
            return cell != null || super.mouseClicked(x, y, button);
        }
        shown = cell.slot();
        if (button == 0) {
            mark(-1);
            held = cell;
        } else if (button == 1) {
            if (marked == cell.slot()) destroy(cell.slot());
            else mark(cell.slot());
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        if (held == null) return super.mouseReleased(x, y, button);
        if (button != 0) return true;
        int slot = held.slot();
        held = null;
        if (!onPanel(x, y)) destroy(slot);
        return true;
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return held != null || super.mouseDragged(x, y, button, dx, dy);
    }

    /** The keys, too, leave the items alone: Q only marks one, as the right button does. */
    @Override
    protected void slotClicked(@Nullable Slot slot, int id, int button, ClickType type) {
        if (slot != null && stays(slot.getItem())) {
            if (type == ClickType.THROW) mark(slot.getSlotIndex());
            return;
        }
        // Out of the window with what is on the cursor, or Q over a slot.
        if (id == -999 && type == ClickType.PICKUP && !menu.getCarried().isEmpty() || type == ClickType.THROW && slot != null && slot.hasItem()) LessonClient.did(Lesson.Step.DROP);
        super.slotClicked(slot, id, button, type);
    }

    @Override
    protected boolean hasClickedOutside(double x, double y, int left, int top, int button) {
        return !onPanel(x, y);
    }

    private void mark(int slot) {
        marked = slot;
        markedStack = slot < 0 ? ItemStack.EMPTY : inventory().getItem(slot).copy();
    }

    private void destroy(int slot) {
        PacketDistributor.sendToServer(new DestroyItemPayload(slot, inventory().getItem(slot).getItem()));
        LessonClient.did(Lesson.Step.DESTROY);
        mark(-1);
    }
}
