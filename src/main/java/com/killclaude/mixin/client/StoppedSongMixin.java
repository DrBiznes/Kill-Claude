package com.killclaude.mixin.client;

import com.killclaude.sound.client.OneSong;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells {@link OneSong} which songs must not start any more. */
@Mixin(SoundEngine.class)
public abstract class StoppedSongMixin {
    @Inject(method = "stop(Lnet/minecraft/client/resources/sounds/SoundInstance;)V", at = @At("HEAD"))
    private void killclaude$stopped(SoundInstance sound, CallbackInfo ci) {
        OneSong.stopped(sound);
    }
}
