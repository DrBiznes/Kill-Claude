package com.killclaude.combat.spell;

/** Numbers for spell items. Mirrored in docs/m1b/arsenal.md §5; change both together. Ticks, blocks, HP. */
public final class SpellTuning {
    private SpellTuning() {}

    public static final double BOLT_SPEED = 1.1;
    /** Ticks a bolt flies: 66 blocks, so a wand can answer anything that can see you (enemies notice at 48). */
    public static final int BOLT_LIFE = 60;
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
    public static final int EMBER_COOLDOWN = 20;
    public static final double EMBER_DAMAGE = 8;
    public static final double EMBER_SPLASH = 2;
    public static final double EMBER_SPLASH_RADIUS = 2;
    public static final int EMBER_BURN_TICKS = 3;
    public static final double EMBER_BURN_DAMAGE = 1;

    // Frost Wand (Frost)
    public static final int FROST_COOLDOWN = 24;
    public static final int FROST_SHARDS = 5;
    public static final double FROST_SPREAD_DEGREES = 40;
    public static final double FROST_DAMAGE = 3;
    public static final int FROST_SLOW_TICKS = 40;
    public static final int FROST_LIFE = 14;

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
