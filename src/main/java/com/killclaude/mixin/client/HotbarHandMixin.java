package com.killclaude.mixin.client;

import com.killclaude.client.hud.KcInventoryScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The inventory shows no off hand, so the hotbar under it doesn't either: there it would look like a slot to click. */
@Mixin(Gui.class)
public abstract class HotbarHandMixin {
    @Redirect(method = "renderItemHotbar", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;getOffhandItem()Lnet/minecraft/world/item/ItemStack;"))
    private ItemStack killclaude$noHand(Player player) {
        return Minecraft.getInstance().screen instanceof KcInventoryScreen ? ItemStack.EMPTY : player.getOffhandItem();
    }
}
