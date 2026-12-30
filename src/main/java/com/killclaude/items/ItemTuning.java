package com.killclaude.items;

/** First-guess numbers for items. Mirrored in docs/m2b/items.md; change both together. */
public final class ItemTuning {
    private ItemTuning() {}

    // The Hotfix (COMBAT §2.9): what version 1 has. Each version adds a heart, every second one a charge (Hotfix).
    public static final int HOTFIX_CHARGES = 3;
    public static final int HOTFIX_HEARTS = 3;
    public static final int HOTFIX_VERSIONS = 5;
    /** How long a drink takes. The Hotfix's text says it in seconds. */
    public static final int HOTFIX_USE_TICKS = 20;
    public static final int HOTFIX_COOLDOWN = 10;
    /** Of your walking speed while you drink. Vanilla has 0.2 for anything you eat or drink. */
    public static final float HOTFIX_DRINK_SPEED = 0.6f;
    public static final int SUPPLY_STACK = 16;

    // Hearts (COMBAT §2.10)
    public static final double CONTAINER_HP = 4;
    public static final int PIECES_PER_CONTAINER = 4;

    // Tokens. What an enemy is worth is in director/Economy.
    public static final int MAX_COINS_PER_KILL = 8;
    /**
     * Whether a kill drops coins for each player, which only they see and collect. False is how it was until b7: one set of coins,
     * and a collected one pays the whole party. What a player earns is the same either way (docs/LOOT.md §4).
     */
    public static final boolean OWN_COINS = true;
    /** A player further from a kill than this, in blocks, is paid their part at once: they would never find the coins. */
    public static final double COIN_OWN_RANGE = 32;
    public static final double COIN_MAGNET_RANGE = 6;
    public static final double COIN_COLLECT_RANGE = 1.3;
    /** Coins pop out and are visible for a moment before they fly to anyone. */
    public static final int COIN_FREE_TICKS = 12;

    // The pack: 27 slots, the last of them only for ammo.
    public static final int PACK_AMMO = 3;

    // Passives: what one copy does. What more of them add is each item's Stacking, in Passive.
    public static final int PASSIVE_STACK = 64;
    /** Health that your items took off a hit before you see a piece of shield for it: a quarter heart. */
    public static final double GUARD_SHOWS = 0.5;
    public static final double HEADROOM_HP = 2;
    public static final double LOW_LATENCY_SPEED = 0.10;
    /** Movement speed. Its limit is 36%, and with the Turbo Button's 21% a sprint still can't jump what the levels keep out of reach (ROOMS §2d). */
    public static final double SHORTCUT_SPEED = 0.12;
    /** Attack speed, fire rate and movement speed alike. */
    public static final double TURBO_SPEED = 0.06;
    public static final int AUTOCOMPLETE_EVERY = 4;
    public static final double AUTOCOMPLETE_DAMAGE = 4;
    public static final double AUTOCOMPLETE_RANGE = 12;
    public static final double STACK_TRACE_BONUS = 0.10;
    public static final int STACK_TRACE_TICKS = 100;
    public static final int WARM_CACHE_TICKS = 10;
    public static final double LAZY_LOADING_SPEED = 0.30;
    public static final double RETRY_CHANCE = 0.15;
    public static final double FINE_TUNE_PER_HIT = 0.05;
    public static final double FINE_TUNE_CAP = 0.40;
    /** Extra cap for each copy's worth after the first. */
    public static final double FINE_TUNE_CAP_PER_COPY = 0.20;
    public static final int FINE_TUNE_MEMORY_TICKS = 80;
    public static final double AIR_GAP_DAMAGE = 0.20;
    public static final double AIR_GAP_REDUCTION = 0.15;
    /** Its damage has no limit, its protection does: 37.5%, or you could float through anything. */
    public static final Stacking AIR_GAP_REDUCTION_STACKING = Stacking.upTo(2.5);
    public static final double DESCENT_MIN_FALL = 2.5;
    public static final double DESCENT_MAX_FALL = 12;
    public static final double DESCENT_DAMAGE_PER_BLOCK = 2;
    public static final double DESCENT_RADIUS = 2.5;
    /** Crit damage added to a Zero-Shot by each copy's worth after the first. */
    public static final double ZERO_SHOT_PER_COPY = 0.5;

