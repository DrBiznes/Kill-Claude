package com.killclaude.mixin;

import com.killclaude.items.ItemKind;
import com.killclaude.items.PackRules;
import com.killclaude.items.RowSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The slots of the row Swap Space opens ({@link PackRules}), after all of Minecraft's. */
@Mixin(InventoryMenu.class)
public abstract class InventoryMenuMixin extends AbstractContainerMenu {
    private InventoryMenuMixin(@Nullable MenuType<?> type, int id) {
        super(type, id);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void killclaude$addRow(Inventory inventory, boolean active, Player owner, CallbackInfo ci) {
        for (int i = 0; i < PackRules.ROW; i++) addSlot(new RowSlot(inventory, i));
    }

    /** Shift-click takes a passive from the pack to the row. Back again Minecraft does by itself. */
    @Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
    private void killclaude$toRow(Player player, int index, CallbackInfoReturnable<ItemStack> cir) {
        if (index < InventoryMenu.INV_SLOT_START || index >= InventoryMenu.INV_SLOT_END) return;
        Slot slot = slots.get(index);
        if (ItemKind.of(slot.getItem()) != ItemKind.PASSIVE || !PackRules.rowOpen(player.getInventory())) return;
        int from = slots.size() - PackRules.ROW;
        if (!moveItemStackTo(slot.getItem(), from, slots.size(), false)) return;
        if (slot.getItem().isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        cir.setReturnValue(ItemStack.EMPTY);
    }
}
