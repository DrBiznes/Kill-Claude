package com.killclaude.mixin.client;

import com.killclaude.client.sky.Skies;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * In our dimensions the game's weather only makes things fall (docs/SKIES.md §1a). It doesn't dim the day or turn the sky and clouds gray: each world has
 * its light set by hand, and a world where it always snows would lose a third of it.
 */
@Mixin(ClientLevel.class)
public abstract class WeatherLightMixin {
    @WrapOperation(method = {"getSkyDarken", "getSkyColor", "getCloudColor"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F"))
    private float killclaude$rain(ClientLevel level, float partialTick, Operation<Float> real) {
        return Skies.seen(level, real.call(level, partialTick));
    }

    @WrapOperation(method = {"getSkyDarken", "getSkyColor", "getCloudColor"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getThunderLevel(F)F"))
    private float killclaude$thunder(ClientLevel level, float partialTick, Operation<Float> real) {
        return Skies.seen(level, real.call(level, partialTick));
    }
}
