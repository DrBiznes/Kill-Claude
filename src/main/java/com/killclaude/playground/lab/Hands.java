package com.killclaude.playground.lab;

import com.killclaude.combat.gun.GunKit;
import com.killclaude.combat.loot.WeaponLoot;
import com.killclaude.world.ArenaSession;
import java.util.List;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** Puts a weapon straight into a player's hand, ready to use. */
public final class Hands {
    private Hands() {}

    /** Into an empty hotbar slot, or in place of what they hold; if it is on the hotbar already, that one is taken up. */
    public static void give(ServerPlayer player, ItemStack stack) {
        if (stack.isEmpty()) return;
        Inventory inventory = player.getInventory();
        int slot = -1;
        for (int i = 0; i < Inventory.getSelectionSize() && slot < 0; i++) {
            if (inventory.getItem(i).is(stack.getItem()) && inventory.getItem(i).getHoverName().equals(stack.getHoverName())) slot = i;
        }
        if (slot < 0) {
            slot = inventory.getItem(inventory.selected).isEmpty() ? inventory.selected : inventory.getFreeSlot();
            if (slot < 0 || slot >= Inventory.getSelectionSize()) slot = inventory.selected;
        }
        inventory.setItem(slot, stack);
        inventory.selected = slot;
        player.connection.send(new ClientboundSetCarriedItemPacket(slot));
        if (GunKit.isGun(stack) && GunKit.rounds(player) < 64) ArenaSession.give(player, WeaponLoot.ammoFor(stack));
        player.inventoryMenu.broadcastChanges();
    }

    public static void giveAll(ServerPlayer player, List<ItemStack> stacks) {
        ArenaSession.give(player, stacks);
    }
}
