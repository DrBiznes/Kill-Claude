package com.killclaude.sound.client;

import com.killclaude.KcIds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/**
 * The victory piece for a wool on the monument (docs/SOUND.md §3b), five seconds of our own on the note block's instruments. It runs in
 * step with {@code PlaceShow}: a run-up while the wool flies, the first chord as it lands, and the show's four bells answer in the same key.
 */
final class Victory {
    private Victory() {}

    /** Ticks a step takes, and the first of them. The wool lands on step {@value #LANDS}. */
    private static final int STEP = 3, FIRST = 1, LANDS = 5;
    /** Until the last chord has faded, and nothing else may begin. */
    private static final int LENGTH = 120;

    /** One note: when, and how many half tones above the key. */
    private record Note(String voice, float volume, int step, int... tones) {}

    private static final Note[] NOTES = {
            // The run-up.
            lead(1, -5), lead(2, 0), lead(3, 4), lead(4, 5), new Note("snare", 0.12f, 1, 0), new Note("snare", 0.16f, 2, 0), new Note("snare", 0.2f, 3, 0), new Note("snare", 0.26f, 4, 0),
            // It lands. The show's bells take steps 9 to 15.
            lead(LANDS, 7), lead(8, 7), lead(9, 12), lead(13, 7), lead(15, 9),
            chord(LANDS, 0, 4, 7), chord(9, 0, 4, 7), chord(13, 0, 4, 7), low(LANDS, 0), low(9, 0), low(12, -5), low(13, 0),
            // Up over two chords from outside the key, and home.
            lead(17, 12), lead(19, 12), lead(20, 12), chord(17, -4, 0, 3), low(17, -4), low(20, -4),
            lead(21, 14), lead(23, 12), lead(24, 14), chord(21, -2, 2, 5), low(21, -2), low(24, -2),
            lead(25, 16), chord(25, 0, 4, 7, 12), low(25, 0),
            new Note("bell", 0.5f, 25, 0), new Note("bell", 0.45f, 26, 4), new Note("bell", 0.4f, 27, 7), new Note("bell", 0.4f, 28, 12), new Note("bell", 0.3f, 30, 16),
            drum(LANDS), drum(9), drum(13), drum(17), drum(20), drum(21), drum(25),
            new Note("snare", 0.3f, 11, 0), new Note("snare", 0.3f, 15, 0), new Note("snare", 0.3f, 19, 0), new Note("snare", 0.22f, 22, 0), new Note("snare", 0.28f, 23, 0), new Note("snare", 0.34f, 24, 0)};

    private static Note lead(int step, int tone) {
        return new Note("lead", 0.7f, step, tone);
    }

    private static Note chord(int step, int... tones) {
        return new Note("chord", 0.4f, step, tones);
    }

    private static Note low(int step, int tone) {
        return new Note("low", 0.7f, step, tone);
    }

    private static Note drum(int step) {
        return new Note("drum", 0.6f, step, 0);
    }

    private static int ticks = -1, key;

    static void start(int count) {
        ticks = 0;
        // As PlaceShow's bells.
        key = count - 6;
    }

    static void stop() {
        ticks = -1;
    }

    static boolean on() {
        return ticks >= 0;
    }

    static void tick() {
        if (ticks < 0) return;
        for (Note note : NOTES) {
            if (FIRST + note.step() * STEP != ticks) continue;
            for (int tone : note.tones()) play(note, tone);
        }
        if (++ticks > LENGTH) stop();
    }

    private static void play(Note note, int tone) {
        switch (note.voice()) {
            case "drum", "snare" -> sound("pulse." + note.voice(), note.volume(), 1);
            // The melody on wood and strings, and the same an octave lower.
            case "lead" -> {
                sound("victory.lead", note.volume(), pitch(tone));
                sound("victory.harp", note.volume() * 0.7f, pitch(tone));
                sound("victory.guitar", note.volume() * 0.6f, pitch(tone));
            }
            case "chord" -> sound("victory.harp", note.volume(), pitch(tone));
            case "low" -> sound("pulse.bass", note.volume(), pitch(tone));
            default -> sound("victory.bell", note.volume(), pitch(tone));
        }
    }

    private static float pitch(int tone) {
        return (float) Math.pow(2, (key + tone) / 12.0);
    }

    private static void sound(String id, float volume, float pitch) {
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(KcIds.id(id), SoundSource.MUSIC, volume, pitch, SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
    }
}
