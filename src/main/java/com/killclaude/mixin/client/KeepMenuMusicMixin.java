package com.killclaude.mixin.client;

import com.killclaude.sound.client.MenuMusic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The menu's song keeps playing while the lobby loads (docs/HUD_AND_UI.md §6). */
@Mixin(Minecraft.class)
public abstract class KeepMenuMusicMixin {
    @Redirect(method = "updateScreenAndTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/SoundManager;stop()V"))
    private void killclaude$keepMenuMusic(SoundManager sounds) {
        MenuMusic.stopTheRest(sounds);
    }
}
