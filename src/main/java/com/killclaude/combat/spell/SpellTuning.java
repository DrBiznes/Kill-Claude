package com.killclaude.combat.spell;

/** Numbers for spell items. Mirrored in docs/MAGIC.md; change both together. Ticks, blocks, HP. */
public final class SpellTuning {
    private SpellTuning() {}

    public static final double BOLT_SPEED = 1.1;
    /** The three wands in the pool fire faster than the old bolts. */
    public static final double WAND_BOLT_SPEED = 1.7;
    /** Ticks a bolt flies: 66 blocks, so a wand can answer anything that can see you (enemies notice at 48). */
    public static final int BOLT_LIFE = 60;
    public static final int WAND_BOLT_LIFE = 40;
    public static final double BOLT_HIT_INFLATE = 0.3;

    // Spark Wand (Shock)
    public static final int SPARK_COOLDOWN = 7;
    public static final double SPARK_DAMAGE = 5;
    public static final double SPARK_SEEK_RANGE = 12;
    /** How hard a spark turns toward its target each tick (0..1). */
    public static final double SPARK_TURN = 0.22;
    public static final double SPARK_CHAIN_CHANCE = 0.15;
    public static final double SPARK_CHAIN_DAMAGE = 3;
    public static final double SPARK_CHAIN_RANGE = 6;

    // Ember Wand (Ignite)
    public static final int EMBER_COOLDOWN = 16;
    public static final double EMBER_DAMAGE = 9;
    public static final double EMBER_SPLASH = 5;
    public static final double EMBER_SPLASH_RADIUS = 2.5;
    public static final int EMBER_BURN_TICKS = 3;
    public static final double EMBER_BURN_DAMAGE = 1;

    // Frost Wand (Frost)
    public static final int FROST_COOLDOWN = 18;
    public static final int FROST_SHARDS = 5;
    public static final double FROST_SPREAD_DEGREES = 28;
    public static final double FROST_DAMAGE = 4;
    public static final int FROST_SLOW_TICKS = 40;
    public static final int FROST_LIFE = 14;

    // The big spells on RMB. Each wand recharges its own, also while you hold something else.
    /** Something this healthy is a boss: it is slowed instead of frozen, and black holes don't drag it. */
    public static final double HEAVY_HP = 100;
    public static final double AIM_RANGE = 48;

    // Thunderstrike (Spark Wand)
    public static final int STRIKE_RECHARGE = 120;
    public static final int STRIKE_DELAY = 7;
    public static final double STRIKE_RADIUS = 3.5;
    public static final double STRIKE_DAMAGE = 18;
    public static final int STRIKE_CHAINS = 5;
    public static final double STRIKE_CHAIN_RANGE = 9;
    public static final double STRIKE_CHAIN_DAMAGE = 7;

    // Meteor (Ember Wand)
    public static final int METEOR_RECHARGE = 200;
    public static final int METEOR_FALL = 16;
    public static final double METEOR_HEIGHT = 22;
    public static final double METEOR_RADIUS = 5;
    /** At the middle; half as much at the edge. */
    public static final double METEOR_DAMAGE = 28;

    // Ice Wave (Frost Wand)
    public static final int WAVE_RECHARGE = 150;
    public static final int WAVE_LENGTH = 16;
    public static final double WAVE_HALF_WIDTH = 1.9;
    public static final double WAVE_DAMAGE = 11;
    public static final int WAVE_FREEZE = 35;

    // Echo Wand (Echo)
    public static final int ECHO_COOLDOWN = 30;
    public static final double ECHO_DAMAGE = 7;
    public static final int ECHO_DELAY = 20;

    // Static Wand (Shock, channel)
    public static final int STATIC_INTERVAL = 5;
    public static final int STATIC_TARGETS = 3;
    public static final double STATIC_RANGE = 10;
    public static final double STATIC_DAMAGE = 2;
    /** Move speed while channelling, as a multiplier. */
    public static final double STATIC_MOVE = 0.6;

    // Books
    public static final int COLD_STORAGE_CHARGES = 1;
    public static final double COLD_STORAGE_RANGE = 24;
    public static final int COLD_STORAGE_TICKS = 40;

    public static final int FORK_BOMB_CHARGES = 2;
    public static final int FORK_BOMB_WINDUP = 10;
    public static final int FORK_BOMB_STAGES = 4; // 1, 2, 4, 8
    public static final int FORK_BOMB_STAGE_DELAY = 6;
    public static final double FORK_BOMB_DAMAGE = 4;
    public static final double FORK_BOMB_RADIUS = 2;
    public static final double FORK_BOMB_SPREAD = 1.6;

    public static final int FIREWALL_CHARGES = 3;
    public static final int FIREWALL_WINDUP = 8;
    public static final int FIREWALL_WIDTH = 7;
    public static final double FIREWALL_DISTANCE = 4;
    public static final int FIREWALL_TICKS = 100;
    public static final double FIREWALL_DAMAGE = 2;
    public static final int FIREWALL_DAMAGE_EVERY = 10;

    // Book of Garbage Collection: a black hole
    public static final int HOLE_CHARGES = 2;
    public static final int HOLE_WINDUP = 8;
    public static final int HOLE_TICKS = 60;
    public static final double HOLE_RANGE = 24;
    public static final double HOLE_RADIUS = 8;
    /** Blocks per tick at the rim; stronger closer in. */
    public static final double HOLE_PULL = 0.32;
    /** Enemy shots this close are swallowed. */
    public static final double HOLE_EATS = 3.5;
    public static final int HOLE_DAMAGE_EVERY = 10;
    public static final double HOLE_DAMAGE = 2;
    public static final double HOLE_BURST_RADIUS = 5;
    public static final double HOLE_BURST_DAMAGE = 20;

    // Book of Full Attention: a beam
    public static final int BEAM_CHARGES = 1;
    public static final int BEAM_WINDUP = 14;
    public static final int BEAM_TICKS = 60;
    public static final double BEAM_RANGE = 48;
    public static final double BEAM_HALF_WIDTH = 0.8;
    public static final int BEAM_DAMAGE_EVERY = 3;
    public static final double BEAM_DAMAGE = 5;
    public static final double BEAM_MOVE = 0.5;

    /** Books are used once per press; this stops a held button from spending two charges. */
    public static final int BOOK_COOLDOWN = 20;

    // Scrolls
    public static final double INTERRUPT_RANGE = 32;
    public static final double INTERRUPT_PUSH_RANGE = 6;
    public static final double PULSE_RANGE = 5;
    public static final double BLINK_RANGE = 8;
    public static final int SNAPSHOT_DELAY = 80;
    public static final int SCROLL_STACK = 16;
    public static final int SCROLL_COOLDOWN = 10;
}
