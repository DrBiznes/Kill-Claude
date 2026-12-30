package com.killclaude.mixin.client;

import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.server.level.progress.StoringChunkProgressListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** What our own screen ({@code client/loading/Loading}) takes over from Minecraft's world loading screen, which still reads it out. */
@Mixin(LevelLoadingScreen.class)
public interface LevelLoadingAccess {
    @Accessor("progressListener")
    StoringChunkProgressListener killclaude$progress();
}
