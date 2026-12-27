package com.killclaude.mixin.client;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The window is called Kill Claude (docs/HUD_AND_UI.md §6). */
@Mixin(Minecraft.class)
public abstract class WindowTitleMixin {
    @Inject(method = "createTitle", at = @At("HEAD"), cancellable = true)
    private void killclaude$title(CallbackInfoReturnable<String> cir) {
        cir.setReturnValue("Kill Claude");
    }
}
