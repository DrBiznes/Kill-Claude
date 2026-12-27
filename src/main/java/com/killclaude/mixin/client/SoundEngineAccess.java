package com.killclaude.mixin.client;

import net.minecraft.client.sounds.SoundEngine;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** First half of the way from a song to its channel, so that it can be paused ({@code sound/client/GameMusic}). */
@Mixin(SoundManager.class)
public interface SoundEngineAccess {
    @Accessor("soundEngine")
    SoundEngine killclaude$engine();
}
