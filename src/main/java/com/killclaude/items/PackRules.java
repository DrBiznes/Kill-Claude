package com.killclaude.items;

import com.killclaude.combat.CombatZones;
import com.killclaude.rooms.level.Site;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingSwapItemsEvent;
import net.neoforged.neoforge.event.entity.player.ItemEntityPickupEvent;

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
            if (!(event.getPlayer() instanceof ServerPlayer player) || !apply(player)) return;
            if (isWool(stack)) {
                // A wool stays in the hand that carries it.
                event.setCanceled(true);
                if (player.getOffhandItem().isEmpty()) player.getInventory().setItem(Inventory.SLOT_OFFHAND, stack);
                player.inventoryMenu.sendAllDataToRemote();
                return;
            }
            boolean personal = isPersonal(stack);
            if (!personal && !(stack.getItem() instanceof ItemKind.Bound)) return;
            if (!hasRoom(player.getInventory(), stack)) {
                if (personal) keepFor(player, event.getEntity());
                return;
            }
            event.setCanceled(true);
            if (personal) player.displayClientMessage(Component.translatable("killclaude.pack.personal"), true);
            player.getInventory().add(stack);
            // More of it than its stack had room for.
            if (!stack.isEmpty()) give(player, stack);
            player.inventoryMenu.sendAllDataToRemote();
        });
        // The off hand is the wool's, so there is nothing to swap.
        gameBus.addListener((LivingSwapItemsEvent.Hands event) -> {
            if (event.getEntity() instanceof Player player && apply(player)) event.setCanceled(true);
        });
        // Thrown down in a run saved before items were personal.
        gameBus.addListener((ItemEntityPickupEvent.Pre event) -> {
            if (event.getPlayer() instanceof ServerPlayer player && apply(player) && belongsToAnother(player, event.getItemEntity())) event.setCanPickup(TriState.FALSE);
        });
        // Say why something stays on the ground.
        gameBus.addListener((ItemEntityPickupEvent.Pre event) -> {
            if (!(event.getPlayer() instanceof ServerPlayer player) || player.tickCount % 20 != 0 || !apply(player)) return;
            ItemEntity lying = event.getItemEntity();
            if (lying.hasPickUpDelay() || lying.getTarget() != null && !lying.getTarget().equals(player.getUUID()) || belongsToAnother(player, lying)) return;
            if (!hasRoom(player.getInventory(), lying.getItem())) player.displayClientMessage(full(lying.getItem()), true);
        });
    }

    /**
     * Whether it stays with whoever found it (<b>Decided</b>, james, 2026-12-28): what works by being carried can't be thrown out, traded or given
     * to a friend, only destroyed to make room ({@link com.killclaude.items.swap.Swaps}). Weapons, food, tools and ammo can be shared.
     */
    public static boolean isPersonal(ItemStack stack) {
        return ItemKind.of(stack) == ItemKind.PASSIVE;
    }

    /** Whether it lies there because somebody else threw it down, and they can't give it away. */
    public static boolean belongsToAnother(Player player, ItemEntity lying) {
        return isPersonal(lying.getItem()) && lying.getOwner() instanceof Player owner && owner != player;
    }

    /** Into the inventory. What has no room lies down at their feet, where only they can take it, and a run's save knows whose it is. */
    public static void give(ServerPlayer player, ItemStack stack) {
        ItemStack rest = stack.copy();
        if (player.getInventory().add(rest) && rest.isEmpty()) return;
        ItemEntity item = new ItemEntity(player.level(), player.getX(), player.getY() + 0.5, player.getZ(), rest);
        keepFor(player, item);
        player.level().addFreshEntity(item);
    }

    private static void keepFor(ServerPlayer player, ItemEntity item) {
        item.setTarget(player.getUUID());
        item.setUnlimitedLifetime();
        item.setGlowingTag(true);
        item.addTag(Site.RUN_TAG);
    }

    /** What to say when there is no slot for it: which part is full. */
    public static Component full(ItemStack stack) {
        if (isPersonal(stack)) return Component.translatable("killclaude.pack.swap", stack.getHoverName(), Component.keybind("key.use"));
        return Component.translatable(ItemKind.of(stack).inPack ? "killclaude.pack.full" : "killclaude.pack.hotbar_full", stack.getHoverName());
    }

    /** The pack's last slots, as {@link Inventory} counts them, hold only ammo. The rest of the pack takes ammo and what works by being carried. */
    public static final int AMMO_FROM = Inventory.INVENTORY_SIZE - ItemTuning.PACK_AMMO;

    /**
     * The row Swap Space adds, after everything Minecraft has ({@code InventoryMixin}). Only for what works by being carried, so whoever
     * looks for weapons, ammo or supplies need not know of it. Whoever looks for passives goes through {@code getContainerSize}.
     */
    public static final int ROW_FROM = Inventory.SLOT_OFFHAND + 1, ROW = Inventory.getSelectionSize();

    public static boolean isRow(int slot) {
        return slot >= ROW_FROM && slot < ROW_FROM + ROW;
    }

    /** Both sides. */
    public static boolean rowOpen(Inventory inventory) {
        return apply(inventory.player) && inventory.countItem(ItemModule.item(Passive.SWAP_SPACE)) > 0;
    }

    public static boolean isForAmmo(int slot) {
        return slot >= AMMO_FROM && slot < Inventory.INVENTORY_SIZE;
    }

    /** Whether the rule holds for this player where they are. Both sides. */
    public static boolean apply(Player player) {
        return CombatZones.isCombatZone(player);
    }

    /** @param slot as {@link Inventory} counts: hotbar 0 to 8, pack 9 to 35, armour 36 to 39 (not shown), offhand 40, the added row 41 to 49 */
    public static boolean mayGo(Player player, int slot, ItemStack stack) {
        return stack.isEmpty() || !apply(player) || fits(player.getInventory(), slot, stack);
    }

    /**
     * A branch's wool. It is carried in the off hand and nowhere else, and nothing else goes there (<b>Decided</b>, james, 2026-12-29),
     * so a wool never needs room in the pack.
     */
    public static boolean isWool(ItemStack stack) {
        return stack.is(ItemTags.WOOL);
    }

    /**
     * Whether no click, key or drag may take what is in the slot: the off hand, which only the game fills (a wool taken, {@code Run.handOver})
     * and empties (the monument). No screen shows it (<b>Decided</b>, james, 2026-12-30).
     */
    public static boolean isLocked(Player player, int slot) {
        // Nor what a Free Trial lends, which stays in the hand's row.
        return apply(player) && (slot == Inventory.SLOT_OFFHAND || com.killclaude.utility.freetrial.Loans.isLoan(player.getInventory().getItem(slot)));
    }

    private static boolean fits(Inventory inventory, int slot, ItemStack stack) {
        if (slot == Inventory.SLOT_OFFHAND || isWool(stack)) return slot == Inventory.SLOT_OFFHAND && isWool(stack);
        if (isHand(slot)) return ItemKind.of(stack).inHand;
        if (com.killclaude.utility.freetrial.Loans.isLoan(stack)) return false;
        if (isRow(slot)) return ItemKind.of(stack) == ItemKind.PASSIVE && rowOpen(inventory);
        return isForAmmo(slot) ? ItemKind.of(stack) == ItemKind.AMMO : ItemKind.of(stack).inPack;
    }

    private static boolean isHand(int slot) {
        return Inventory.isHotbarSlot(slot);
    }

    /** The first empty slot the item may go to: ammo in its own slots first, passives in the added row, what is used from the hand on the hotbar; -1 if there is none. Stands in for {@link Inventory#getFreeSlot}. */
    public static int freeSlot(Inventory inventory, ItemStack stack) {
        if (!apply(inventory.player)) return inventory.getFreeSlot();
        if (isWool(stack)) return inventory.offhand.getFirst().isEmpty() ? Inventory.SLOT_OFFHAND : -1;
        if (ItemKind.of(stack) == ItemKind.PASSIVE && rowOpen(inventory)) {
            for (int i = ROW_FROM; i < ROW_FROM + ROW; i++) if (inventory.getItem(i).isEmpty()) return i;
        }
        int size = inventory.items.size(), from = ItemKind.of(stack) == ItemKind.AMMO ? AMMO_FROM : 0;
        for (int n = 0; n < size; n++) {
            int i = (from + n) % size;
            if (inventory.items.get(i).isEmpty() && fits(inventory, i, stack)) return i;
        }
        return -1;
    }

    /** Whether at least one of the stack can come in. */
    public static boolean hasRoom(Inventory inventory, ItemStack stack) {
        return inventory.getSlotWithRemainingSpace(stack) >= 0 || freeSlot(inventory, stack) >= 0;
    }

    /**
     * Moves what lies in a slot it may not be in to one where it may, if need be by changing places. With no such slot it
     * stays where it is: nothing is ever dropped or lost. Armour from before it left the game (§2.9) becomes a Checksum Ring a piece.
     */
    public static void tidy(ServerPlayer player) {
        if (!apply(player)) return;
        Inventory inventory = player.getInventory();
        int rings = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (!(inventory.getItem(i).getItem() instanceof ArmorItem)) continue;
            rings += inventory.getItem(i).getCount();
            inventory.setItem(i, ItemStack.EMPTY);
        }
        if (rings > 0) inventory.placeItemBackInInventory(new ItemStack(ItemModule.item(Passive.CHECKSUM_RING), rings));
        for (int i = 0; i < Inventory.getSelectionSize(); i++) tidy(inventory, i);
        tidy(inventory, Inventory.SLOT_OFFHAND);
        for (int i = Inventory.getSelectionSize(); i < Inventory.INVENTORY_SIZE; i++) tidy(inventory, i);
        // Swap Space is gone: what was in its row comes back as far as there is room.
        for (int i = ROW_FROM; i < ROW_FROM + ROW; i++) tidy(inventory, i);
    }

    private static void tidy(Inventory inventory, int slot) {
        ItemStack stack = inventory.getItem(slot);
        if (stack.isEmpty() || fits(inventory, slot, stack)) return;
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
        for (int i = 0; to < 0 && i < inventory.items.size(); i++) if (fits(inventory, i, stack) && fits(inventory, slot, inventory.getItem(i))) to = i;
        if (to < 0) return;
        ItemStack back = inventory.getItem(to);
        inventory.setItem(to, stack);
        inventory.setItem(slot, back);
    }
}
