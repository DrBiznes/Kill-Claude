package com.killclaude.mixin;

import com.killclaude.KcIds;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * No dimension of ours has the weather of the save it is in (docs/SKIES.md §1a). The game would hand a rainy night in the overworld on to the hub and to
 * every run: wet light, snow that settles on a level, and lightning that sets it on fire. What a world's weather looks like is the client's own business.
 */
@Mixin(ServerLevel.class)
public abstract class CalmWeatherMixin {
    @Inject(method = "advanceWeatherCycle", at = @At("HEAD"), cancellable = true)
    private void killclaude$calm(CallbackInfo ci) {
        ServerLevel level = (ServerLevel) (Object) this;
        if (!KcIds.ours(level)) return;
        level.setRainLevel(0);
        level.setThunderLevel(0);
        ci.cancel();
    }
}
