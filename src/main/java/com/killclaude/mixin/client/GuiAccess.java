package com.killclaude.mixin.client;

import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Whether a short message stands above the hotbar right now. */
@Mixin(Gui.class)
public interface GuiAccess {
    @Accessor("overlayMessageTime")
    int killclaude$messageTime();
}
