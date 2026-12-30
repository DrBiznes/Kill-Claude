package com.killclaude.mixin;

import com.killclaude.items.PackRules;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Clicking, dragging and shift-clicking keep to {@link PackRules}, in every screen that shows the player's inventory. */
@Mixin(Slot.class)
public abstract class SlotMixin {
    @Shadow
    @Final
    public Container container;

    @Shadow
    @Final
    private int slot;

    @Inject(method = "mayPlace", at = @At("HEAD"), cancellable = true)
    private void killclaude$kindFits(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (container instanceof Inventory inventory && !PackRules.mayGo(inventory.player, slot, stack)) cir.setReturnValue(false);
    }

    /** The off hand is the game's to fill and empty. */
    @Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
    private void killclaude$handStays(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (container instanceof Inventory inventory && PackRules.isLocked(inventory.player, slot)) cir.setReturnValue(false);
    }
}
