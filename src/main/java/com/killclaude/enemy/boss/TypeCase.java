package com.killclaude.enemy.boss;

import java.util.List;
import java.util.Map;

/**
 * The Ghostwriter's drawers of type: capital letters four by four, and the words it sets them from. A letter is sixteen bits, the
 * bit {@code x + 4 * z} set where the face of the type stands. Print is a picture here: nobody has to read it.
 */
final class TypeCase {
    private TypeCase() {}

    static final int SIZE = 4;
    /** Every place of the block is face. For a letter the case doesn't hold. */
    static final int FULL = 0xFFFF;

    /** What it is set to, over and over, and what it printed before somebody locked it. */
    static final List<String> WORDS = List.of("THEEND", "ONCE", "HUSH", "SLEEP", "MOON", "STORY", "DREAM", "NIGHT", "YAWN");

    private static final Map<Character, Integer> FACES = Map.ofEntries(
            face('A', ".##.", "#..#", "####", "#..#"),
            face('C', ".###", "#...", "#...", ".###"),
            face('D', "###.", "#..#", "#..#", "###."),
            face('E', "####", "##..", "#...", "####"),
            face('G', ".###", "#...", "#.##", ".###"),
            face('H', "#..#", "####", "#..#", "#..#"),
            face('I', "####", ".##.", ".##.", "####"),
            face('L', "#...", "#...", "#...", "####"),
            face('M', "#..#", "####", "####", "#..#"),
            face('N', "#..#", "##.#", "#.##", "#..#"),
            face('O', ".##.", "#..#", "#..#", ".##."),
            face('P', "###.", "#..#", "###.", "#..."),
            face('R', "###.", "#..#", "###.", "#..#"),
            face('S', ".###", "##..", "..##", "###."),
            face('T', "####", ".##.", ".##.", ".##."),
            face('U', "#..#", "#..#", "#..#", ".##."),
            face('W', "#..#", "####", "####", ".##."),
            face('Y', "#..#", ".##.", ".##.", ".##."));

    private static Map.Entry<Character, Integer> face(char letter, String... rows) {
        int bits = 0;
        for (int z = 0; z < SIZE; z++) for (int x = 0; x < SIZE; x++) if (rows[z].charAt(x) == '#') bits |= 1 << x + SIZE * z;
        return Map.entry(letter, bits);
    }

    static int face(char letter) {
        return FACES.getOrDefault(letter, FULL);
    }

    static boolean has(int face, int x, int z) {
        return (face >> x + SIZE * z & 1) != 0;
    }

    /** The same face seen in a mirror that stands along z, or along x. */
    static int mirrored(int face, boolean overX) {
        int out = 0;
        for (int z = 0; z < SIZE; z++) for (int x = 0; x < SIZE; x++) {
            if (has(face, x, z)) out |= 1 << (overX ? SIZE - 1 - x : x) + SIZE * (overX ? z : SIZE - 1 - z);
        }
        return out;
    }
}
