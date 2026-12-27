package com.killclaude.mixin.client.map;

import com.killclaude.combat.CombatZones;
import dev.diorama.ServerRules;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No map outside our own dimensions, and no work for one. */
@Mixin(value = ServerRules.class, remap = false)
public abstract class ServerRulesMixin {
    @Inject(method = "mapOff", at = @At("HEAD"), cancellable = true)
    private static void killclaude$onlyOurs(String dimension, CallbackInfoReturnable<Boolean> cir) {
        if (!CombatZones.isCombatZone(ResourceLocation.parse(dimension))) cir.setReturnValue(true);
    }
}
