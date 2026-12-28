package com.killclaude.mixin.client;

import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** You can sprint however hungry you are (docs/COMBAT_AND_ITEMS.md §2.9). Only the client asks; the server believes it. */
@Mixin(LocalPlayer.class)
public abstract class HungrySprintMixin {
    @Inject(method = "hasEnoughFoodToStartSprinting", at = @At("HEAD"), cancellable = true)
    private void killclaude$sprintHungry(CallbackInfoReturnable<Boolean> cir) {
        cir.setReturnValue(true);
    }
}
