package com.killclaude.mixin.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Puts the world's light back after an item on display. A GeckoLib item (every gun) shown the way it looks in a menu
 * turns on the menu's light and leaves it on, so one gun on a shop stand made every chest and enemy drawn after it
 * dark on the sides that face south and east.
 */
@Mixin(targets = "net.minecraft.client.renderer.entity.DisplayRenderer$ItemDisplayRenderer")
public abstract class ItemDisplayLightMixin {
    @Inject(method = "renderInner(Lnet/minecraft/world/entity/Display$ItemDisplay;Lnet/minecraft/world/entity/Display$ItemDisplay$ItemRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;IF)V", at = @At("RETURN"))
    private void killclaude$worldLight(Display.ItemDisplay display, Display.ItemDisplay.ItemRenderState state, PoseStack pose,
                                       MultiBufferSource buffers, int light, float partialTick, CallbackInfo ci) {
        var level = Minecraft.getInstance().level;
        if (level != null && level.effects().constantAmbientLight()) Lighting.setupNetherLevel();
        else Lighting.setupLevel();
    }
}
