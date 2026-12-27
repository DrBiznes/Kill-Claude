package com.killclaude.mixin.client;

import com.killclaude.client.hud.Ui;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Puts the short messages above the hotbar in our box. */
@Mixin(Gui.class)
public abstract class ActionLineMixin {
    @Redirect(method = "renderOverlayMessage", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;drawStringWithBackdrop(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIII)I"))
    private int killclaude$box(GuiGraphics g, Font font, Component text, int x, int y, int width, int colour) {
        // The box doesn't fade, so it leaves a little before the last faint letters would.
        if ((colour >>> 24) < 90) return x;
        Ui.panel(g, x - 7, y - 5, width + 13, 17, Ui.EDGE);
        return g.drawString(font, text, x, y, colour, false);
    }
}
