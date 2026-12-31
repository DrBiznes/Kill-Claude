package com.killclaude.combat.spell;

/** Numbers more than one spell uses, and the scrolls'. A spell's own are in its file. Mirrored in docs/MAGIC.md. Ticks, blocks, HP. */
public final class SpellTuning {
    private SpellTuning() {}

    public static final double BOLT_SPEED = 1.1;
    /** The three wands in the pool fire faster than the old bolts. */
    public static final double WAND_BOLT_SPEED = 1.7;
    /** Ticks a bolt flies: 66 blocks, so a wand can answer anything that can see you (enemies notice at 48). */
    public static final int BOLT_LIFE = 60;
    public static final int WAND_BOLT_LIFE = 40;
    public static final double BOLT_HIT_INFLATE = 0.3;
    public static final double SPARK_SEEK_RANGE = 12;
    public static final int EMBER_BURN_TICKS = 3;
    public static final double EMBER_BURN_DAMAGE = 1;
    // The big spells on RMB. Each wand recharges its own, also while you hold something else.
    /** Something this healthy is a boss: it is slowed instead of frozen, and black holes don't drag it. */
    public static final double HEAVY_HP = 100;
    public static final double AIM_RANGE = 48;
    public static final int METEOR_FALL = 16;
    public static final double METEOR_HEIGHT = 22;
    public static final double FIREWALL_DISTANCE = 4;
    public static final int FIREWALL_DAMAGE_EVERY = 10;
    public static final double FIREWALL_HEIGHT = 3;
    // Scrolls
    public static final double INTERRUPT_RANGE = 32;
    public static final double INTERRUPT_PUSH_RANGE = 6;
    public static final int SCROLL_STACK = 16;
    public static final int SCROLL_COOLDOWN = 10;
    /** Scroll of Undo: how far back it goes. */
    public static final int UNDO_TICKS = 60;
    /** Scroll of Firewall. */
    public static final int WALL_TICKS = 160;
    public static final int WALL_WIDTH = 9;
    public static final double WALL_DAMAGE = 5;
    /** Scroll of Meteor Shower: one rock every so many ticks, each somewhere near where you look just then. */
    public static final int SHOWER_ROCKS = 10;
    public static final int SHOWER_EVERY = 5;
    public static final double SHOWER_SPREAD = 5;
    public static final double SHOWER_RADIUS = 3;
    public static final double SHOWER_DAMAGE = 20;
}
