package com.killclaude.client.dev;

import com.killclaude.KillClaude;
import com.mojang.blaze3d.audio.Channel;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.neoforged.neoforge.client.event.sound.PlayStreamingSourceEvent;
import net.neoforged.neoforge.common.NeoForge;

/** For the robots: the songs that really sound, asked of the sound card's channels and not of the game's own books, which can miss one. */
final class MusicCheck {
    private MusicCheck() {}

    private static final Map<Channel, SoundInstance> CHANNELS = new ConcurrentHashMap<>();
    private static int most;

    static void init() {
        NeoForge.EVENT_BUS.addListener((PlayStreamingSourceEvent event) -> {
            if (event.getSound().getSource() != SoundSource.MUSIC && event.getSound().getSource() != SoundSource.RECORDS) return;
            CHANNELS.put(event.getChannel(), event.getSound());
            KillClaude.LOGGER.info("[music] starts: {}", event.getSound().getSound().getLocation());
        });
    }

    /** Names of the songs playing right now. */
    static List<String> playing() {
        CHANNELS.keySet().removeIf(Channel::stopped);
        List<String> songs = CHANNELS.entrySet().stream().filter(e -> e.getKey().playing())
                .map(e -> e.getValue().getSound().getLocation().getPath()).toList();
        most = Math.max(most, songs.size());
        return songs;
    }

    /** The most songs ever heard together. */
    static int most() {
        return most;
    }
}
