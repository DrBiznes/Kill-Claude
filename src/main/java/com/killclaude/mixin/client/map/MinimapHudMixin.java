package com.killclaude.mixin.client.map;

import dev.diorama.MinimapHud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Diorama moves the effect icons out of the map's way. {@code HudClient.makeRoom} does that, for the difficulty box too. */
@Mixin(value = MinimapHud.class, remap = false)
public abstract class MinimapHudMixin {
    @Inject(method = "effectIconsStarting", at = @At("HEAD"), cancellable = true)
    private static void killclaude$weMoveThem(int width, int height, CallbackInfo ci) {
        ci.cancel();
    }
}
