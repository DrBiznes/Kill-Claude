package com.killclaude.world.shop;

/** What a shopkeeper's body is doing on top of standing there. */
public enum Mood {
    NONE(0), WAVE(32), CHEER(30), SHRUG(34), POINT(36), FLINCH(26);

    /** How long it lasts, in ticks. */
    public final int ticks;

    Mood(int ticks) {
        this.ticks = ticks;
    }
}
