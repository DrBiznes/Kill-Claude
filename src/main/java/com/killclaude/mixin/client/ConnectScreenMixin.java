package com.killclaude.mixin.client;

import com.killclaude.client.loading.Loading;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Joining a friend: the inside of the gate with how far the connection is, and Cancel, where Minecraft has its panorama. The screen stays
 * Minecraft's own, because the connection reports to it; only what it draws is ours ({@code client/loading/Loading}).
 */
@Mixin(ConnectScreen.class)
public abstract class ConnectScreenMixin extends Screen {
    @Shadow
    private Component status;

    private ConnectScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void killclaude$light(GuiGraphics g, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        Loading.cover(g, font, status, height / 2 - 50);
        for (var child : children()) {
            if (child instanceof Renderable widget) widget.render(g, mouseX, mouseY, partialTick);
        }
        ci.cancel();
    }
}
