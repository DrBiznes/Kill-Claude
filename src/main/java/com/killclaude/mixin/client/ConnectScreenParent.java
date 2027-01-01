package com.killclaude.mixin.client;

import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Where a {@code ConnectScreen} goes back to. */
@Mixin(ConnectScreen.class)
public interface ConnectScreenParent {
    @Accessor("parent")
    Screen killclaude$parent();
}
