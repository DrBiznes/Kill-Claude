package com.killclaude.world.hub.gate.client;

import net.minecraft.util.Mth;

/**
 * What is inside the gate: three arms of light turning round a bright middle, in flat squares of a few colours. The portal in the world and
 * the picture over the screen are the same one, so going through looks like coming closer.
 */
final class Swirl {
    private Swirl() {}

    /** From the edge to the middle: the violet of every portal, and Claude's own light behind it. */
    private static final int[] COLOURS = {0x1A1024, 0x2F1A47, 0x553077, 0x8A4A86, 0xD97757, 0xF0A283, 0xFAF1E4};
    private static final int ARMS = 3;

    /**
     * @param x     from the middle, 1 at the side
     * @param y     from the middle, 1 at the top
     * @param time  in seconds
     * @param power 0 as it stands there, 1 when it is all light
     * @return rgb, one of a few colours
     */
    static int colour(double x, double y, int cell, double time, double power) {
        double r = Math.sqrt(x * x + y * y), turn = Math.atan2(y, x) * ARMS + 5.5 * Math.log(r + 0.12) + time * 2.4;
        double arms = Math.sin(turn), fine = Math.sin(turn * 2 + r * 9 - time * 1.7);
        double light = 0.66 - r * 0.58 + 0.22 * arms + 0.07 * fine + 0.05 * noise(cell, (int) (time * 5)) + power * 0.75;
        return COLOURS[Mth.clamp((int) (light * COLOURS.length), 0, COLOURS.length - 1)];
    }

    /** The colour of the rim while it opens or closes. */
    static int rim(int cell, double time) {
        return COLOURS[noise(cell, (int) (time * 9)) > 0.2 ? 6 : 4 + (cell & 1)];
    }

    /** -1 to 1, always the same for the same two numbers. */
    static double noise(int a, int b) {
        int h = a * 0x1F1F1F1F ^ b * 0x27D4EB2D;
        h = (h ^ h >>> 15) * 0x2C1B3C6D;
        h ^= h >>> 13;
        return (h & 0xFFFF) / 32767.5 - 1;
    }
}
