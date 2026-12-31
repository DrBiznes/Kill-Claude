package com.killclaude.combat.gun.own.edgecase;

/** The numbers of Edge Case. What they may add up to is in docs/m1b/gun_rework.md §5. */
public final class EdgeCaseTuning {
    private EdgeCaseTuning() {}

    public static final int MAGAZINE = 6;
    /** One for its trick and one for each of Iron's Arms' modifiers it is built with. */
    public static final int SLOTS = 2;
    public static final int RELOAD_TICKS = 40;
    /** Before its modifiers and {@code power()}. */
    public static final double DAMAGE = 10.0;
    /** Degrees. */
    public static final double SPREAD = 1.0;
    public static final double BLOWBACK = 0.125;
    /** Ticks between two shots. */
    public static final int FIRE_DELAY = 10;

    /** Damage added per bounce up to the maximum, how far a bounce looks for an enemy, and reload speed. */
    public static final double BANK_PER_BOUNCE = 0.5;
    public static final double BANK_MAX = 1.5;
    public static final double BANK_RANGE = 24;
    public static final double BANK_RELOAD = 1.5;

    /** The die: blocks a tick, how often walls send it back, how many enemies it hits in full, how long it may fly, and half its width. */
    public static final double DIE_SPEED = 3.5;
    public static final int DIE_BOUNCES = 6;
    public static final int DIE_STRIKES = 2;
    public static final int DIE_LIFE = 45;
    public static final double DIE_HALF = 0.25;
    /** Off an enemy it hops to one beside it. From then on it does this part of its damage, to so many. */
    public static final double HOP_RANGE = 9;
    public static final double HOP_PART = 0.15;
    public static final int DIE_HOPS = 2;

    /** The web: every so many shots, how long the last die has to add its lines, how long they take to snap shut. */
    public static final int WEB_EVERY = 6;
    public static final int WEB_WAIT = 9;
    public static final int WEB_SHUT = 5;
    /** How many lines it holds and for how long, and from how far off it catches. */
    public static final int WEB_LINES = 28;
    public static final int WEB_LIFE = 160;
    public static final double WEB_WIDE = 0.4;
    /** In shots: what everybody on a line takes, and what the one with the most lines takes instead. */
    public static final double WEB_EACH = 1;
    public static final double WEB_KNOT = 3;
    /** Blocks a tick towards its middle. */
    public static final double WEB_PULL = 0.55;
    /** Ticks until the case has shut on somebody it killed. */
    public static final int PACK_TICKS = 7;
    /** What was 2.2 pays for the web: six shots and three more in place of six. */
    public static final double POWER = 2.2 * WEB_EVERY / (WEB_EVERY + WEB_KNOT);
}
