package com.killclaude.mixin.client;

import com.killclaude.sound.client.MenuMusic;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.sounds.MusicManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Changing dimension stops the music, and arriving in the lobby is a change of dimension (docs/HUD_AND_UI.md §6). */
@Mixin(ClientPacketListener.class)
public abstract class KeepMenuMusicOnMoveMixin {
    @Redirect(method = "handleRespawn", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/sounds/MusicManager;stopPlaying()V"))
    private void killclaude$keepMenuMusic(MusicManager music) {
        // MenuMusic itself ends the song wherever it does not belong.
        if (MenuMusic.track() == null) music.stopPlaying();
    }
}
