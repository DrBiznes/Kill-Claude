package com.killclaude.mixin.client.map;

import dev.diorama.WorldKey;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Nothing of the map is saved: the run dimension is the same place every run, and each run starts unseen. */
@Mixin(value = WorldKey.class, remap = false)
public abstract class WorldKeyMixin {
    @Inject(method = "current(Lnet/minecraft/client/multiplayer/ClientLevel;)Ljava/lang/String;", at = @At("HEAD"), cancellable = true)
    private static void killclaude$unsaved(ClientLevel level, CallbackInfoReturnable<String> cir) {
        cir.setReturnValue(null);
    }
}
