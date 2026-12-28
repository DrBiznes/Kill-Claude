package com.killclaude.mixin;

import com.google.common.collect.ImmutableList;
import com.killclaude.items.PackRules;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * An item that comes in goes to a slot of its kind ({@link PackRules}): the three places that look for an empty one. And the row
 * Swap Space opens: one more compartment behind the offhand, so that no slot Minecraft or another mod knows changes its number.
 */
@Mixin(Inventory.class)
public abstract class InventoryMixin {
    /** Where the row starts in saved data. Minecraft uses 0, 100 and 150, and passes over what it doesn't know. */
    @Unique
    private static final int KILLCLAUDE$SAVED_FROM = 200;

    @Shadow
    @Final
    @Mutable
    private List<NonNullList<ItemStack>> compartments;

    @Shadow
    @Final
    public Player player;

    @Shadow
    protected abstract boolean hasRemainingSpaceForItem(ItemStack destination, ItemStack origin);

    @Unique
    private NonNullList<ItemStack> killclaude$row;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void killclaude$addRow(Player player, CallbackInfo ci) {
        killclaude$row = NonNullList.withSize(PackRules.ROW, ItemStack.EMPTY);
        compartments = ImmutableList.<NonNullList<ItemStack>>builder().addAll(compartments).add(killclaude$row).build();
    }

    @Inject(method = "getContainerSize", at = @At("RETURN"), cancellable = true)
    private void killclaude$countRow(CallbackInfoReturnable<Integer> cir) {
        cir.setReturnValue(cir.getReturnValue() + PackRules.ROW);
    }

    @Inject(method = "isEmpty", at = @At("RETURN"), cancellable = true)
    private void killclaude$rowEmpty(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValue() && !killclaude$row.stream().allMatch(ItemStack::isEmpty)) cir.setReturnValue(false);
    }

    @Inject(method = "getSlotWithRemainingSpace", at = @At("RETURN"), cancellable = true)
    private void killclaude$stackInRow(ItemStack stack, CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValue() != -1 || !PackRules.rowOpen((Inventory) (Object) this)) return;
        for (int i = 0; i < PackRules.ROW; i++) {
            if (!hasRemainingSpaceForItem(killclaude$row.get(i), stack)) continue;
            cir.setReturnValue(PackRules.ROW_FROM + i);
            return;
        }
    }

    @Inject(method = "save", at = @At("RETURN"))
    private void killclaude$saveRow(ListTag list, CallbackInfoReturnable<ListTag> cir) {
        for (int i = 0; i < PackRules.ROW; i++) {
            if (killclaude$row.get(i).isEmpty()) continue;
            CompoundTag tag = new CompoundTag();
            tag.putByte("Slot", (byte) (KILLCLAUDE$SAVED_FROM + i));
            list.add(killclaude$row.get(i).save(player.registryAccess(), tag));
        }
    }

    @Inject(method = "load", at = @At("TAIL"))
    private void killclaude$loadRow(ListTag list, CallbackInfo ci) {
        killclaude$row.clear();
        for (int i = 0; i < list.size(); i++) {
            int slot = (list.getCompound(i).getByte("Slot") & 255) - KILLCLAUDE$SAVED_FROM;
            if (slot >= 0 && slot < PackRules.ROW) killclaude$row.set(slot, ItemStack.parse(player.registryAccess(), list.getCompound(i)).orElse(ItemStack.EMPTY));
        }
    }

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
