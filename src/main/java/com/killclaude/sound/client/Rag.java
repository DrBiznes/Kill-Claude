package com.killclaude.sound.client;

import com.killclaude.KcIds;
import com.killclaude.sound.Tracks;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/**
 * The shooting gallery's rag (docs/SOUND.md §3e): a saloon piano that wants tuning, a banjo, and a left hand that strides. We
 * ship no audio and Minecraft has no such song, so this one is ours, played note by note on the note block's instruments as
 * the victory piece is. Sixteen bars in C, twice: the second time the banjo has the tune.
 */
final class Rag {
    private Rag() {}

    /** Ticks a step takes: eight steps are a bar of two beats, at 100 beats a minute. */
    private static final int STEP = 3, BAR = 8;

    /** The tune, a bar a line, a step a word. */
    private static final String[] TUNE = {
            "c5 - e5 c5 - g4 a4 -",
            "c5 - e5 c5 - g4 e4 -",
            "b4 - d5 b4 - g4 a4 -",
            "b4 d5 f5 d5 b4 - g4 -",
            "d5 - f5 d5 - b4 g4 -",
            "f4 g4 b4 d5 f5 - d5 -",
            "e5 - c5 g4 e4 g4 c5 -",
            "e5 d5 c5 b4 a4 g4 f4 d4",
            "c5 - e5 c5 - g4 a4 -",
            "c5 - e5 c5 - a#4 g4 -",
            "a4 - c5 f5 - c5 a4 -",
            "a4 - c5 d#5 - c5 a4 -",
            "g4 c5 e5 g4 c5 e5 c5 -",
            "d5 - b4 - f4 g4 b4 d5",
            "c5 - e4 g4 c5 - g4 -",
            "c5 - g4 - c5 - - -"};
    /** The left hand, a bar a line: a low note, the chord, another low note, the chord. */
    private static final String[] CHORDS = {"C", "C", "G7", "G7", "G7", "G7", "C", "G7", "C", "C7", "F", "F#o", "C/G", "G7", "C", "C"};
    private static final Map<String, String[]> HAND = Map.of(
            "C", new String[] {"c2", "g3 c4 e4", "g2", "g3 c4 e4"},
            "G7", new String[] {"g2", "b3 d4 f4", "d2", "b3 d4 f4"},
            "C7", new String[] {"c2", "a#3 c4 e4", "g2", "a#3 c4 e4"},
            "F", new String[] {"f2", "a3 c4 f4", "c3", "a3 c4 f4"},
            "F#o", new String[] {"f#2", "a3 c4 d#4", "a2", "a3 c4 d#4"},
            "C/G", new String[] {"g2", "g3 c4 e4", "e2", "g3 c4 e4"});
    private static final String NAMES = "c c#d d#e f f#g g#a a#b ";

    /** How long it is once through, both times, in ticks. */
    static final int LENGTH = TUNE.length * BAR * STEP * 2;

    private static int ticks = -1;

    static boolean is(String track) {
        return Tracks.GALLERY_RAG.equals(track);
    }

    static boolean on() {
        return ticks >= 0;
    }

    static void stop() {
        ticks = -1;
    }

    /**
     * @param wanted whether it should sound now
     * @param loop   whether it begins again at its end
     * @return true when it has just ended by itself
     */
    static boolean tick(boolean wanted, boolean loop, float loud) {
        if (!wanted) {
            stop();
            return false;
        }
        ticks++;
        if (ticks >= LENGTH) {
            if (!loop) {
                stop();
                return true;
            }
            ticks = 0;
        }
        if (ticks % STEP != 0 || loud <= 0) return false;
        int step = ticks / STEP, bar = step / BAR % TUNE.length, at = step % BAR;
        boolean again = step / BAR >= TUNE.length;
        String note = TUNE[bar].split(" ")[at];
        if (!note.equals("-")) {
            int tone = tone(note) - 66;
            // Two strings to a key, and one of them flat: that is the saloon.
            play("rag.piano", (again ? 0.3f : 0.5f) * loud, tone, 1);
            play("victory.harp", (again ? 0.2f : 0.34f) * loud, tone, 1.012f);
            play("rag.banjo", (again ? 0.55f : 0.22f) * loud, tone, 1);
        }
        if (at % 2 == 0) {
            String hand = HAND.get(CHORDS[bar])[at / 2];
            if (at % 4 == 0) play("pulse.bass", 0.55f * loud, tone(hand) - 42, 1);
            else for (String each : hand.split(" ")) play("victory.harp", 0.2f * loud, tone(each) - 66, 0.994f);
        }
        // A brush on the off beat, and from the second time round a tap on every step.
        if (at % 4 == 2) play("pulse.hat", 0.16f * loud, 0, 1);
        else if (again && at % 2 == 1) play("pulse.hat", 0.07f * loud, 5, 1);
        return false;
    }

    /** A note's number as a keyboard counts them: c4 is 60. */
    private static int tone(String note) {
        int octave = note.charAt(note.length() - 1) - '0';
        String name = note.substring(0, note.length() - 1);
        return NAMES.indexOf(name.length() == 1 ? name + " " : name) / 2 + 12 * (octave + 1);
    }

    private static void play(String id, float volume, int tone, float off) {
        float pitch = (float) Math.pow(2, tone / 12.0) * off;
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(KcIds.id(id), SoundSource.MUSIC, volume, pitch, SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0, 0, 0, true));
    }
}
