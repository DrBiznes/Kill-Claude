package com.killclaude.mixin.client;

import net.minecraft.client.gui.screens.ProgressScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What our own screen ({@code client/loading/Loading}) takes over from the screen Minecraft shows while it leaves a world. */
@Mixin(ProgressScreen.class)
public interface ProgressAccess {
    @Accessor("clearScreenAfterStop")
    boolean killclaude$clearsAfterStop();
}
