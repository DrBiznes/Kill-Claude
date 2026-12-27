package com.killclaude.items;

import com.killclaude.combat.CombatZones;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;

/**
 * Where in the inventory an item may go (docs/COMBAT_AND_ITEMS.md §2). Nothing else holds a slot rule: whoever adds an item
 * gives it an {@link ItemKind} and puts it in with {@code Inventory.add} or {@code placeItemBackInInventory}, which ask here
 * (mixins on {@code Inventory}, {@code Slot} and {@code AbstractContainerMenu}). What gets past them, such as a pack saved
 * before the rule, is put right by {@link #tidy}. Only in combat zones; elsewhere Minecraft's own rules hold.
 */
public final class PackRules {
    private PackRules() {}

    static void init(IEventBus gameBus) {
        gameBus.addListener((ItemTossEvent event) -> {
            ItemStack stack = event.getEntity().getItem();
            if (!(event.getPlayer() instanceof ServerPlayer player) || !(stack.getItem() instanceof ItemKind.Bound) || !apply(player)) return;
            if (freeSlot(player.getInventory(), stack) < 0) return;
            event.setCanceled(true);
            player.getInventory().add(stack);
            player.inventoryMenu.sendAllDataToRemote();
        });
    }

    /** Whether the rule holds for this player where they are. Both sides. */
    public static boolean apply(Player player) {
        return CombatZones.isCombatZone(player);
    }

    /** @param slot as {@link Inventory} counts: hotbar 0 to 8, pack 9 to 35, armour 36 to 39, offhand 40 */
    public static boolean mayGo(Player player, int slot, ItemStack stack) {
        return stack.isEmpty() || !apply(player) || fits(slot, stack);
    }

    private static boolean fits(int slot, ItemStack stack) {
        return !isHand(slot) || ItemKind.of(stack).inHand;
    }

    private static boolean isHand(int slot) {
        return Inventory.isHotbarSlot(slot) || slot == Inventory.SLOT_OFFHAND;
    }

    /** The first empty slot the item may go to, hotbar first; -1 if there is none. Stands in for {@link Inventory#getFreeSlot}. */
    public static int freeSlot(Inventory inventory, ItemStack stack) {
        if (!apply(inventory.player)) return inventory.getFreeSlot();
        for (int i = 0; i < inventory.items.size(); i++) if (inventory.items.get(i).isEmpty() && fits(i, stack)) return i;
        return -1;
    }

    /**
     * Moves what lies in a slot it may not be in to one where it may, if need be by changing places. With no such slot it
     * stays where it is: nothing is ever dropped or lost.
     */
    public static void tidy(ServerPlayer player) {
        if (!apply(player)) return;
        Inventory inventory = player.getInventory();
        for (int i = 0; i < Inventory.getSelectionSize(); i++) tidy(inventory, i);
        tidy(inventory, Inventory.SLOT_OFFHAND);
    }

    private static void tidy(Inventory inventory, int slot) {
        ItemStack stack = inventory.getItem(slot);
        if (stack.isEmpty() || fits(slot, stack)) return;
        for (ItemStack other : inventory.items) {
            if (other == stack || !ItemStack.isSameItemSameComponents(other, stack)) continue;
            int moved = Math.min(stack.getCount(), other.getMaxStackSize() - other.getCount());
            if (moved <= 0) continue;
            other.grow(moved);
            stack.shrink(moved);
            if (stack.isEmpty()) {
                inventory.setItem(slot, ItemStack.EMPTY);
                return;
            }
        }
        int to = freeSlot(inventory, stack);
        for (int i = 0; to < 0 && i < inventory.items.size(); i++) if (fits(i, stack) && fits(slot, inventory.getItem(i))) to = i;
        if (to < 0) return;
        ItemStack back = inventory.getItem(to);
        inventory.setItem(to, stack);
        inventory.setItem(slot, back);
    }
}
