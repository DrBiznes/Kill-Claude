package com.killclaude.sound.client;

import com.mojang.blaze3d.audio.Channel;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import net.neoforged.neoforge.client.event.sound.PlayStreamingSourceEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.jetbrains.annotations.Nullable;

/**
 * Never two songs at once, ours or Minecraft's (docs/HUD_AND_UI.md §6). A song is read from disk before it sounds. Told to stop
 * in that moment, Minecraft forgets it, but it starts all the same, and plays to its end over whatever comes next.
 */
public final class OneSong {
    private OneSong() {}

    /** Songs the game has stopped ({@code mixin/client/StoppedSongMixin}). */
    private static final Set<SoundInstance> STOPPED = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));
    /** Sound thread only. */
    private static final Set<Channel> SOUNDING = new HashSet<>();
    private static volatile @Nullable SoundInstance latest;

    static void init() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (PlaySoundEvent event) -> {
            if (isMusic(event.getSound())) latest = event.getSound();
        });
        // On the sound thread, right after the first note.
        NeoForge.EVENT_BUS.addListener((PlayStreamingSourceEvent event) -> {
            if (!isMusic(event.getSound())) return;
            Channel channel = event.getChannel();
            if (event.getSound() != latest || STOPPED.contains(event.getSound())) {
                channel.stop();
                return;
            }
            SOUNDING.remove(channel);
            SOUNDING.forEach(Channel::stop);
            SOUNDING.clear();
            SOUNDING.add(channel);
        });
    }

    public static void stopped(SoundInstance sound) {
        if (isMusic(sound)) STOPPED.add(sound);
    }

    private static boolean isMusic(@Nullable SoundInstance sound) {
        return sound != null && sound.getSource() == SoundSource.MUSIC && !(sound instanceof Pulse.Beat);
    }
}