    // The specials of the worlds' own shops (docs/LOCALS.md §4)
    public static final double PRETRAINING_DAMAGE = 0.06;
    public static final double OVERFITTING_DAMAGE = 0.05;
    public static final int OVERFITTING_MOST = 15;
    /** Swap Space: for each different item. */
    public static final double SWAP_DAMAGE = 0.02;
    /** For each heart, not each half. */
    public static final double FROZEN_DAMAGE = 0.02;
    public static final double LIMIT_CRIT = 0.01;
    public static final int LIMIT_TOKENS = 10;
    /** In all, however many copies. */
    public static final double LIMIT_MOST = 0.40;
    /** Regularization: for every different passive or accessory carried, and the most all copies give together. */
    public static final double REGULARIZATION_DAMAGE = 0.03, REGULARIZATION_MOST = 0.45;
    /** Quick Draw: what the first hit gains after this long without one. Hits of the same tick are one shot. */
    public static final double QUICK_DRAW_DAMAGE = 0.6;
    public static final int QUICK_DRAW_TICKS = 60;

    // Attention Head: a shot this often, from the first damage to the full one over so many shots at the same enemy.
    public static final int ATTENTION_INTERVAL = 10;
    public static final double ATTENTION_DAMAGE = 3;
    public static final double ATTENTION_DAMAGE_FULL = 8;
    public static final int ATTENTION_FULL_SHOTS = 6;
    public static final double ATTENTION_RANGE = 24;
    /** Degrees beside the crosshair that still count. */
    public static final double ATTENTION_ANGLE = 7;
    /** Looking away for less than this keeps the focus. */
    public static final int ATTENTION_MEMORY_TICKS = 20;
    public static final int ATTENTION_LOOK_EVERY = 3;
    // Backprop: enemies hit for 1.6 to 4, so what comes back is many times what went in.
    public static final double BACKPROP_FACTOR = 10;
    /** The most one copy stores: three or four hits taken. */
    public static final double BACKPROP_MAX = 60;
    public static final double BACKPROP_RADIUS = 3.5;
    // Backport: HP a second, for so long, to everybody this near.
    public static final double BACKPORT_HP = 1;
    public static final int BACKPORT_SECONDS = 4;
    public static final double BACKPORT_RANGE = 10;
    // Hot Reload: how long one copy's haste lasts. All the cooldown of any wand is gone.
    public static final int HOT_RELOAD_TICKS = 100;
    public static final double HOT_RELOAD_SPEED = 0.30;
    public static final int HOT_RELOAD_COOLS = 72_000;
    // Rollback: HP you come back with for each charge, and a moment in which nothing hurts.
    public static final double ROLLBACK_HP = 4;
    public static final int ROLLBACK_MERCY_TICKS = 20;
    // Cascading Failure: this much of the fallen enemy's full health, to everyone near it. Capped, or a boss would clear a room.
    public static final double CASCADE_SHARE = 0.6;
    public static final double CASCADE_MOST = 80;
    public static final double CASCADE_RADIUS = 4;
    public static final int CASCADE_DELAY = 4;
    // Lucky Seed: what a point of luck does is combat/Luck.
    public static final double SEED_LUCK = 1;
    // Bleeding, from the Memory Leak and the Segfault: 8 damage a bleed, and they add up.
    public static final double BLEED_PER_SECOND = 1.6;
    public static final int BLEED_SECONDS = 5;
    public static final double LEAK_CHANCE = 0.15;
    public static final double CONFIDENCE_CRIT = 0.10;
    // Positive Feedback: attack speed for each crit in a row, so many times over, for so long after the last.
    public static final double FEEDBACK_SPEED = 0.10;
    public static final int FEEDBACK_MOST = 3;
    public static final int FEEDBACK_TICKS = 60;
    public static final double BURN_RATE_PER_SECOND = 3;
    public static final int BURN_RATE_SECONDS = 4;
    public static final double BURN_RATE_RADIUS = 4;
    public static final double THOUGHT_CHANCE = 0.20;
    public static final double THOUGHT_SHARE = 0.6;
    public static final int THOUGHT_JUMPS = 3;
    public static final double THOUGHT_RANGE = 6;
    public static final int THOUGHT_DELAY = 2;
    public static final double WEBHOOK_CHANCE = 0.10;
    public static final double WEBHOOK_SHARE = 3;
    // Bug Report: this much more to an enemy with so many different effects on it.
    public static final double REPORT_BONUS = 0.25;
    public static final int REPORT_EFFECTS = 2;
    /** Segfault: the most bleeds one fallen enemy passes on, or a crowd would end with thousands. */
    public static final int SEGFAULT_MOST = 6;
    public static final double SEGFAULT_RADIUS = 4;
    public static final int ORPHANS = 3;
    public static final double ORPHAN_DAMAGE = 10;
    // The Webhook's and the orphans' bolts: they rise for so long, then turn after an enemy.
    public static final int SEEK_TICKS = 80;
    public static final int SEEK_RISES = 6;
    public static final double SEEK_SPEED = 1.3;
    public static final double SEEK_RANGE = 16;
    // The two bands: a hit this big, before what the enemy takes off, sets them off. Shares are of that hit.
    public static final double BAND_HIT = 25;
    public static final int BAND_COOLDOWN = 200;
    public static final double WARM_SHARE = 3;
    public static final int WARM_SECONDS = 3;
    public static final double WARM_RADIUS = 4;
    public static final double COLD_SHARE = 2.5;
    public static final double COLD_SLOW = 0.6;
    public static final int COLD_TICKS = 60;
    // Fan-Out: bolts instead of one, and how much more each does for every copy after the first.
    public static final int FAN_BOLTS = 3;
    public static final double FAN_PER_COPY = 0.5;
    public static final int FAN_DELAY = 3;
    // Broadcast Storm: it begins when an enemy is near, and rests afterwards.
    public static final double STORM_DAMAGE = 6;
    public static final int STORM_TARGETS = 3;
    public static final double STORM_RANGE = 8;
    public static final int STORM_EVERY = 10;
    public static final int STORM_TICKS = 200;
    public static final int STORM_REST = 200;
    public static final double STORM_PROC = 0.3;
    // Blast Radius
    public static final double BLAST_SHARE = 0.4;
    public static final double BLAST_RADIUS = 3;
    /** Ticks between two of its rings (its small flames come with every hit). */
    public static final int BLAST_RING_EVERY = 5;
    /** Two tries at every chance (combat/Luck). */
    public static final double CHERRY_LUCK = 2;
    public static final double CRITICAL_DAMAGE = 1;

