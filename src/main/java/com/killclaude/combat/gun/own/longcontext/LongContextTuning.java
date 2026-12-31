package com.killclaude.combat.gun.own.longcontext;

/** The numbers of Long Context. What they may add up to is in docs/m1b/gun_rework.md §5. */
public final class LongContextTuning {
    private LongContextTuning() {}

    public static final int MAGAZINE = 1;
    /** One for its trick and one for each of Iron's Arms' modifiers it is built with. */
    public static final int SLOTS = 2;
    public static final int RELOAD_TICKS = 60;
    /** Before its modifiers and {@code power()}. */
    public static final double DAMAGE = 18.0;
    /** Degrees. */
    public static final double SPREAD = 0.5;
    public static final double BLOWBACK = 0;
    /** Ticks between two shots. */
    public static final int FIRE_DELAY = 1;

    /** Damage and reload speed over the plain Musket, and damage added per enemy already hit, up to the maximum. */
    public static final double LINE_DAMAGE = 2.5;
    public static final double LINE_RELOAD = 1.6;
    public static final double LINE_PER_ENEMY = 0.4;
    public static final double LINE_MAX = 2.0;

    /** The lance: blocks a tick, how long it may fly, half its width. */
    public static final double LANCE_SPEED = 5;
    public static final int LANCE_LIFE = 25;
    public static final double LANCE_HALF = 0.3;
    /** Ticks an enemy it went through is seen through walls. */
    public static final int SEEN = 60;

    /** The giant scroll: every so many shots, ticks after the lance, blocks a tick, how many ticks, half its width, how high it hits. */
    public static final int SCROLL_EVERY = 4;
    public static final int SCROLL_WAIT = 4;
    public static final double SCROLL_STEP = 1.5;
    public static final int SCROLL_STEPS = 20;
    public static final double SCROLL_HALF = 1.25;
    public static final double SCROLL_HIGH = 2.6;
    /** What it does, in shots. */
    public static final double SCROLL_PART = 1.5;
    public static final double SCROLL_PUSH = 0.7;
    /** Ticks until somebody it killed is rolled up and sealed. */
    public static final int FILE_TICKS = 8;
    /** What was 1.9 pays for the scroll: four shots and one and a half in place of four. */
    public static final double POWER = 1.9 * SCROLL_EVERY / (SCROLL_EVERY + SCROLL_PART);
}
