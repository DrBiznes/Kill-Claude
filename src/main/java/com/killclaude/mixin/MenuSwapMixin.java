package com.killclaude.mixin;

import com.killclaude.items.PackRules;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The number keys and F over an item. Minecraft writes straight into the hotbar here, without asking the slot. */
@Mixin(AbstractContainerMenu.class)
public abstract class MenuSwapMixin {
    @Shadow
    @Final
    public NonNullList<Slot> slots;

    @Shadow
    private int quickcraftStatus;

    @Inject(method = "doClick", at = @At("HEAD"), cancellable = true)
    private void killclaude$kindFits(int slotId, int button, ClickType type, Player player, CallbackInfo ci) {
        // In the middle of a drag the click only ends the drag.
        if (type != ClickType.SWAP || quickcraftStatus != 0 || slotId < 0 || slotId >= slots.size()) return;
        if (!PackRules.mayGo(player, button, slots.get(slotId).getItem())) ci.cancel();
    }
}