    // Staying alive
    public static final double CHECKSUM_REDUCTION = 0.06;
    public static final int RATE_LIMIT_WINDOW = 20;
    public static final double RATE_LIMIT_DAMAGE = 6;
    public static final double RATE_LIMIT_CUT = 0.5;
    public static final int HEARTBEAT_DELAY = 100;
    public static final int HEARTBEAT_INTERVAL = 200;
    /** HP off every hit, and the least a hit still does. */
    public static final double ROUNDING_HP = 0.5;
    public static final double ROUNDING_LEAST = 0.5;
    public static final int GRACE_TICKS = 160;
    public static final double GRACE_CUT = 0.30;
    public static final double FIREWALL_CUT = 0.15;
    /** Each hit in a row is this much smaller than the one before, for so many hits. */
    public static final double BACKOFF_CUT = 0.08;
    public static final int BACKOFF_HITS = 4;
    public static final int BACKOFF_MEMORY_TICKS = 80;
    public static final int BREAKER_COOLDOWN = 200;
    public static final double BREAKER_RADIUS = 5;
    public static final double BREAKER_DAMAGE = 4;
    public static final double BREAKER_THROW = 1.1;
    /** For enemies too heavy to throw. */
    public static final double BREAKER_NUDGE = 0.25;
    // Failover: a hit that would leave you with so little brings the shield first. Sooner ready when a room is cleared.
    public static final double FAILOVER_BELOW = 6;
    public static final double FAILOVER_HP = 8;
    public static final int FAILOVER_TICKS = 200;
    public static final int FAILOVER_COOLDOWN = 1200;

