package com.killclaude.mixin.client;

import com.killclaude.client.loading.Startup;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Overlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Mojang's red loading screen, and NeoForge's in its place, never go up: ours does ({@code client/loading/Startup}). */
@Mixin(Minecraft.class)
public class StartupOverlayMixin {
    @ModifyVariable(method = "setOverlay", at = @At("HEAD"), argsOnly = true)
    private Overlay killclaude$ours(Overlay overlay) {
        return Startup.instead(overlay);
    }
}
