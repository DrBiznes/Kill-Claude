package com.killclaude.ai.model;

/**
 * Whether real money may be spent in this world. In the playground nobody asks a real model until the host switches it on at the
 * CLAUDE board, and every visit starts switched off (james, 2026-12-27). {@link Money} looks here before every call, so no new
 * button, room or chat can forget to.
 */
public final class Paid {
    private Paid() {}

    private static volatile boolean playground, on;

    /** A world opens or closes. */
    public static void world(boolean isPlayground) {
        on = false;
        playground = isPlayground;
    }

    /** Somebody comes to the playground from another world of ours. */
    public static void inPlayground() {
        playground = true;
    }

    public static void allow(boolean allowed) {
        on = allowed;
    }

    public static boolean allowed() {
        return !playground || on;
    }
}