    // Items 2.0, the first wave (docs/COMBAT_AND_ITEMS.md §3f)
    public static final double OVERHEAT_CHANCE = 0.10;
    public static final double OVERHEAT_PER_SECOND = 3;
    public static final int OVERHEAT_SECONDS = 3;
    /** Above this share of their health. */
    public static final double IMPRESSION_ABOVE = 0.9;
    public static final double IMPRESSION_DAMAGE = 0.5;
    public static final int STATIC_EVERY = 5;
    public static final int SHOCK_TICKS = 80;
    /** Longer for each copy after the first. */
    public static final int SHOCK_TICKS_PER_COPY = 40;
    /** Shock: the share of a hit that goes on to the nearest other enemy, how far, and at what share of their chance it starts items. */
    public static final double SHOCK_SHARE = 0.25;
    public static final double SHOCK_RANGE = 6;
    public static final double SHOCK_PROC = 0.25;
    public static final double FREEZE_CHANCE = 0.15;
    /** Cache Hit: health for each kill, the most of it, more for each further copy, and how long after the last kill it stays. */
    public static final double CACHE_HP = 1;
    public static final double CACHE_MOST = 4;
    public static final double CACHE_MOST_PER_COPY = 2;
    public static final int CACHE_TICKS = 200;
    public static final double CHECKPOINT_HP = 4;
    public static final double UNIT_TEST_HP = 1;
    public static final int UNIT_TEST_EVERY = 20;
    public static final double COLLECTOR_HP = 2;
    public static final double PAYLOAD_DAMAGE = 0.20;
    /** Blocks further for one copy, for each after it, and at most. */
    public static final double PAYLOAD_REACH = 1;
    public static final double PAYLOAD_REACH_PER_COPY = 0.5;
    public static final double PAYLOAD_REACH_MOST = 2.5;
    public static final double JUMP_TABLE_DAMAGE = 6;
    public static final double JUMP_TABLE_RADIUS = 3;
    /** Load Balancer: jumps more for each copy, and how much harder each jump hits than the one before. */
    public static final int BALANCER_JUMPS = 2;
    public static final double BALANCER_GROWTH = 0.15;
    public static final double HANDLER_BELOW = 0.3;
    public static final double HANDLER_BOOST = 0.40;
    public static final double HANDLER_BOOST_PER_COPY = 0.20;
    public static final double HANG_SPEED = 0.25;
    public static final double HANG_SPEED_PER_COPY = 0.15;

    // Items 2.0, the second wave (docs/COMBAT_AND_ITEMS.md §3f)
    /** Last Token: what the last shot does more, and how long it may fly before it no longer counts. */
    public static final double TOKEN_DAMAGE = 2;
    public static final int TOKEN_TICKS = 60;
    /** Recursion: the chance, for how long after the cast its hits count, how much later each lands again, and at what share. */
    public static final double RECURSION_CHANCE = 0.15;
    public static final int RECURSION_WINDOW = 40;
    public static final int RECURSION_DELAY = 8;
    public static final double FLUSH_DAMAGE = 8;
    public static final double FLUSH_RADIUS = 3;
    public static final int FOLLOW_EVERY = 3;
    public static final double FOLLOW_DAMAGE = 6;
    public static final double FOLLOW_LENGTH = 6;
    public static final double FOLLOW_WIDTH = 1.25;
    public static final double THROTTLE_SOFTER = 0.20;
    public static final double THROTTLE_DAMAGE = 0.15;
    public static final double ROOT_DAMAGE = 0.20;
    public static final double LOAD_DAMAGE = 0.05;
    public static final int LOAD_MOST = 6;
    public static final double LOAD_RANGE = 6;
    public static final int PACKAGE_EVERY = 5;
    /** Deep Freeze: of the frozen enemy's health, the most that can be, and what share of it reaches everyone how near. */
    public static final double SHATTER_SHARE = 0.20;
    public static final double SHATTER_MOST = 60;
    public static final double SHATTER_AROUND = 0.5;
    public static final double SHATTER_RADIUS = 4;
    /** Power Surge: for how long, how often, how many, how far and how hard. */
    public static final int SURGE_TICKS = 60;
    public static final int SURGE_EVERY = 10;
    public static final int SURGE_TARGETS = 3;
    public static final double SURGE_RANGE = 5;
    public static final double SURGE_DAMAGE = 5;
    /** Terminal Velocity: how many times the landing's damage and reach, the landing of one who has no Gradient Descent, and how hard a kill throws them up again. */
    public static final double TERMINAL_DAMAGE = 3;
    public static final double TERMINAL_REACH = 2;
    public static final double TERMINAL_LAUNCH = 1.0;
    public static final double DISPATCH_CHANCE = 0.10;
    public static final int DISPATCH_DELAY = 3;
}
