package com.killclaude.mixin;

import com.killclaude.items.PackRules;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** An item that comes in goes to a slot of its kind ({@link PackRules}): the three places that look for an empty one. */
@Mixin(Inventory.class)
public abstract class InventoryMixin {
    private static final String FREE_SLOT = "Lnet/minecraft/world/entity/player/Inventory;getFreeSlot()I";

    @Redirect(method = "addResource(Lnet/minecraft/world/item/ItemStack;)I", at = @At(value = "INVOKE", target = FREE_SLOT))
    private int killclaude$forPickup(Inventory self, ItemStack stack) {
        return PackRules.freeSlot(self, stack);
    }

    @Redirect(method = "add(ILnet/minecraft/world/item/ItemStack;)Z", at = @At(value = "INVOKE", target = FREE_SLOT))
    private int killclaude$forDamaged(Inventory self, int slot, ItemStack stack) {
        return PackRules.freeSlot(self, stack);
    }

    @Redirect(method = "placeItemBackInInventory(Lnet/minecraft/world/item/ItemStack;Z)V", at = @At(value = "INVOKE", target = FREE_SLOT))
    private int killclaude$forGiven(Inventory self, ItemStack stack, boolean sendPacket) {
        return PackRules.freeSlot(self, stack);
    }
}
