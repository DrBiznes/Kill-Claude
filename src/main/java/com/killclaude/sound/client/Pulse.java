package com.killclaude.sound.client;

import com.killclaude.KcIds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/** The beat under a small fight (docs/SOUND.md §3): no song, only a few of the note block's drums, more of them the harder it gets. */
final class Pulse {
    private Pulse() {}

    /** Ticks a step takes: 16 of them are two bars at 120. */
    private static final int STEP = 5;

    private enum Voice {
        DRUM("drum", 0.55f, 0.8f), BASS("bass", 0.5f, 0.6f), HAT("hat", 0.22f, 1.3f), SNARE("snare", 0.3f, 0.9f);

        final String id;
        final float volume, pitch;

        Voice(String id, float volume, float pitch) {
            this.id = id;
            this.volume = volume;
            this.pitch = pitch;
        }
    }

    /** By level, then by {@link Voice}. An x sounds, a digit too and lifts the note by so many half tones. */
    private static final String[][] LEVELS = {
            {"x.......x.......", "................", "................", "................"},
            {"x.......x.......", "0.....0.........", "................", "................"},
            {"x...x...x...x...", "0.....0...3.....", "..x...x...x...x.", "................"},
            {"x...x...x...x...", "0..0..0...3..5..", "..x...x...x...x.", "....x.......x..."},
            {"x.x.x...x.x.x...", "0.00..0.3.33..5.", "x.x.x.x.x.x.x.x.", "....x..x....x.xx"}};

    private static int ticks = -1, level;

    static void stop() {
        ticks = -1;
    }

    /** @param wants 0 to 4, or -1 for none: then it stops on the spot */
    static void tick(int wants) {
        if (wants < 0) {
            stop();
            return;
        }
        ticks++;
        if (ticks % STEP != 0) return;
        int at = ticks / STEP % 16;
        // It gets denser from the next half bar on, not in the middle of a beat.
        if (ticks == 0 || at % 4 == 0) level = Math.min(wants, LEVELS.length - 1);
        for (Voice voice : Voice.values()) {
            char c = LEVELS[level][voice.ordinal()].charAt(at);
            if (c == '.') continue;
            float lift = c == 'x' ? 1 : (float) Math.pow(2, (c - '0') / 12.0);
            Minecraft.getInstance().getSoundManager().play(new Beat(voice, lift));
        }
    }

    /** Counts as music for the slider, but not as a song. */
    static final class Beat extends SimpleSoundInstance {
        private Beat(Voice voice, float lift) {
            super(KcIds.id("pulse." + voice.id), SoundSource.MUSIC, voice.volume, voice.pitch * lift, SoundInstance.createUnseededRandom(), false, 0, Attenuation.NONE, 0, 0, 0, true);
        }
    }
}
