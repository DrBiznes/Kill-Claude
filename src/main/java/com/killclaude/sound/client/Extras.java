package com.killclaude.sound.client;

import com.killclaude.sound.Track;
import com.killclaude.sound.Tracks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import org.jetbrains.annotations.Nullable;

/**
 * Songs from a Minecraft newer than ours (docs/SOUND.md §3d). We ship no audio, so such a song is only there for somebody whose
 * resource packs bring its file. Minecraft drops a file it can't find from a sound when it loads, which is how this knows.
 */
public final class Extras {
    private Extras() {}

    /** Whether this computer can play it. */
    public static boolean has(Track track) {
        if (!track.extra()) return true;
        WeighedSoundEvents sound = Minecraft.getInstance().getSoundManager().getSoundEvent(track.sound());
        return sound != null && sound.getSound(SoundInstance.createUnseededRandom()) != SoundManager.EMPTY_SOUND;
    }

    /** The song itself, or the one that stands in for it here. */
    public static @Nullable Track real(@Nullable Track track) {
        for (int i = 0; track != null && !has(track) && i < 4; i++) track = Tracks.get(track.orElse());
        return track;
    }
}
