package com.killclaude.mixin.client;

import com.killclaude.client.sky.Skies;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** In our dimensions the game's weather doesn't gray the haze either ({@link WeatherLightMixin}): a storm's haze has the colour its world gives it. */
@Mixin(FogRenderer.class)
public abstract class WeatherHazeMixin {
    @WrapOperation(method = "setupColor", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getRainLevel(F)F"))
    private static float killclaude$rain(ClientLevel level, float partialTick, Operation<Float> real) {
        return Skies.seen(level, real.call(level, partialTick));
    }

    @WrapOperation(method = "setupColor", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientLevel;getThunderLevel(F)F"))
    private static float killclaude$thunder(ClientLevel level, float partialTick, Operation<Float> real) {
        return Skies.seen(level, real.call(level, partialTick));
    }
}
